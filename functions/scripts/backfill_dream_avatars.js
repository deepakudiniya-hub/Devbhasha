/**
 * One-time Admin SDK backfill script for Sapna Vichar (public_dreams & comments).
 * Reads users/{uid} once per unique user missing authorAvatarId / authorPhotoUrl,
 * and batch-writes sanitized avatar fields onto dreams, topSadhakComment, and comments.
 *
 * Usage (from repo root):
 *   node functions/scripts/backfill_dream_avatars.js --dry-run
 *   node functions/scripts/backfill_dream_avatars.js
 */

const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");
const dbId = require("../backend-config").database;

const isDryRun = process.argv.includes("--dry-run");
const BATCH_SIZE = 400;

function sanitizeAvatarFields(userData) {
  const data = userData || {};
  const rawAvatarId = typeof data.avatarId === "string" ? data.avatarId.trim() : "";
  const authorAvatarId = rawAvatarId.startsWith("avatar_") && rawAvatarId.length <= 32 ? rawAvatarId : "";
  const rawPhotoUrl =
    (typeof data.avatarUrl === "string" && data.avatarUrl.trim()) ||
    (typeof data.photoUrl === "string" && data.photoUrl.trim()) ||
    (typeof data.photo === "string" && data.photo.trim()) ||
    "";
  const authorPhotoUrl = rawPhotoUrl.startsWith("https://") && rawPhotoUrl.length <= 1024 ? rawPhotoUrl : "";
  return { authorAvatarId, authorPhotoUrl };
}

function sanitizeExistingField(val, validator) {
  if (typeof val !== "string") return "";
  const trimmed = val.trim();
  return validator(trimmed) ? trimmed : "";
}

const isValidAvatarId = (s) => s.startsWith("avatar_") && s.length <= 32;
const isValidPhotoUrl = (s) => s.startsWith("https://") && s.length <= 1024;

if (!admin.apps.length) admin.initializeApp();
const db = getFirestore(dbId);

async function commitUpdates(updates) {
  if (isDryRun || updates.length === 0) return;
  for (let i = 0; i < updates.length; i += BATCH_SIZE) {
    const batch = db.batch();
    const slice = updates.slice(i, i + BATCH_SIZE);
    for (const item of slice) {
      batch.update(item.ref, item.payload);
    }
    await batch.commit();
  }
}

async function main() {
  console.log(`Database: ${dbId}`);
  console.log(`Mode: ${isDryRun ? "DRY RUN (no writes)" : "APPLY (writing batches)"}`);

  const userCache = new Map();
  let missingUserDocs = 0;

  async function getUserAvatars(uid) {
    const key = typeof uid === "string" ? uid.trim() : "";
    if (!key) return null;
    if (userCache.has(key)) return userCache.get(key);
    try {
      const snap = await db.collection("users").doc(key).get();
      if (!snap.exists) {
        missingUserDocs++;
        userCache.set(key, null);
        return null;
      }
      const avatars = sanitizeAvatarFields(snap.data());
      userCache.set(key, avatars);
      return avatars;
    } catch (err) {
      console.warn(`Failed reading users/${key}: ${err?.message || err}`);
      userCache.set(key, null);
      return null;
    }
  }

  const dreamsSnap = await db.collection("public_dreams").get();
  const pendingUpdates = [];

  let dreamsUpdated = 0;
  let topCommentsUpdated = 0;
  let commentsScanned = 0;
  let commentsUpdated = 0;

  for (const dreamDoc of dreamsSnap.docs) {
    const dreamData = dreamDoc.data() || {};
    const dreamPatch = {};

    const curDreamAvatarId = sanitizeExistingField(dreamData.authorAvatarId, isValidAvatarId);
    const curDreamPhotoUrl = sanitizeExistingField(dreamData.authorPhotoUrl, isValidPhotoUrl);

    if ((!curDreamAvatarId || !curDreamPhotoUrl) && dreamData.userId) {
      const userAvatars = await getUserAvatars(dreamData.userId);
      if (userAvatars) {
        const nextAvatarId = curDreamAvatarId || userAvatars.authorAvatarId;
        const nextPhotoUrl = curDreamPhotoUrl || userAvatars.authorPhotoUrl;
        const rawAvatarId = typeof dreamData.authorAvatarId === "string" ? dreamData.authorAvatarId : "";
        const rawPhotoUrl = typeof dreamData.authorPhotoUrl === "string" ? dreamData.authorPhotoUrl : "";
        if (nextAvatarId && nextAvatarId !== rawAvatarId) {
          dreamPatch.authorAvatarId = nextAvatarId;
        } else if (rawAvatarId && !curDreamAvatarId) {
          dreamPatch.authorAvatarId = nextAvatarId;
        }
        if (nextPhotoUrl && nextPhotoUrl !== rawPhotoUrl) {
          dreamPatch.authorPhotoUrl = nextPhotoUrl;
        } else if (rawPhotoUrl && !curDreamPhotoUrl) {
          dreamPatch.authorPhotoUrl = nextPhotoUrl;
        }
      }
    }

    const top = dreamData.topSadhakComment;
    if (top && typeof top === "object") {
      const topUid = top.sadhakId || top.userId || "";
      const curTopAvatarId = sanitizeExistingField(top.authorAvatarId, isValidAvatarId);
      const curTopPhotoUrl = sanitizeExistingField(top.authorPhotoUrl, isValidPhotoUrl);
      if ((!curTopAvatarId || !curTopPhotoUrl) && topUid) {
        const topUserAvatars = await getUserAvatars(topUid);
        if (topUserAvatars) {
          const nextTopAvatarId = curTopAvatarId || topUserAvatars.authorAvatarId;
          const nextTopPhotoUrl = curTopPhotoUrl || topUserAvatars.authorPhotoUrl;
          const rawTopAvatarId = typeof top.authorAvatarId === "string" ? top.authorAvatarId : "";
          const rawTopPhotoUrl = typeof top.authorPhotoUrl === "string" ? top.authorPhotoUrl : "";
          let touchedTop = false;
          if ((nextTopAvatarId && nextTopAvatarId !== rawTopAvatarId) || (rawTopAvatarId && !curTopAvatarId)) {
            dreamPatch["topSadhakComment.authorAvatarId"] = nextTopAvatarId;
            touchedTop = true;
          }
          if ((nextTopPhotoUrl && nextTopPhotoUrl !== rawTopPhotoUrl) || (rawTopPhotoUrl && !curTopPhotoUrl)) {
            dreamPatch["topSadhakComment.authorPhotoUrl"] = nextTopPhotoUrl;
            touchedTop = true;
          }
          if (touchedTop) topCommentsUpdated++;
        }
      }
    }

    if (Object.keys(dreamPatch).length > 0) {
      pendingUpdates.push({ ref: dreamDoc.ref, payload: dreamPatch });
      if ("authorAvatarId" in dreamPatch || "authorPhotoUrl" in dreamPatch) {
        dreamsUpdated++;
      }
    }

    const commentsSnap = await dreamDoc.ref.collection("comments").get();
    for (const commentDoc of commentsSnap.docs) {
      commentsScanned++;
      const commentData = commentDoc.data() || {};
      const curAvatarId = sanitizeExistingField(commentData.authorAvatarId, isValidAvatarId);
      const curPhotoUrl = sanitizeExistingField(commentData.authorPhotoUrl, isValidPhotoUrl);
      if ((!curAvatarId || !curPhotoUrl) && commentData.userId) {
        const userAvatars = await getUserAvatars(commentData.userId);
        if (userAvatars) {
          const nextAvatarId = curAvatarId || userAvatars.authorAvatarId;
          const nextPhotoUrl = curPhotoUrl || userAvatars.authorPhotoUrl;
          const rawAvatarId = typeof commentData.authorAvatarId === "string" ? commentData.authorAvatarId : "";
          const rawPhotoUrl = typeof commentData.authorPhotoUrl === "string" ? commentData.authorPhotoUrl : "";
          const commentPatch = {};
          if ((nextAvatarId && nextAvatarId !== rawAvatarId) || (rawAvatarId && !curAvatarId)) {
            commentPatch.authorAvatarId = nextAvatarId;
          }
          if ((nextPhotoUrl && nextPhotoUrl !== rawPhotoUrl) || (rawPhotoUrl && !curPhotoUrl)) {
            commentPatch.authorPhotoUrl = nextPhotoUrl;
          }
          if (Object.keys(commentPatch).length > 0) {
            pendingUpdates.push({ ref: commentDoc.ref, payload: commentPatch });
            commentsUpdated++;
          }
        }
      }
    }
  }

  await commitUpdates(pendingUpdates);

  console.log("\nSummary:");
  console.log(`  Dreams scanned: ${dreamsSnap.size}`);
  console.log(`  Dreams ${isDryRun ? "to update" : "updated"}: ${dreamsUpdated}`);
  console.log(`  topSadhakComment ${isDryRun ? "to update" : "updated"}: ${topCommentsUpdated}`);
  console.log(`  Comments scanned: ${commentsScanned}`);
  console.log(`  Comments ${isDryRun ? "to update" : "updated"}: ${commentsUpdated}`);
  console.log(`  Unique users checked: ${userCache.size}`);
  console.log(`  Users missing/skipped: ${missingUserDocs}`);
  console.log(`  Total batch writes ${isDryRun ? "planned" : "committed"}: ${pendingUpdates.length}`);
}

main().catch((err) => {
  console.error("Backfill failed:", err);
  process.exit(1);
});
