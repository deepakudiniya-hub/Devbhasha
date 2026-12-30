/**
 * Devbhasha — server-authoritative wallet, pricing and sessions.
 *
 * The app is untrusted. It never supplies a price, rate, duration or amount
 * for anything it is charged for. Every price lives in PRICE_TABLE below
 * (integer paise) and every wallet debit/credit happens inside a Firestore
 * transaction in this file, with a balance check before any debit.
 *
 * Secrets / params (never hardcoded, never shipped in the app):
 *   firebase functions:secrets:set RAZORPAY_KEY_ID
 *   firebase functions:secrets:set RAZORPAY_KEY_SECRET
 *   firebase functions:secrets:set AGORA_APP_CERTIFICATE
 *   AGORA_APP_ID  -> string param; put it in functions/.env (AGORA_APP_ID=...)
 *                    or answer the prompt at deploy time.
 */

const { onCall: firebaseOnCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const { onDocumentUpdated, onDocumentCreated, onDocumentWritten, onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { defineSecret, defineString } = require("firebase-functions/params");
const { setGlobalOptions } = require("firebase-functions/v2");
// TODO: Evaluate migrating region to asia-south1 for lower latency in India (do not change until Android client endpoints migrate together).
setGlobalOptions({ region: "us-central1" });
const admin = require("firebase-admin");
const crypto = require("crypto");
const Razorpay = require("razorpay");
const { RtcTokenBuilder, RtcRole } = require("agora-token");

if (!admin.apps || admin.apps.length === 0) {
  admin.initializeApp();
}
const { getFirestore, FieldValue, Timestamp } = require("firebase-admin/firestore");
const { getStorage } = require("firebase-admin/storage");
const { getAuth } = require("firebase-admin/auth");
const { getMessaging } = require("firebase-admin/messaging");
const PDFDocument = require("pdfkit");
const FIRESTORE_DB_ID = require('./backend-config').database;
const { validRates } = require('./session-policy');
const db = getFirestore(FIRESTORE_DB_ID);
// App Check is mandatory on all callable endpoints. Webhooks authenticate separately.
function onCall(options, handler) {
  if (typeof options === 'function') { handler=options; options={}; }
  return firebaseOnCall({ region: "us-central1", enforceAppCheck: true, ...options }, async request => {
    const uid=requireUid(request);
    await db.runTransaction(async tx => {
      const ref=db.doc(`callableRateLimits/${uid}`), profile=db.doc(`users/${uid}`), provider=db.doc(`providers/${uid}`);
      const [snap,u,p]=await Promise.all([tx.get(ref),tx.get(profile),tx.get(provider)]);
      if ((u.get('deletionPending') || p.get('deletionPending')) && handler !== deletion.request) throw new HttpsError('failed-precondition','Account deletion is in progress.');
      const now=Date.now(), previous=snap.data()||{}, same=now-(previous.windowStart||0)<60000;
      const count=same?(previous.count||0)+1:1;
      if(count>90) throw new HttpsError('resource-exhausted','Too many requests. Retry shortly.');
      tx.set(ref,{count,windowStart:same?previous.windowStart:now,expireAt:Timestamp.fromMillis(now+86400000)});
    });
    return handler(request);
  });
}

const CALL_PATH_WARM_OPTS = {
  // Cost optimization: minInstances set to 0 for call-path callables; only razorpayWebhook keeps minInstances: 1.
  minInstances: 0,
};

const RAZORPAY_KEY_ID = defineSecret("RAZORPAY_KEY_ID");
const RAZORPAY_KEY_SECRET = defineSecret("RAZORPAY_KEY_SECRET");
const AGORA_APP_CERTIFICATE = defineSecret("AGORA_APP_CERTIFICATE");
const AGORA_APP_ID = defineString("AGORA_APP_ID");
const RAZORPAY_WEBHOOK_SECRET = defineSecret("RAZORPAY_WEBHOOK_SECRET");
const RAZORPAY_SECRETS = [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET];

// Firestore triggers must point at the named database.
const FIRESTORE_TRIGGER_OPTS = { database: FIRESTORE_DB_ID };

let _serverConfigCache = null;
let _serverConfigCachedAt = 0;
const SERVER_CONFIG_CACHE_TTL_MS = 5 * 60 * 1000;

async function getServerConfig() {
  const now = Date.now();
  if (_serverConfigCache && (now - _serverConfigCachedAt) < SERVER_CONFIG_CACHE_TTL_MS) {
    return _serverConfigCache;
  }
  const [privSnap, settingsSnap] = await Promise.all([
    db.collection("app_config").doc("private").get(),
    db.collection("app_config").doc("settings").get(),
  ]);
  const priv = privSnap.exists ? privSnap.data() : {};
  const settings = settingsSnap.exists ? settingsSnap.data() : {};
  _serverConfigCache = {
    videoCallEnabled: false,
    agreementVersion: "2.0",
    ...settings,
    ...priv,
    sadhakSharePercent: 50,
  };
  _serverConfigCachedAt = now;
  return _serverConfigCache;
}

async function assertSadhakAgreement(uid) {
  const config = await getServerConfig();
  const requiredVersion = config.agreementVersion || "2.0";

  const [sadhakSnap, provSnap] = await Promise.all([
    db.collection("sadhaks").doc(uid).get(),
    db.collection("providers").doc(uid).get(),
  ]);

  const sadhakAccepted = sadhakSnap.exists && sadhakSnap.get("acceptedAgreementVersion") === requiredVersion;
  const provAccepted = provSnap.exists && provSnap.get("acceptedAgreementVersion") === requiredVersion;
  if (!sadhakAccepted && !provAccepted) {
    throw new HttpsError("failed-precondition", "AGREEMENT_NOT_ACCEPTED");
  }
  return true;
}

// ---------------------------------------------------------------------------
// Session pricing — DREAM_CHAT / CHAT_PER_MIN use provider's chatPricePerMin,
// DREAM_CALL / CALL_PER_MIN use provider's callPricePerMin, SESSION_30 uses sessionPrice30Min.
// First dream chat is free for 5 minutes, once per verified phone number.
// ---------------------------------------------------------------------------
const FREE_TRIAL = Object.freeze({
  type: "DREAM_CHAT",
  freeMinutes: 5,
  sadhakPayoutPaise: 5000, // ₹50 fixed subsidy to the sadhak for the first 5 free minutes
});
const SADHAK_SHARE_PERCENT = 50; // Devbhasha keeps the remaining 50% (hard lock)
// Answered text questions (legacy flow): fixed server price, same as the
// previous default in this file (₹51). The client can no longer set it.
const QUESTION_PRICE_PAISE = 5100;

const SESSION_TYPES = ["DREAM_CHAT", "DREAM_CALL", "CHAT_PER_MIN", "CALL_PER_MIN", "SESSION_30"];
const CALL_TYPES = ["DREAM_CALL", "CALL_PER_MIN", "SESSION_30"]; // types that may get an Agora token
const GST_ENABLED = false; // Hard lock: GST disabled
const GST_RATE_PERCENT = 0; // Hard lock: gstPaise = 0
const MIN_RECHARGE_PAISE = 10000; // ₹100 minimum recharge
const MAX_RECHARGE_PAISE = 500000; // ₹5,000 cap per recharge
const FIRST_RECHARGE_MIN_PAISE = 10000; // ₹100 minimum recharge for first-recharge cashback
const FIRST_RECHARGE_BONUS_PAISE = 10000; // ₹100 cashback on first eligible recharge >= ₹100
const MIN_REFERRAL_QUALIFYING_PAISE = 10000; // ₹100 minimum recharge to trigger referral bonus
const REFERRAL_BONUS_PAISE = 10000; // ₹100 referral bonus for referee and referrer (on first paid recharge)

function normalizeE164Phone(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (digits.length === 10) return `+91${digits}`;
  if (digits.length === 12 && digits.startsWith("91")) return `+${digits}`;
  if (digits.length >= 11 && digits.length <= 15) return `+${digits}`;
  return "";
}

async function sadhakPayoutFor(paidPaise) {
  return Math.floor(Math.max(0, Number(paidPaise) || 0) * SADHAK_SHARE_PERCENT / 100);
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------
function razorpayClient() {
  return new Razorpay({
    key_id: RAZORPAY_KEY_ID.value(),
    key_secret: RAZORPAY_KEY_SECRET.value(),
  });
}

function requireUid(request) {
  if (!request.auth || !request.auth.uid || request.auth.token.firebase?.sign_in_provider === "anonymous") {
    throw new HttpsError("unauthenticated", "Sign-in required.");
  }
  return request.auth.uid;
}

function requireAdmin(request) {
  requireUid(request);
  if (request.auth.token.admin !== true) {
    throw new HttpsError("permission-denied", "Admin only.");
  }
}

const MAX_ADMIN_REFUND_PAISE = 1000000; // ₹10,000 hard cap per admin refund
const MAX_CLAWBACK_PAISE = 500000; // ₹5,000 hard cap per clawback
const BROADCAST_RATE_LIMIT_PER_HOUR = 10;

function isProviderBlocked(p) {
  if (!p) return true;
  const acct = String(p.accountStatus || "").trim().toLowerCase();
  const status = String(p.status || "").trim().toLowerCase();
  return p.disabled === true || p.blocked === true || p.suspended === true ||
    p.isSuspended === true || p.deletionPending === true ||
    acct === "suspended" || status === "suspended";
}

function isUserBlocked(u) {
  if (!u) return false;
  const acct = String(u.accountStatus || "").trim().toLowerCase();
  const status = String(u.status || "").trim().toLowerCase();
  return u.disabled === true || u.blocked === true || u.suspended === true ||
    u.isSuspended === true || u.deletionPending === true ||
    acct === "suspended" || acct === "blocked" || status === "suspended" || status === "blocked";
}

function requireRole(request, allowedRoles) {
  requireAdmin(request);
  const callerRole = typeof request.auth.token.role === "string"
    ? request.auth.token.role.trim().toLowerCase()
    : "";
  if (!callerRole || !Array.isArray(allowedRoles) || !allowedRoles.includes(callerRole)) {
    throw new HttpsError("permission-denied", `Insufficient role privileges. Required: ${Array.isArray(allowedRoles) ? allowedRoles.join(", ") : ""}`);
  }
  return callerRole;
}

function isPrivilegedAdmin(request) {
  if (!request?.auth || request.auth.token?.admin !== true) return false;
  const callerRole = typeof request.auth.token.role === "string"
    ? request.auth.token.role.trim().toLowerCase()
    : "";
  return callerRole === "super_admin" || callerRole === "admin";
}

function validateNotificationUrl(rawUrl, fieldName, allowDeepLink = false) {
  const value = String(rawUrl || "").trim();
  if (!value) return "";
  if (value.length > 1000) {
    throw new HttpsError("invalid-argument", `${fieldName} cannot exceed 1000 characters.`);
  }
  if (allowDeepLink && /^devbhasha:\/\/[A-Za-z0-9._~:/?#[\]@!$&'()*+,;=%-]+$/.test(value)) {
    return value;
  }
  let parsed;
  try {
    parsed = new URL(value);
  } catch {
    throw new HttpsError("invalid-argument", `${fieldName} must be a valid https:// URL.`);
  }
  if (parsed.protocol !== "https:") {
    throw new HttpsError("invalid-argument", `${fieldName} must use https:// scheme.`);
  }
  return value;
}

function requireRechargePaise(value) {
  const paise = Number(value);
  if (!Number.isInteger(paise) || paise < MIN_RECHARGE_PAISE || paise > MAX_RECHARGE_PAISE) {
    throw new HttpsError("invalid-argument", "Invalid amount.");
  }
  return paise;
}

function requireId(value, name) {
  const s = typeof value === "string" ? value.trim() : "";
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(s)) {
    throw new HttpsError("invalid-argument", `Invalid ${name}.`);
  }
  return s;
}

function walletBalanceOf(snapshot) {
  const v = snapshot.exists ? snapshot.get("walletBalance") : 0;
  return Number.isInteger(v) ? v : 0;
}

function bonusBalanceOf(snapshot) {
  const v = snapshot.exists ? snapshot.get("bonusBalance") : 0;
  return Number.isInteger(v) ? v : 0;
}

function balancePaiseOf(snapshot) {
  return walletBalanceOf(snapshot);
}

function millisOf(ts) {
  if (!ts) return 0;
  if (typeof ts.toMillis === "function") return ts.toMillis();
  return Number(ts) || 0;
}

/** Deterministic Agora uid (1..2^31-1) from a Firebase uid. */
function agoraUidFor(firebaseUid) {
  const h = crypto.createHash("sha256").update(String(firebaseUid)).digest();
  const n = h.readUInt32BE(0) & 0x7fffffff;
  return n === 0 ? 1 : n;
}

function channelFor(sessionId) {
  return `devbhasha_${sessionId}`;
}

// ---------------------------------------------------------------------------
// Razorpay recharge
// ---------------------------------------------------------------------------

/**
 * Create a Razorpay order server-side so checkout can be tied to an order id.
 * Recharge amount is chosen by the user (it is their own money going in);
 * it is capped and must be an integer number of paise.
 */
exports.createRazorpayOrder = onCall({ secrets: RAZORPAY_SECRETS }, async (request) => {
  const uid = requireUid(request);
  const amountPaise = requireRechargePaise(request.data && request.data.amountPaise);
  const gstPaise = GST_ENABLED ? Math.round(amountPaise * GST_RATE_PERCENT / 100) : 0;
  const payablePaise = amountPaise + gstPaise;

  const userSnap = await db.collection("users").doc(uid).get();
  if (userSnap.exists && isUserBlocked(userSnap.data())) {
    throw new HttpsError("permission-denied", "Account is suspended or blocked.");
  }

  const order = await razorpayClient().orders.create({
    amount: payablePaise,
    currency: "INR",
    receipt: `rcpt_${uid.slice(0, 20)}_${Date.now()}`,
    notes: {
      uid,
      baseAmountPaise: String(amountPaise),
      gstPaise: String(gstPaise),
      gstRatePercent: String(GST_RATE_PERCENT),
    },
  });

  await db.collection("paymentOrders").doc(order.id).set({
    uid,
    amountPaise,
    gstPaise,
    gstRatePercent: GST_RATE_PERCENT,
    payablePaise,
    status: "created",
    createdAt: FieldValue.serverTimestamp(),
  });

  return { orderId: order.id, amountPaise, gstPaise, payablePaise, keyId: RAZORPAY_KEY_ID.value() };
});

/**
 * Verify a Razorpay payment server-side and credit the wallet exactly once.
 * Credits the amount stored on our own paymentOrders doc, never a client value.
 */
exports.verifyRazorpayAndCredit = onCall({ secrets: RAZORPAY_SECRETS }, async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const { orderId, paymentId, signature } = data;
  if (!orderId || !paymentId || !signature) {
    throw new HttpsError("invalid-argument", "Missing payment fields.");
  }
  const safeOrderId = requireId(orderId, "orderId");
  const safePaymentId = requireId(paymentId, "paymentId");

  // 1. Verify the signature: HMAC-SHA256("orderId|paymentId", key_secret).
  const expected = crypto
    .createHmac("sha256", RAZORPAY_KEY_SECRET.value())
    .update(`${safeOrderId}|${safePaymentId}`)
    .digest("hex");
  const expectedBuf = Buffer.from(expected, "utf8");
  const givenBuf = Buffer.from(String(signature), "utf8");
  const signatureOk =
    expectedBuf.length === givenBuf.length && crypto.timingSafeEqual(expectedBuf, givenBuf);
  if (!signatureOk) {
    throw new HttpsError("permission-denied", "Invalid payment signature.");
  }

  return creditCapturedPayment(uid, safeOrderId, safePaymentId);
});

async function creditCapturedPayment(uid, rawOrderId, rawPaymentId) {
  const orderId = requireId(rawOrderId, "orderId");
  const paymentId = requireId(rawPaymentId, "paymentId");

  // 2. The order must exist and belong to this user.
  const orderRef = db.collection("paymentOrders").doc(orderId);
  const orderSnap = await orderRef.get();
  if (!orderSnap.exists) {
    throw new HttpsError("not-found", "Unknown order.");
  }
  const order = orderSnap.data();
  if (order.uid !== uid) {
    throw new HttpsError("permission-denied", "Order does not belong to this user.");
  }
  if (!Number.isInteger(order.amountPaise) || order.amountPaise <= 0 || order.amountPaise > MAX_RECHARGE_PAISE) {
    throw new HttpsError("failed-precondition", "Corrupt order amount.");
  }
  const expectedPayablePaise = Number(order.payablePaise ?? order.amountPaise);
  const recordedGstPaise = Number.isInteger(order.gstPaise) ? order.gstPaise : 0;
  const recordedGstRatePercent = Number.isFinite(order.gstRatePercent)
    ? order.gstRatePercent
    : (recordedGstPaise > 0 ? GST_RATE_PERCENT : 0);
  if (!Number.isInteger(expectedPayablePaise) || expectedPayablePaise < order.amountPaise) {
    throw new HttpsError("failed-precondition", "Corrupt payable order amount.");
  }
  if (order.status === "paid") {
    if (order.paymentId && order.paymentId !== paymentId) {
      throw new HttpsError("already-exists", "Order already credited.");
    }
    const userSnap = await db.collection("users").doc(uid).get();
    const storedBonus = Number.isInteger(order.firstRechargeBonusPaise) ? order.firstRechargeBonusPaise : 0;
    const storedReferral = Number.isInteger(order.referralBonusPaise) ? order.referralBonusPaise : 0;
    return {
      alreadyProcessed: true,
      balancePaise: balancePaiseOf(userSnap),
      creditedPaise: order.amountPaise + storedBonus + storedReferral,
      rechargePaise: order.amountPaise,
      gstPaise: recordedGstPaise,
      payablePaise: expectedPayablePaise,
      bonusPaise: storedBonus,
      referralBonusPaise: storedReferral,
    };
  }

  // 3. Confirm with Razorpay that the payment is captured and the amount matches.
  //    "authorized" is NOT accepted: an authorized payment can still be voided.
  const payment = await razorpayClient().payments.fetch(paymentId);
  if (payment.order_id !== orderId) {
    throw new HttpsError("permission-denied", "Payment/order mismatch.");
  }
  if (payment.status !== "captured") {
    throw new HttpsError("failed-precondition", `Payment not captured (${payment.status}).`);
  }
  if (Number(payment.amount) !== expectedPayablePaise || payment.currency !== "INR") {
    throw new HttpsError("failed-precondition", "Amount mismatch.");
  }

  // 4. Credit idempotently — a payment id is credited at most once.
  const userRef = db.collection("users").doc(uid);
  const payRef = db.collection("payments").doc(paymentId);
  const firstRechargeBonusRef = db.collection("walletLedger").doc(`${uid}_first_recharge_bonus`);
  const priorRechargeQuery = db.collection("walletLedger")
    .where("uid", "==", uid)
    .where("purpose", "==", "recharge")
    .limit(1);
  return db.runTransaction(async (tx) => {
    // ---- all reads first (Firestore transactions require reads before writes)
    const [paySnap, userSnap, currentOrder, bonusLedgerSnap, priorRechargeSnap] = await Promise.all([
      tx.get(payRef),
      tx.get(userRef),
      tx.get(orderRef),
      tx.get(firstRechargeBonusRef),
      tx.get(priorRechargeQuery),
    ]);
    if (paySnap.exists) {
      const prevBonus = Number.isInteger(paySnap.get("firstRechargeBonusPaise")) ? paySnap.get("firstRechargeBonusPaise") : 0;
      const prevReferral = Number.isInteger(paySnap.get("referralBonusPaise")) ? paySnap.get("referralBonusPaise") : 0;
      return {
        alreadyProcessed: true,
        balancePaise: balancePaiseOf(userSnap),
        walletBalancePaise: walletBalanceOf(userSnap),
        bonusBalancePaise: bonusBalanceOf(userSnap),
        creditedPaise: order.amountPaise + prevBonus + prevReferral,
        rechargePaise: order.amountPaise,
        gstPaise: recordedGstPaise,
        payablePaise: expectedPayablePaise,
        bonusPaise: prevBonus,
        referralBonusPaise: prevReferral,
      };
    }
    if (currentOrder.get("status") === "paid") {
      if (currentOrder.get("paymentId") !== paymentId) throw new HttpsError("already-exists", "Order already credited.");
      const prevBonus = Number.isInteger(currentOrder.get("firstRechargeBonusPaise")) ? currentOrder.get("firstRechargeBonusPaise") : 0;
      const prevReferral = Number.isInteger(currentOrder.get("referralBonusPaise")) ? currentOrder.get("referralBonusPaise") : 0;
      return {
        alreadyProcessed: true,
        balancePaise: balancePaiseOf(userSnap),
        walletBalancePaise: walletBalanceOf(userSnap),
        bonusBalancePaise: bonusBalanceOf(userSnap),
        creditedPaise: order.amountPaise + prevBonus + prevReferral,
        rechargePaise: order.amountPaise,
        gstPaise: recordedGstPaise,
        payablePaise: expectedPayablePaise,
        bonusPaise: prevBonus,
        referralBonusPaise: prevReferral,
      };
    }
    const userData = userSnap.exists ? userSnap.data() || {} : {};
    const verifiedPhone = userData.phoneVerified === true
      ? normalizeE164Phone(userData.phone || userData.phoneNumber || "")
      : "";
    const phoneHash = verifiedPhone ? crypto.createHash("sha256").update(verifiedPhone).digest("hex") : "";
    const phoneBonusRef = phoneHash ? db.collection("bonusClaimsByPhone").doc(`first_${phoneHash}`) : null;
    const phoneBonusSnap = phoneBonusRef ? await tx.get(phoneBonusRef) : { exists: false };

    const firstRechargeEligible =
      Boolean(phoneHash) &&
      order.amountPaise >= FIRST_RECHARGE_MIN_PAISE &&
      userData.firstRechargeBonusClaimed !== true &&
      userData.firstRechargeCompleted !== true &&
      !bonusLedgerSnap.exists &&
      !phoneBonusSnap.exists &&
      priorRechargeSnap.empty;
    const firstRechargeBonus = firstRechargeEligible ? FIRST_RECHARGE_BONUS_PAISE : 0;
    const referral = await readReferral(tx, uid, userSnap, order.amountPaise, phoneHash);

    // ---- writes
    // Recharge goes to spendable/payout-eligible walletBalance.
    // Promotional bonuses go to bonusBalance (consultations only, excluded from Sadhak payout share).
    const userPatch = {
      walletBalance: FieldValue.increment(order.amountPaise),
      firstRechargeCompleted: true,
    };
    if (firstRechargeBonus > 0) {
      userPatch.bonusBalance = FieldValue.increment(firstRechargeBonus);
      userPatch.firstRechargeBonusClaimed = true;
      if (phoneBonusRef) {
        tx.set(phoneBonusRef, { uidHash: crypto.createHash("sha256").update(uid).digest("hex"), claimedAt: FieldValue.serverTimestamp(), kind: "first_recharge" });
      }
    }
    tx.set(userRef, userPatch, { merge: true });
    tx.set(db.collection("walletLedger").doc(`${uid}_recharge_${paymentId}`), {
      uid,
      amountPaise: order.amountPaise,
      gstPaise: recordedGstPaise,
      gstRatePercent: recordedGstRatePercent,
      payablePaise: expectedPayablePaise,
      type: "recharge",
      purpose: "recharge",
      ref: `recharge_${paymentId}`,
      orderId,
      paymentId,
      createdAt: FieldValue.serverTimestamp(),
    });
    if (firstRechargeBonus > 0) {
      tx.set(firstRechargeBonusRef, {
        uid,
        amountPaise: firstRechargeBonus,
        type: "bonus",
        purpose: "first_recharge_cashback",
        isBonus: true,
        ref: `first_recharge_bonus_${paymentId}`,
        orderId,
        paymentId,
        createdAt: FieldValue.serverTimestamp(),
      });
    }
    const referralBonus = applyReferral(tx, uid, referral, phoneHash);
    tx.set(payRef, {
      uid,
      orderId,
      paymentId,
      amountPaise: order.amountPaise,
      gstPaise: recordedGstPaise,
      gstRatePercent: recordedGstRatePercent,
      payablePaise: expectedPayablePaise,
      firstRechargeBonusPaise: firstRechargeBonus,
      referralBonusPaise: referralBonus,
      status: "credited",
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.set(orderRef, {
      status: "paid",
      paymentId,
      gstPaise: recordedGstPaise,
      gstRatePercent: recordedGstRatePercent,
      payablePaise: expectedPayablePaise,
      firstRechargeBonusPaise: firstRechargeBonus,
      referralBonusPaise: referralBonus,
    }, { merge: true });

    const totalCredited = order.amountPaise + firstRechargeBonus + referralBonus;
    return {
      alreadyProcessed: false,
      balancePaise: balancePaiseOf(userSnap) + totalCredited,
      walletBalancePaise: walletBalanceOf(userSnap) + order.amountPaise,
      bonusBalancePaise: bonusBalanceOf(userSnap) + firstRechargeBonus + referralBonus,
      creditedPaise: totalCredited,
      rechargePaise: order.amountPaise,
      gstPaise: recordedGstPaise,
      payablePaise: expectedPayablePaise,
      bonusPaise: firstRechargeBonus,
      referralBonusPaise: referralBonus,
    };
  });
}

/** Read-only half of the referral reward (must run before any tx writes). */
async function readReferral(tx, uid, userSnap, amountPaise = 0, phoneHash = "") {
  if (!Number.isInteger(amountPaise) || amountPaise < MIN_REFERRAL_QUALIFYING_PAISE) {
    return { eligible: false };
  }
  const userData = userSnap.exists ? userSnap.data() || {} : {};
  if (userData.referralBonusClaimed || !userData.referredBy) {
    return { eligible: false };
  }
  if (phoneHash) {
    const refPhoneSnap = await tx.get(db.collection("bonusClaimsByPhone").doc(`ref_${phoneHash}`));
    if (refPhoneSnap.exists) return { eligible: false };
  }
  const code = String(userData.referredBy);
  let referrerRef = null;
  const q = await tx.get(db.collection("users").where("referralCode", "==", code).limit(1));
  if (!q.empty) {
    referrerRef = q.docs[0].ref;
  } else if (!code.includes("/")) {
    const direct = await tx.get(db.collection("users").doc(code));
    if (direct.exists) referrerRef = direct.ref;
  }
  if (referrerRef && referrerRef.id === uid) referrerRef = null; // no self-referral
  return { eligible: true, referrerRef };
}

/** Write half of the referral reward. Credits bonusBalance (consultations only, excluded from Sadhak payout share). */
function applyReferral(tx, uid, referral, phoneHash = "") {
  if (!referral.eligible) return 0;
  const refereeRef = db.collection("users").doc(uid);
  if (!referral.referrerRef) {
    tx.set(refereeRef, { referralBonusClaimed: true }, { merge: true });
    return 0;
  }
  const referrerId = referral.referrerRef.id;
  if (phoneHash) {
    tx.set(db.collection("bonusClaimsByPhone").doc(`ref_${phoneHash}`), {
      uidHash: crypto.createHash("sha256").update(uid).digest("hex"),
      claimedAt: FieldValue.serverTimestamp(),
      kind: "referral",
    });
  }
  tx.set(refereeRef, {
    bonusBalance: FieldValue.increment(REFERRAL_BONUS_PAISE),
    referralBonusClaimed: true,
  }, { merge: true });
  tx.set(db.collection("walletLedger").doc(`${uid}_referral_reward`), {
    uid,
    amountPaise: REFERRAL_BONUS_PAISE,
    type: "referral_bonus",
    purpose: "referral_welcome_bonus",
    isBonus: true,
    ref: "referral_reward",
    createdAt: FieldValue.serverTimestamp(),
  });
  tx.set(referral.referrerRef, {
    bonusBalance: FieldValue.increment(REFERRAL_BONUS_PAISE),
    totalReferralEarnings: FieldValue.increment(REFERRAL_BONUS_PAISE),
  }, { merge: true });
  tx.set(db.collection("walletLedger").doc(`${referrerId}_referral_earned_${uid}`), {
    uid: referrerId,
    amountPaise: REFERRAL_BONUS_PAISE,
    type: "referral_bonus",
    purpose: "referral_earned",
    isBonus: true,
    ref: `referral_earned_${uid}`,
    createdAt: FieldValue.serverTimestamp(),
  });
  return REFERRAL_BONUS_PAISE;
}

exports.applyReferralCode = onCall(async (request) => {
  const uid = requireUid(request);
  const myCode = `DEV_${uid.slice(-6).toUpperCase()}`;
  const rawCode = typeof request.data?.referralCode === "string" ? request.data.referralCode.trim().toUpperCase() : "";
  const userRef = db.collection("users").doc(uid);

  return db.runTransaction(async (tx) => {
    const userSnap = await tx.get(userRef);
    const data = userSnap.data() || {};
    const updates = {};
    if (!data.referralCode) {
      updates.referralCode = myCode;
    }
    if (rawCode) {
      if (rawCode === myCode || rawCode === data.referralCode) {
        throw new HttpsError("invalid-argument", "Cannot apply your own referral code.");
      }
      if (data.referredBy) {
        throw new HttpsError("already-exists", "A referral code has already been applied.");
      }
      if (data.firstRechargeCompleted === true) {
        throw new HttpsError("failed-precondition", "Referral code can only be applied before your first recharge.");
      }
      const refQuery = await tx.get(db.collection("users").where("referralCode", "==", rawCode).limit(1));
      if (refQuery.empty || refQuery.docs[0].id === uid) {
        throw new HttpsError("not-found", "Invalid referral code.");
      }
      updates.referredBy = rawCode;
    }
    if (Object.keys(updates).length > 0) {
      tx.set(userRef, updates, { merge: true });
    }
    return { referralCode: data.referralCode || myCode, referredBy: updates.referredBy || data.referredBy || null };
  });
});

// ---------------------------------------------------------------------------
// Sessions: startSession / extendSession / getAgoraToken / endSession
//
// sessions/{sessionId} (server-only writes):
//   seekerId, providerId, participants[2], type, status 'active'|'ended',
//   isFreeTrial, startedAt, endsAt (Timestamp), durationMinutes,
//   amountPaise (total charged incl. extensions), extensionCount,
//   channel, chatId (== sessionId), settled, settleAfter (only while unsettled)
// chats/{sessionId} is created alongside for participant-scoped chat.
// ---------------------------------------------------------------------------

const sessions = require('./sessions')({db,FieldValue,Timestamp,HttpsError,config:getServerConfig,id:requireId,uid:requireUid,channel:channelFor});
const INCOMING_PUSH_AWAIT_TIMEOUT_MS = 4000;

exports.startSession = onCall(CALL_PATH_WARM_OPTS, async (request) => {
  const result = await sessions.start(request);
  if (result && result.sessionId) {
    let timeoutId = null;
    try {
      await Promise.race([
        sendIncomingSessionPush(result.sessionId),
        new Promise((_, reject) => {
          timeoutId = setTimeout(
            () => reject(new Error(`incoming push timed out after ${INCOMING_PUSH_AWAIT_TIMEOUT_MS}ms`)),
            INCOMING_PUSH_AWAIT_TIMEOUT_MS
          );
        }),
      ]);
    } catch (err) {
      console.warn(`[startSession] incoming push failed for ${result.sessionId}:`, err.message);
    } finally {
      if (timeoutId) clearTimeout(timeoutId);
    }
  }
  return result;
});
exports.confirmSessionConnection = onCall(sessions.confirm);
exports.sendInitialSessionMessage = onCall(sessions.sendInitialMessage);
exports.sessionHeartbeat = onCall(sessions.heartbeat);

exports.getAgoraToken = onCall({ ...CALL_PATH_WARM_OPTS, secrets: [AGORA_APP_CERTIFICATE] }, async (request) => {
  const uid = requireUid(request);
  const sessionId = requireId((request.data || {}).sessionId, "sessionId");
  const snap = await db.collection("sessions").doc(sessionId).get();
  if (!snap.exists) throw new HttpsError("not-found", "Session not found.");
  const s = snap.data();
  if (s.seekerId !== uid && s.providerId !== uid) {
    throw new HttpsError("permission-denied", "Not a participant of this session.");
  }
  if (!CALL_TYPES.includes(s.type)) {
    throw new HttpsError("failed-precondition", "This session type has no call.");
  }
  const nowMs = Date.now();
  const endsAtMs = millisOf(s.endsAt);
  if (!["pending", "accepted", "active"].includes(s.status) || s.settled || endsAtMs <= nowMs) {
    throw new HttpsError("failed-precondition", "Session is not active.");
  }

  const appId = AGORA_APP_ID.value();
  const cert = AGORA_APP_CERTIFICATE.value();
  if (!appId || !cert) {
    throw new HttpsError("internal", "Calling is not configured.");
  }
  const channel = s.channel || channelFor(sessionId);
  const agoraUid = agoraUidFor(uid);
  const ttl = Math.max(1, Math.min(300, Math.ceil((endsAtMs - nowMs) / 1000)));
  const token = RtcTokenBuilder.buildTokenWithUid(
    appId, cert, channel, agoraUid, RtcRole.PUBLISHER, ttl, ttl
  );
  return { token, channel, uid: agoraUid, appId, expiresAt: nowMs + ttl * 1000 };
});

exports.endSession = onCall(async (request) => {
  const uid = requireUid(request);
  const sessionId = requireId((request.data || {}).sessionId, "sessionId");
  const ref = db.collection("sessions").doc(sessionId);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError("not-found", "Session not found.");
  const s = snap.data();
  const isAdmin = isPrivilegedAdmin(request);
  if (s.seekerId !== uid && s.providerId !== uid && !isAdmin) {
    throw new HttpsError("permission-denied", "Not a participant of this session.");
  }
  const result = await settleSession(sessionId, uid);
  return { sessionId, status: "ended", ...result };
});

/**
 * End (if still active) and settle a session, idempotently, in one transaction.
 * Sadhak payout = floor(50% of what the user actually paid) for paid sessions,
 * fixed 5000 paise for the free trial.
 */
async function settleSession(sessionId, endedBy) {
  const snap=await db.doc(`sessions/${sessionId}`).get();
  if (Number.isSafeInteger(snap.get('reservedPaise'))) return sessions.settle(sessionId,endedBy);
  return settleLegacySession(sessionId,endedBy);
}
async function settleLegacySession(sessionId, endedBy) {
  const sessionRef = db.collection("sessions").doc(sessionId);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(sessionRef);
    if (!snap.exists) return { skipped: true };
    const s = snap.data();
    if (s.settled) {
      return { settled: true, alreadySettled: true, sadhakPayoutPaise: s.sadhakPayoutPaise || 0 };
    }
    const providerId = s.providerId;
    const seekerId = s.seekerId;
    const isPerMinute = s.type !== "SESSION_30";

    const providerTxRef = db.collection("providers").doc(providerId)
      .collection("transactions").doc(`session_${sessionId}`);
    const providerWalletRef = db.collection("providers").doc(providerId)
      .collection("wallet").doc("summary");
    const userRef = db.collection("users").doc(seekerId);

    const callRef = db.collection("active_calls").doc(sessionId);
    const seekerLockRef = seekerId ? db.collection("sessionLocks").doc(seekerId) : null;
    const providerLockRef = providerId ? db.collection("sessionLocks").doc(providerId) : null;

    const [providerTxSnap, userSnap, callSnap, seekerLockSnap, providerLockSnap] = await Promise.all([
      tx.get(providerTxRef),
      isPerMinute ? tx.get(userRef) : Promise.resolve(null),
      tx.get(callRef),
      seekerLockRef ? tx.get(seekerLockRef) : Promise.resolve(null),
      providerLockRef ? tx.get(providerLockRef) : Promise.resolve(null),
    ]);

    const nowMs = Date.now();
    let amountPaise = Number.isInteger(s.amountPaise) ? s.amountPaise : 0;
    let actualMinutes = s.durationMinutes || 0;

    if (isPerMinute) {
      const startMs = millisOf(s.startedAt) || (s.endsAt ? millisOf(s.endsAt) - (s.durationMinutes || 1) * 60 * 1000 : nowMs);
      const endsAtMs = millisOf(s.endsAt);
      const endLimitMs = endsAtMs > 0 ? Math.min(nowMs, endsAtMs) : nowMs;
      const elapsedMs = Math.max(0, endLimitMs - startMs);
      // Bill on actual minutes used, rounded up to the next full minute
      actualMinutes = Math.max(1, Math.ceil(elapsedMs / (60 * 1000)));

      const pricePerMin = Number.isInteger(s.pricePerMinPaise) ? s.pricePerMinPaise : 0;
      const calculatedCharge = actualMinutes * pricePerMin;
      const currentBalance = userSnap ? balancePaiseOf(userSnap) : 0;
      // Never deduct more than the user's wallet balance
      amountPaise = Math.min(calculatedCharge, Math.max(0, currentBalance));

      if (amountPaise > 0) {
        tx.set(userRef, { walletBalance: FieldValue.increment(-amountPaise) }, { merge: true });
        tx.set(db.collection("walletLedger").doc(`${seekerId}_session_${sessionId}_end`), {
          uid: seekerId,
          amountPaise: -amountPaise,
          type: "session_charge",
          purpose: `session_${s.type.toLowerCase()}`,
          ref: `session_${sessionId}_end`,
          sessionId,
          providerId,
          minutesBilled: actualMinutes,
          createdAt: FieldValue.serverTimestamp(),
        });
      }
    }

    const sadhakPayoutPaise = s.isFreeTrial
      ? (s.providerAccepted === true && s.seekerParticipated === true && s.providerParticipated === true ? FREE_TRIAL.sadhakPayoutPaise : 0)
      : Math.floor(Math.max(0, amountPaise) * SADHAK_SHARE_PERCENT / 100);
    const platformSharePaise = Math.max(0, amountPaise - sadhakPayoutPaise);

    const expireAt = Timestamp.fromMillis(nowMs + 365 * 24 * 60 * 60 * 1000);
    const update = {
      settled: true,
      settledAt: FieldValue.serverTimestamp(),
      settleAfter: FieldValue.delete(),
      expireAt,
      amountPaise,
      durationMinutes: actualMinutes,
      sadhakPayoutPaise,
      sadhakShare: sadhakPayoutPaise,
      platformSharePaise,
      platformFee: platformSharePaise,
    };
    if (s.status !== "ended") {
      update.status = "ended";
      update.endedAt = FieldValue.serverTimestamp();
      update.endedBy = endedBy || "system";
      // If ended early, endsAt is pulled in so tokens/rules stop honouring it.
      if (millisOf(s.endsAt) > nowMs) update.endsAt = Timestamp.fromMillis(nowMs);
    }

    if (!providerTxSnap.exists && sadhakPayoutPaise > 0) {
      tx.set(providerTxRef, {
        id: `session_${sessionId}`,
        type: "session_earning",
        sessionType: s.type,
        isFreeTrial: !!s.isFreeTrial,
        amountPaise: sadhakPayoutPaise,
        grossPaise: amountPaise,
        sessionId,
        seekerId: s.seekerId,
        timestamp: FieldValue.serverTimestamp(),
        status: "completed",
      });
      tx.set(providerWalletRef, {
        balance: FieldValue.increment(sadhakPayoutPaise),
        totalEarnings: FieldValue.increment(sadhakPayoutPaise),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    }
    if (seekerLockSnap && seekerLockSnap.exists && seekerLockSnap.get("sessionId") === sessionId) {
      tx.delete(seekerLockRef);
    }
    if (providerLockSnap && providerLockSnap.exists && providerLockSnap.get("sessionId") === sessionId) {
      tx.delete(providerLockRef);
    }
    tx.update(sessionRef, update);
    // Mark corresponding chat and active call as ended
    tx.set(db.collection("chats").doc(sessionId), { status: "ended", expireAt, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
    if (callSnap && callSnap.exists) {
      tx.update(callRef, { status: "ENDED", endedAt: FieldValue.serverTimestamp() });
    }
    return { settled: true, sadhakPayoutPaise, amountPaise, minutesBilled: actualMinutes };
  });
}

/** Settles sessions whose time ran out or whose client stopped sending heartbeats for 60s. */
exports.settleExpiredSessions = onSchedule("every 1 minutes", async () => {
  const nowMs = Date.now();
  const now = Timestamp.fromMillis(nowMs);
  const staleHeartbeatCutoff = Timestamp.fromMillis(nowMs - 60000);
  const [expiredByEndsAtSnap, dueBySettleAfterSnap, staleActiveSnap] = await Promise.all([
    db.collection("sessions")
      .where("status", "in", ["active", "accepted", "pending"])
      .where("endsAt", "<=", now)
      .limit(200)
      .get(),
    db.collection("sessions")
      .where("settleAfter", "<=", now)
      .orderBy("settleAfter")
      .limit(200)
      .get(),
    db.collection("sessions")
      .where("status", "==", "active")
      .where("lastHeartbeatAt", "<=", staleHeartbeatCutoff)
      .limit(200)
      .get(),
  ]);

  const toSettle = new Map();
  expiredByEndsAtSnap.docs.forEach((doc) => toSettle.set(doc.id, { endedBy: "system", overrideEndMs: undefined }));
  dueBySettleAfterSnap.docs.forEach((doc) => toSettle.set(doc.id, { endedBy: "system", overrideEndMs: undefined }));
  staleActiveSnap.docs.forEach((doc) => {
    if (!toSettle.has(doc.id)) {
      const hbMs = millisOf(doc.get("lastHeartbeatAt"));
      toSettle.set(doc.id, { endedBy: "disconnect_timeout", overrideEndMs: hbMs > 0 ? hbMs : undefined });
    }
  });

  for (const [sessionId, meta] of toSettle.entries()) {
    try {
      const snap = await db.doc(`sessions/${sessionId}`).get();
      if (Number.isSafeInteger(snap.get("reservedPaise"))) {
        await sessions.settle(sessionId, meta.endedBy, meta.overrideEndMs);
      } else {
        await settleLegacySession(sessionId, meta.endedBy);
      }
    } catch (e) {
      console.error(`[settleExpiredSessions] ${sessionId}`, e);
    }
  }
});

// ---------------------------------------------------------------------------
// Text questions (legacy flow) — server-priced, balance-checked
// ---------------------------------------------------------------------------
async function resolveFcmTokens(uid, isProvider = true) {
  const tokens = new Set();
  const paths = isProvider ? [
    db.collection("providers").doc(uid).collection("private").doc("device")
  ] : [
    db.collection("users").doc(uid)
  ];

  const addTokens = (val) => {
    if (Array.isArray(val)) {
      val.forEach(x => { if (typeof x === "string" && x.trim()) tokens.add(x.trim()); });
    } else if (typeof val === "string" && val.trim()) {
      tokens.add(val.trim());
    }
  };

  const results = await Promise.allSettled(paths.map((ref) => ref.get()));
  for (const res of results) {
    if (res.status === "fulfilled" && res.value.exists) {
      const d = res.value.data() || {};
      addTokens(d.fcmToken);
      addTokens(d.fcmTokens);
    }
  }
  return Array.from(tokens);
}

async function pruneInvalidFcmToken(docRef, invalidToken) {
  if (!docRef || typeof invalidToken !== "string" || !invalidToken.trim()) return;
  const target = invalidToken.trim();
  try {
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(docRef);
      if (!snap.exists) return;
      const d = snap.data() || {};
      const patch = {};
      if (typeof d.fcmToken === "string") {
        if (d.fcmToken.trim() === target) {
          patch.fcmToken = FieldValue.delete();
        }
      } else if (Array.isArray(d.fcmToken) && d.fcmToken.includes(target)) {
        patch.fcmToken = FieldValue.arrayRemove(target);
      }
      if (typeof d.fcmTokens === "string") {
        if (d.fcmTokens.trim() === target) {
          patch.fcmTokens = FieldValue.delete();
        }
      } else if (Array.isArray(d.fcmTokens) && d.fcmTokens.includes(target)) {
        patch.fcmTokens = FieldValue.arrayRemove(target);
      }
      if (Object.keys(patch).length > 0) {
        tx.update(docRef, patch);
      }
    });
  } catch (_) {
    // Best-effort stale token cleanup
  }
}

async function sendPayoutNotification(providerId, title, body) {
  try {
    const tokens = await resolveFcmTokens(providerId, true);
    if (tokens.length === 0) return;

    const response = await getMessaging().sendEachForMulticast({
      tokens,
      notification: { title, body },
      data: { type: "payout" }
    });
    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        const err = resp.error;
        if (err && (err.code === "messaging/registration-token-not-registered" || err.code === "messaging/invalid-registration-token")) {
          const invalidToken = tokens[idx];
          pruneInvalidFcmToken(db.collection("providers").doc(providerId).collection("private").doc("device"), invalidToken).catch(() => {});
          pruneInvalidFcmToken(db.collection("providers").doc(providerId), invalidToken).catch(() => {});
          pruneInvalidFcmToken(db.collection("sadhaks").doc(providerId), invalidToken).catch(() => {});
        }
      }
    });
  } catch (e) {
    console.error("Failed to send payout notification", e);
  }
}

async function sendEarningNotification(providerId, amountPaise) {
  if (!providerId || !amountPaise || amountPaise <= 0) return;
  const rupees = Math.round(Number(amountPaise) / 100);
  await sendPayoutNotification(
    providerId,
    "नई आय प्राप्त हुई (New Earning Credited)",
    `आपके वॉलेट में ₹${rupees} जमा किए गए हैं।`
  );
}

exports.createQuestion = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const providerId = requireId(data.providerId, "providerId");
  const questionText = String(data.questionText || data.text || "").trim().slice(0, 2000);
  if (questionText.length < 5) {
    throw new HttpsError("invalid-argument", "Question must be at least 5 characters.");
  }
  const chargePaise = QUESTION_PRICE_PAISE;
  const questionRef = db.collection("questions").doc();
  const userRef = db.collection("users").doc(uid);
  const provRef = db.collection("providers").doc(providerId);
  const holdRef = db.collection("walletLedger").doc(`${uid}_question_${questionRef.id}_hold`);

  await db.runTransaction(async (tx) => {
    const [userSnap, provSnap] = await Promise.all([tx.get(userRef), tx.get(provRef)]);
    if (!provSnap.exists || isProviderBlocked(provSnap.data())) {
      throw new HttpsError("failed-precondition", "Provider is unavailable.");
    }
    if (userSnap.exists && isUserBlocked(userSnap.data())) {
      throw new HttpsError("permission-denied", "Account is suspended or blocked.");
    }
    const walletBal = balancePaiseOf(userSnap);
    const bonusBal = Number.isSafeInteger(userSnap.get("bonusBalance")) ? Math.max(0, userSnap.get("bonusBalance")) : 0;
    if (walletBal + bonusBal < chargePaise) {
      throw new HttpsError("failed-precondition", "Insufficient balance.");
    }
    const bonusHold = Math.min(bonusBal, chargePaise);
    const paidHold = Math.max(0, chargePaise - bonusHold);
    const userPatch = { reservedBalance: FieldValue.increment(chargePaise) };
    if (paidHold > 0) userPatch.walletBalance = FieldValue.increment(-paidHold);
    if (bonusHold > 0) {
      userPatch.bonusBalance = FieldValue.increment(-bonusHold);
      userPatch.bonusReservedBalance = FieldValue.increment(bonusHold);
    }
    tx.set(userRef, userPatch, { merge: true });
    tx.set(holdRef, {
      uid,
      questionId: questionRef.id,
      amountPaise: -chargePaise,
      paidAmountPaise: -paidHold,
      bonusAmountPaise: -bonusHold,
      type: "question_hold",
      purpose: "question_hold",
      ref: `question_${questionRef.id}_hold`,
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.create(questionRef, {
      id: questionRef.id,
      userId: uid,
      providerId,
      questionText,
      status: "pending",
      type: "text",
      holdPaise: chargePaise,
      paidHoldPaise: paidHold,
      bonusHoldPaise: bonusHold,
      settled: false,
      createdAt: FieldValue.serverTimestamp(),
    });
  });
  return { success: true, questionId: questionRef.id, holdPaise: chargePaise };
});

async function executeSettleQuestion(questionId) {
  const questionRef = db.collection("questions").doc(questionId);
  const sessionRef = db.collection("sessions").doc(questionId);

  return db.runTransaction(async (tx) => {
    const [questionSnap, sessionSnap] = await Promise.all([
      tx.get(questionRef),
      tx.get(sessionRef),
    ]);
    if (!questionSnap.exists) return { skipped: true, reason: "not_found" };
    const qData = questionSnap.data() || {};
    
    // Check for dream session
    if (qData.type === "dream" || qData.kind === "dream" || qData.sessionId || sessionSnap.exists) {
        if (!qData.settled) {
          tx.update(questionRef, {
            settled: true,
            settledAt: FieldValue.serverTimestamp(),
            settlementStatus: "paid_via_session"
          });
        }
        return { skipped: true, reason: "paid_via_session" };
    }

    if (qData.settled) return { alreadySettled: true, earningAmount: qData.earningAmount };
    if (qData.status !== "answered") return { skipped: true, reason: "not_answered" };

    const answerText = String(qData.answer || qData.providerAnswer || qData.answerText || "").trim();
    if (answerText.length < 20) {
      return { skipped: true, reason: "answer_too_short" };
    }

    const userId = qData.userId;
    const providerId = qData.providerId;
    if (!userId || !providerId || userId === providerId) {
      return { skipped: true, reason: "missing_participants" };
    }

    const chargePaise = QUESTION_PRICE_PAISE; // never read from the document
    const hasHold = Number(qData.holdPaise || 0) === chargePaise;
    let paidPart = chargePaise;
    let bonusPart = 0;
    if (hasHold) {
      const rawPaid = Number.isSafeInteger(qData.paidHoldPaise) ? qData.paidHoldPaise : chargePaise;
      const rawBonus = Number.isSafeInteger(qData.bonusHoldPaise) ? qData.bonusHoldPaise : 0;
      if (rawPaid < 0 || rawBonus < 0 || rawPaid + rawBonus !== chargePaise) {
        return { skipped: true, reason: "invalid_hold_split" };
      }
      paidPart = rawPaid;
      bonusPart = rawBonus;
    }
    const payoutPaise = Math.floor(Math.max(0, paidPart) * SADHAK_SHARE_PERCENT / 100);

    const userRef = db.collection("users").doc(userId);
    const provRef = db.collection("providers").doc(providerId);
    const ledgerRef = db.collection("walletLedger").doc(`${userId}_question_${questionId}`);
    const providerTxRef = db.collection("providers").doc(providerId)
      .collection("transactions").doc(`question_${questionId}`);
    const providerWalletRef = db.collection("providers").doc(providerId)
      .collection("wallet").doc("summary");

    const [userSnap, provSnap, ledgerSnap, providerTxSnap] = await Promise.all([
      tx.get(userRef), tx.get(provRef), tx.get(ledgerRef), tx.get(providerTxRef),
    ]);
    if (!provSnap.exists || isProviderBlocked(provSnap.data())) {
      tx.update(questionRef, { settlementStatus: "provider_blocked" });
      return { skipped: true, reason: "provider_blocked" };
    }
    if (ledgerSnap.exists || providerTxSnap.exists) {
      return { alreadySettled: true, earningAmount: payoutPaise };
    }
    if (hasHold) {
      const userPatch = { reservedBalance: FieldValue.increment(-chargePaise) };
      if (bonusPart > 0) userPatch.bonusReservedBalance = FieldValue.increment(-bonusPart);
      tx.set(userRef, userPatch, { merge: true });
    } else {
      if (balancePaiseOf(userSnap) < chargePaise) {
        tx.update(questionRef, { settlementStatus: "insufficient_balance" });
        return { skipped: true, reason: "insufficient_balance" };
      }
      tx.set(userRef, { walletBalance: FieldValue.increment(-chargePaise) }, { merge: true });
    }
    tx.set(ledgerRef, {
      uid: userId,
      amountPaise: -chargePaise,
      paidAmountPaise: -paidPart,
      bonusAmountPaise: -bonusPart,
      type: "question_charge",
      purpose: "question_charge",
      ref: `question_${questionId}`,
      providerId,
      questionId,
      createdAt: FieldValue.serverTimestamp(),
    });
    if (payoutPaise > 0) {
      tx.set(providerTxRef, {
        id: `question_${questionId}`,
        type: "question_earning",
        amountPaise: payoutPaise,
        grossPaise: paidPart,
        bonusExcludedPaise: bonusPart,
        questionId,
        userId,
        userName: qData.userName || "",
        timestamp: FieldValue.serverTimestamp(),
        status: "completed",
      });
      tx.set(providerWalletRef, {
        balance: FieldValue.increment(payoutPaise),
        totalEarnings: FieldValue.increment(payoutPaise),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    }
    tx.update(questionRef, {
      earningAmount: payoutPaise,
      chargedPaise: chargePaise,
      settled: true,
      settlementStatus: "settled",
      settledAt: FieldValue.serverTimestamp(),
    });

    return { success: true, questionId, earningAmount: payoutPaise, chargedPaise: chargePaise, providerId };
  });
}

exports.settleQuestion = onDocumentUpdated(
  { document: "questions/{questionId}", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};
    if (after.status !== "answered" || before.status === "answered") return null;
    const result = await executeSettleQuestion(event.params.questionId);
    if (result.success) {
        await sendEarningNotification(result.providerId, result.earningAmount);
    }
    return null;
  }
);

// Admin-only manual retry (was callable by anyone for any question).
exports.settleQuestionCallable = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const questionId = requireId((request.data || {}).questionId, "questionId");
  const res = await executeSettleQuestion(questionId);
  await logAdminAudit(request.auth.uid, "ADMIN_SETTLE_QUESTION", { questionId });
  return res;
});

// Admin-only manual settle of a session (e.g. ops fixing a stuck one).
exports.adminSettleSession = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const sessionId = requireId((request.data || {}).sessionId, "sessionId");
  const result = await settleSession(sessionId, `admin:${request.auth.uid}`);
  if (result.settled && !result.alreadySettled && result.sadhakPayoutPaise > 0) {
      // Look up providerId for notification
      const s = await db.collection("sessions").doc(sessionId).get();
      if (s.exists) await sendEarningNotification(s.data().providerId, result.sadhakPayoutPaise);
  }
  await logAdminAudit(request.auth.uid, "ADMIN_SETTLE_SESSION", { sessionId, result });
  return { sessionId, status: "ended", ...result };
});

exports.onQuestionRejected = onDocumentUpdated(
  { document: "questions/{questionId}", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};
    if (after.status === "rejected" && before.status !== "rejected") {
        if (after.sessionId) {
          await settleSession(requireId(after.sessionId, "sessionId"), "question_rejected");
          return null;
        }
        // Release upfront ₹51 hold if question was created with holdPaise and never settled.
        if (Number(after.holdPaise || 0) > 0 && after.settled !== true) {
          const questionId = event.params.questionId;
          const userId = after.userId;
          const holdPaise = Number(after.holdPaise);
          const paidHold = Number.isSafeInteger(after.paidHoldPaise) ? after.paidHoldPaise : holdPaise;
          const bonusHold = Number.isSafeInteger(after.bonusHoldPaise) ? after.bonusHoldPaise : 0;
          const releaseRef = db.collection("walletLedger").doc(`${userId}_question_${questionId}_release`);
          await db.runTransaction(async (tx) => {
            const releaseSnap = await tx.get(releaseRef);
            if (releaseSnap.exists) return;
            tx.set(releaseRef, {
              uid: userId,
              amountPaise: holdPaise,
              paidAmountPaise: paidHold,
              bonusAmountPaise: bonusHold,
              type: "refund",
              purpose: "question_hold_release",
              ref: `question_${questionId}_release`,
              questionId,
              createdAt: FieldValue.serverTimestamp(),
            });
            const userPatch = { reservedBalance: FieldValue.increment(-holdPaise) };
            if (paidHold > 0) userPatch.walletBalance = FieldValue.increment(paidHold);
            if (bonusHold > 0) {
              userPatch.bonusBalance = FieldValue.increment(bonusHold);
              userPatch.bonusReservedBalance = FieldValue.increment(-bonusHold);
            }
            tx.set(db.collection("users").doc(userId), userPatch, { merge: true });
          });
        }
    }
    return null;
  }
);

// ---------------------------------------------------------------------------
// Payout System
// ---------------------------------------------------------------------------
const MIN_PAYOUT_PAISE = 10000;

exports.setPayoutBankAccount = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const accountNumber = typeof data.accountNumber === "string" ? data.accountNumber.trim() : "";
  const ifsc = typeof data.ifsc === "string" ? data.ifsc.trim().toUpperCase() : "";
  const accountHolder = typeof data.accountHolder === "string" ? data.accountHolder.trim() : "";

  if (!/^\d{9,18}$/.test(accountNumber)) {
    throw new HttpsError("invalid-argument", "Invalid account number (must be 9 to 18 digits).");
  }
  if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) {
    throw new HttpsError("invalid-argument", "Invalid IFSC format.");
  }
  if (!accountHolder) {
    throw new HttpsError("invalid-argument", "Account holder name cannot be blank.");
  }

  const bankDocRef = db.collection("payout_destinations").doc(uid).collection("bank").doc("current");
  await db.runTransaction(async tx => {
    const providerRef=db.doc(`providers/${uid}`), provider=await tx.get(providerRef);
    if(!provider.exists || provider.get('deletionPending')) throw new HttpsError('permission-denied','Provider unavailable.');
    if(provider.get('status')==='APPROVED') throw new HttpsError('failed-precondition','Bank account is locked after approval.');
    tx.update(providerRef,{bankDetailsUpdatedAt:FieldValue.serverTimestamp()});
    tx.set(bankDocRef,{
    accountNumber,
    ifsc,
    accountHolder,
    updatedAt: FieldValue.serverTimestamp(),
  });

  });
  return { success: true };
});

exports.requestPayout = onCall(async (request) => {
  const uid = requireUid(request);
  await assertSadhakAgreement(uid);
  const data = request.data || {};
  const config = await getServerConfig();
  const minPayout = (typeof config.minPayoutPaise === "number" && config.minPayoutPaise > 0)
    ? config.minPayoutPaise
    : MIN_PAYOUT_PAISE;

  const amountPaise = Number(data.amountPaise);
  if (!Number.isInteger(amountPaise) || amountPaise < minPayout) {
    throw new HttpsError("invalid-argument", `Minimum payout is ₹${(minPayout / 100).toFixed(0)}.`);
  }

  if (data.method !== "BANK") {
    throw new HttpsError("invalid-argument", "Only BANK payout method is supported.");
  }

  const idempotencyKey = typeof data.idempotencyKey === "string" ? data.idempotencyKey.trim() : "";
  if (!/^[A-Za-z0-9_-]{8,64}$/.test(idempotencyKey)) {
    throw new HttpsError("invalid-argument", "Invalid idempotencyKey.");
  }

  const provSnap = await db.collection("providers").doc(uid).get();
  if (!provSnap.exists) {
    throw new HttpsError("permission-denied", "Only providers can request payouts.");
  }
  const provData = provSnap.data() || {};
  if (provData.status !== "APPROVED" || provData.isVerified !== true) {
    throw new HttpsError("failed-precondition", "Provider must be APPROVED and verified to request payouts.");
  }

  // Read bank account from payout_destinations/{uid}/bank/current
  const bankSnap = await db.collection("payout_destinations").doc(uid).collection("bank").doc("current").get();
  if (!bankSnap.exists) {
    throw new HttpsError("failed-precondition", "Bank details not verified.");
  }
  const bankData = bankSnap.data() || {};
  if (!bankData.accountNumber || !bankData.ifsc || !bankData.accountHolder) {
    throw new HttpsError("failed-precondition", "Bank details not verified.");
  }

  const requestRef = db.collection("providers").doc(uid).collection("payout_requests").doc(idempotencyKey);
  const existingReqSnap = await requestRef.get();
  if (existingReqSnap.exists) {
    return {
      requestId: requestRef.id,
      status: existingReqSnap.data().status,
      idempotent: true,
    };
  }

  const maskedDestination = `XXXX${bankData.accountNumber.slice(-4)} • ${bankData.ifsc.substring(0, 4)}`;
  const fullDestination = {
    method: "BANK",
    accountNumber: bankData.accountNumber,
    ifsc: bankData.ifsc,
    accountHolder: bankData.accountHolder,
    createdAt: FieldValue.serverTimestamp(),
  };

  const walletRef = db.collection("providers").doc(uid).collection("wallet").doc("summary");
  const txRef = db.collection("providers").doc(uid).collection("transactions").doc(`payout_${requestRef.id}`);
  const destRef = db.collection("payout_destinations").doc(uid).collection("requests").doc(requestRef.id);

  return db.runTransaction(async (tx) => {
    const txReqSnap = await tx.get(requestRef);
    if (txReqSnap.exists) {
      return { requestId: requestRef.id, status: txReqSnap.data().status, idempotent: true };
    }

    const currentProvider = await tx.get(db.doc(`providers/${uid}`));
    if(currentProvider.get('deletionPending') || currentProvider.get('status')!=='APPROVED' || currentProvider.get('isVerified')!==true || isProviderBlocked(currentProvider.data())) throw new HttpsError('failed-precondition','Provider is unavailable.');
    const walletSnap = await tx.get(walletRef);
    const walletData = walletSnap.exists ? walletSnap.data() || {} : {};
    const balance = walletData.balance || 0;
    const heldBalance = walletData.heldBalancePaise || 0;
    const arrears = Math.max(0, Number(walletData.arrearsPaise) || 0);
    const availableBalance = balance - heldBalance - arrears;
    if (availableBalance < amountPaise) throw new HttpsError("failed-precondition", "Insufficient available balance (some funds are held for complaints or arrears).");

    const pendingRequests = await tx.get(db.collection("providers").doc(uid).collection("payout_requests").where("status", "==", "pending"));
    if (!pendingRequests.empty) throw new HttpsError("failed-precondition", "Already have a pending payout request.");

    tx.update(walletRef, {
      balance: FieldValue.increment(-amountPaise),
      pendingPayout: FieldValue.increment(amountPaise),
      updatedAt: FieldValue.serverTimestamp(),
    });

    tx.set(requestRef, {
      providerId: uid,
      amountPaise,
      method: "BANK",
      destination: maskedDestination,
      status: "pending",
      idempotencyKey,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(txRef, {
      type: "payout",
      amountPaise: -amountPaise,
      status: "pending",
      requestId: requestRef.id,
      timestamp: FieldValue.serverTimestamp(),
    });

    tx.set(destRef, fullDestination);

    return { requestId: requestRef.id, status: "pending", newBalancePaise: balance - amountPaise };
  });
});

exports.adminGetPayoutDestination = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const providerId = requireId(data.providerId, "providerId");
  const requestId = requireId(data.requestId, "requestId");
  const auditRef = db.collection("payout_access_log").doc();
  await auditRef.set({ adminUid: request.auth.uid, providerId, requestId, at: FieldValue.serverTimestamp() });
  const snap = await db.collection("payout_destinations").doc(providerId).collection("requests").doc(requestId).get();
  if (!snap.exists) throw new HttpsError("not-found", "Destination not found.");
  return snap.data();
});

exports.adminProcessPayout = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const providerId = requireId(data.providerId, "providerId");
  const requestId = requireId(data.requestId, "requestId");
  const action = typeof data.action === "string" ? data.action.trim().toLowerCase() : "";
  const utr = typeof data.utr === "string" ? data.utr.trim() : "";
  const reason = typeof data.reason === "string" ? data.reason.trim() : "";
  if (action === "paid") {
    if (!utr || utr.length > 128) throw new HttpsError("invalid-argument", "Valid UTR required (max 128 chars).");
  } else if (action === "rejected") {
    if (!reason || reason.length > 500) throw new HttpsError("invalid-argument", "Valid reason required (max 500 chars).");
  } else {
    throw new HttpsError("invalid-argument", "Invalid action.");
  }

  // Fetch server config before starting the Firestore transaction to avoid external reads during retries.
  const config = action === "paid" ? await getServerConfig() : null;
  const tdsPercent = config && typeof config.tdsPercent === "number" ? config.tdsPercent : 0;
  if (action === "paid" && (!Number.isFinite(tdsPercent) || tdsPercent < 0 || tdsPercent > 100)) {
    throw new HttpsError("failed-precondition", "Invalid payout deductions.");
  }

  const requestRef = db.collection("providers").doc(providerId).collection("payout_requests").doc(requestId);
  const walletRef = db.collection("providers").doc(providerId).collection("wallet").doc("summary");
  const txRef = db.collection("providers").doc(providerId).collection("transactions").doc(`payout_${requestId}`);
  const destRef = db.collection("payout_destinations").doc(providerId).collection("requests").doc(requestId);

  const payoutResult = await db.runTransaction(async (tx) => {
    const requestSnap = await tx.get(requestRef);
    if (!requestSnap.exists) throw new HttpsError("not-found", "Request not found.");
    const reqData = requestSnap.data();
    if (reqData.status !== "pending") return { alreadyProcessed: true };

    const amountPaise = reqData.amountPaise;
    const adminUid = request.auth.uid;
    const purgeAfter = Timestamp.fromMillis(Date.now() + 30 * 24 * 60 * 60 * 1000);
    let notification = null;

    if (action === "paid") {
      // Platform fee (50%) was already retained at session/question settlement time;
      // Sadhak wallet balance is net of platform commission, so only statutory TDS applies at payout.
      const grossPaise = amountPaise;
      const tdsPaise = Math.round((grossPaise * tdsPercent) / 100);
      const feePaise = 0;
      const netPaise = grossPaise - tdsPaise;

      tx.update(requestRef, {
        status: "paid",
        utr,
        paidAt: FieldValue.serverTimestamp(),
        processedBy: adminUid,
        grossPaise,
        tdsPaise,
        feePaise,
        netPaise,
      });
      tx.update(walletRef, { pendingPayout: FieldValue.increment(-amountPaise), totalPaidOut: FieldValue.increment(amountPaise) });
      tx.update(txRef, { status: "completed", utr, timestamp: FieldValue.serverTimestamp() });
      tx.update(destRef, { purgeAfter });
      notification = {
        title: "Payout paid",
        body: `Payout of ₹${(netPaise / 100).toFixed(2)} paid. UTR: ${utr}`,
      };
    } else if (action === "rejected") {
      tx.update(requestRef, { status: "rejected", reason, processedAt: FieldValue.serverTimestamp(), processedBy: adminUid });
      tx.update(walletRef, { balance: FieldValue.increment(amountPaise), pendingPayout: FieldValue.increment(-amountPaise) });
      tx.update(txRef, { status: "rejected", reason, timestamp: FieldValue.serverTimestamp() });
      tx.update(destRef, { purgeAfter });
      notification = {
        title: "Payout rejected",
        body: `Payout rejected: ${reason}. Amount returned to your wallet.`,
      };
    }
    return { success: true, notification };
  });

  if (payoutResult && payoutResult.success && !payoutResult.alreadyProcessed) {
    if (payoutResult.notification) {
      sendPayoutNotification(providerId, payoutResult.notification.title, payoutResult.notification.body).catch(() => {});
    }
    await logAdminAudit(request.auth.uid, "ADMIN_PROCESS_PAYOUT", { providerId, requestId, action, utr: utr || null, reason: reason || null });
    return { success: true };
  }
  return payoutResult;
});

exports.purgePayoutDestinations = onSchedule("every 24 hours", async () => {
    const now = Timestamp.now();
    const snapshot = await db.collectionGroup("requests")
        .where("purgeAfter", "<=", now)
        .limit(200)
        .get();
    for (const doc of snapshot.docs) {
        await doc.ref.delete();
    }
});


const deletion=require('./deletion')({db,admin,FieldValue,Timestamp,HttpsError,requireUid});
exports.secureRequestAccountDeletion=onCall(deletion.request);
exports.deleteProviderAccount=exports.secureRequestAccountDeletion;
exports.secureProcessAccountDeletion=onDocumentCreated({document:'accountDeletionJobs/{uid}',database:FIRESTORE_DB_ID,
  region:'us-central1',retry:true,timeoutSeconds:540,memory:'512MiB'},deletion.process);

// ---------------------------------------------------------------------------
// Admin Control Suite & Audit Logs
// ---------------------------------------------------------------------------
async function logAdminAudit(adminUid, action, details = {}) {
  try {
    await db.collection("adminAuditLogs").add({
      adminUid,
      action,
      details,
      timestamp: FieldValue.serverTimestamp(),
      createdAt: FieldValue.serverTimestamp(),
    });
  } catch (err) {
    console.error("Failed to write admin audit log:", err);
  }
}

/**
 * Admin: Set account status for seeker or sadhak (active or suspended).
 */
exports.adminSetAccountStatus = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const userId = requireId(data.userId, "userId");
  const role = typeof data.role === "string" ? data.role.trim().toLowerCase() : "";
  if (role !== "seeker" && role !== "sadhak") {
    throw new HttpsError("invalid-argument", "Role must be 'seeker' or 'sadhak'.");
  }
  const status = typeof data.status === "string" ? data.status.trim().toLowerCase() : "";
  if (status !== "active" && status !== "suspended") {
    throw new HttpsError("invalid-argument", "Status must be 'active' or 'suspended'.");
  }

  const isSuspended = status === "suspended";
  const now = FieldValue.serverTimestamp();

  if (role === "seeker") {
    const userRef = db.collection("users").doc(userId);
    const userSnap = await userRef.get();
    if (!userSnap.exists) {
      throw new HttpsError("not-found", "User not found.");
    }
    await userRef.set({
      status,
      suspended: isSuspended,
      isSuspended,
      statusUpdatedAt: now,
      updatedAt: now,
    }, { merge: true });
  } else {
    const provRef = db.collection("providers").doc(userId);
    const sadhakRef = db.collection("sadhaks").doc(userId);
    const provSnap = await provRef.get();
    if (!provSnap.exists) {
      throw new HttpsError("not-found", "Provider not found.");
    }
    await provRef.set({
      accountStatus: status,
      suspended: isSuspended,
      isSuspended,
      statusUpdatedAt: now,
      updatedAt: now,
    }, { merge: true });

    const sadhakSnap = await sadhakRef.get();
    if (sadhakSnap.exists) {
      await sadhakRef.set({
        accountStatus: status,
        suspended: isSuspended,
        isSuspended,
        isAvailable: !isSuspended,
        ...(isSuspended ? { isOnline: false } : {}),
        statusUpdatedAt: now,
        updatedAt: now,
      }, { merge: true });
    }
  }

  // Also disable/enable Firebase Auth account and revoke tokens when suspending.
  try {
    await admin.auth().updateUser(userId, { disabled: isSuspended });
    if (isSuspended) {
      await admin.auth().revokeRefreshTokens(userId);
    }
  } catch (e) {
    if (e.code !== "auth/user-not-found") {
      console.error("[adminSetAccountStatus] Auth update failed", e.code || e.message);
    }
  }

  await logAdminAudit(request.auth.uid, "SET_ACCOUNT_STATUS", {
    userId,
    role,
    status,
  });

  return { success: true, userId, role, status };
});

/**
 * Admin: Set custom user claims for role management.
 * Only a super_admin may invoke adminSetRole.
 * Allowed roles are "super_admin", "admin", "developer", "operator", "support" and "none".
 * Only "super_admin" and "admin" receive { admin: true, role }.
 * "developer", "operator", and "support" receive { role } without admin: true.
 * For "none", remove both admin and role.
 * Calls revokeRefreshTokens(uid) after updating claims so role changes/demotions take effect immediately.
 */
exports.adminSetRole = onCall(async (request) => {
  requireRole(request, ["super_admin"]);
  const data = request.data || {};
  const uid = requireId(data.uid, "uid");
  const role = typeof data.role === "string" ? data.role.trim().toLowerCase() : "";

  const ALLOWED_ADMIN_ROLES = ["super_admin", "admin", "developer", "operator", "support", "none"];
  if (!ALLOWED_ADMIN_ROLES.includes(role)) {
    throw new HttpsError(
      "invalid-argument",
      `Invalid role. Allowed roles are: ${ALLOWED_ADMIN_ROLES.join(", ")}`
    );
  }

  if (request.auth.uid === uid) {
    throw new HttpsError("failed-precondition", "An admin cannot change their own role.");
  }

  const userRecord = await getAuth().getUser(uid);
  const existingClaims = { ...(userRecord.customClaims || {}) };

  let newClaims = { ...existingClaims };
  if (role === "none") {
    delete newClaims.admin;
    delete newClaims.role;
    newClaims.super_admin = false;
  } else if (role === "super_admin") {
    newClaims.admin = true;
    newClaims.super_admin = true;
    newClaims.role = role;
  } else if (role === "admin") {
    newClaims.admin = true;
    newClaims.super_admin = false;
    newClaims.role = role;
  } else {
    delete newClaims.admin;
    newClaims.super_admin = false;
    newClaims.role = role;
  }

  await getAuth().setCustomUserClaims(uid, newClaims);
  await getAuth().revokeRefreshTokens(uid);

  await logAdminAudit(request.auth.uid, "SET_ROLE", {
    uid,
    role,
    claims: newClaims,
  });

  return { success: true, uid, role, claims: newClaims };
});

/**
 * Admin: Instantly publish a verse.
 */
exports.adminPublishVerseNow = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  // The admin panel has no verse picker: with no verseId, publish the next active verse.
  let verseId = typeof data.verseId === "string" && data.verseId.trim() ? data.verseId.trim() : "";
  if (!verseId) {
    const next = await db.collection("verse_library")
      .where("active", "==", true)
      .orderBy("order", "asc")
      .limit(1)
      .get();
    if (next.empty) throw new HttpsError("failed-precondition", "No active verse in the library.");
    verseId = next.docs[0].id;
  }

  // The panel's library is verse_library (the rules cover it); `verses` is the legacy location.
  const libraryRef = db.collection("verse_library").doc(verseId);
  const librarySnap = await libraryRef.get();
  let verseData = null;
  if (librarySnap.exists) {
    verseData = librarySnap.data();
    await libraryRef.set({
      isPublished: true,
      publishedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });
  } else {
    const legacyRef = db.collection("verses").doc(verseId);
    const legacySnap = await legacyRef.get();
    if (!legacySnap.exists) throw new HttpsError("not-found", "Verse not found.");
    verseData = legacySnap.data();
    await legacyRef.set({
      isPublished: true,
      publishedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });
  }

  await db.collection("app_content").doc("daily_verse").set({
    activeVerseId: verseId,
    publishedAt: FieldValue.serverTimestamp(),
    ...(verseData ? { verse: verseData } : {}),
  }, { merge: true });

  await logAdminAudit(request.auth.uid, "PUBLISH_VERSE_NOW", {
    verseId,
  });

  return { success: true, verseId };
});

/**
 * Admin: Refund to user wallet in a transaction with idempotency key.
 */
exports.adminRefundToWallet = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const userId = requireId(data.userId, "userId");
  const amountPaise = Number(data.amountPaise);
  if (!Number.isInteger(amountPaise) || amountPaise <= 0 || amountPaise > MAX_ADMIN_REFUND_PAISE) {
    throw new HttpsError("invalid-argument", `amountPaise must be an integer between 1 and ${MAX_ADMIN_REFUND_PAISE}.`);
  }
  const referenceId = requireId(data.referenceId, "referenceId");
  const referenceType = typeof data.referenceType === "string" ? data.referenceType.trim().toLowerCase() : "";
  const REF_COLLECTION_MAP = {
    payment: "payments",
    order: "paymentOrders",
    session: "sessions",
    question: "questions",
    support_ticket: "support_tickets",
  };
  if (!Object.prototype.hasOwnProperty.call(REF_COLLECTION_MAP, referenceType)) {
    throw new HttpsError("invalid-argument", `referenceType must be one of: ${Object.keys(REF_COLLECTION_MAP).join(", ")}.`);
  }
  const reason = (typeof data.reason === "string" ? data.reason.trim() : "Admin refund").slice(0, 500) || "Admin refund";

  const userRef = db.collection("users").doc(userId);
  const referenceRef = db.collection(REF_COLLECTION_MAP[referenceType]).doc(referenceId);
  const refundDocId = `refund_${referenceId}`;
  const ledgerRef = db.collection("walletLedger").doc(refundDocId);
  const refundRef = db.collection("refunds").doc(refundDocId);

  const safeLedgerDocId = (prefix, rawId) => {
    if (typeof rawId !== "string") return null;
    const trimmed = rawId.trim();
    if (!trimmed || trimmed.includes("/") || trimmed.length > 200) return null;
    return `${prefix}${trimmed}`;
  };

  const result = await db.runTransaction(async (tx) => {
    const [ledgerSnap, userSnap, refSnap] = await Promise.all([
      tx.get(ledgerRef),
      tx.get(userRef),
      tx.get(referenceRef),
    ]);
    if (ledgerSnap.exists) {
      return { success: true, alreadyProcessed: true, refundId: refundDocId };
    }
    if (!userSnap.exists) {
      throw new HttpsError("not-found", "User not found.");
    }
    if (!refSnap.exists) {
      throw new HttpsError("not-found", `Referenced ${referenceType} not found.`);
    }
    const refData = refSnap.data() || {};
    const refOwner = refData.uid || refData.userId || refData.seekerId || "";
    if (refOwner !== userId) {
      throw new HttpsError("permission-denied", `Referenced ${referenceType} does not belong to this user.`);
    }
    if (referenceType === "order" && refData.status !== "paid") {
      throw new HttpsError("failed-precondition", "Cannot refund an unpaid order.");
    }
    if (referenceType === "payment" && refData.status !== "credited") {
      throw new HttpsError("failed-precondition", "Cannot refund a payment that has not been credited.");
    }
    if (referenceType !== "support_ticket") {
      const maxSourceAmount = Number(refData.amountPaise ?? refData.chargedPaise ?? refData.charged ?? 0);
      if (!Number.isInteger(maxSourceAmount) || maxSourceAmount <= 0 || amountPaise > maxSourceAmount) {
        throw new HttpsError("failed-precondition", `Refund amount exceeds the referenced ${referenceType} amount.`);
      }
    }

    // Cross-check linked refund ledger entries so the same recharge/session cannot be refunded twice
    // under different reference types (e.g., order vs payment vs complaint_upheld vs support_ticket).
    const linkedLedgerIds = new Set();
    if (referenceType === "order") {
      const linkedPay = safeLedgerDocId("refund_", refData.paymentId);
      if (linkedPay) linkedLedgerIds.add(linkedPay);
    } else if (referenceType === "payment") {
      const linkedOrder = safeLedgerDocId("refund_", refData.orderId);
      if (linkedOrder) linkedLedgerIds.add(linkedOrder);
    } else if (referenceType === "session") {
      linkedLedgerIds.add(`complaint_upheld_${referenceId}`);
    } else if (referenceType === "support_ticket") {
      const linkedOrder = safeLedgerDocId("refund_", refData.orderId);
      const linkedPay = safeLedgerDocId("refund_", refData.paymentId);
      const linkedSessionRefund = safeLedgerDocId("refund_", refData.sessionId);
      const linkedComplaint = safeLedgerDocId("complaint_upheld_", refData.sessionId);
      if (linkedOrder) linkedLedgerIds.add(linkedOrder);
      if (linkedPay) linkedLedgerIds.add(linkedPay);
      if (linkedSessionRefund) linkedLedgerIds.add(linkedSessionRefund);
      if (linkedComplaint) linkedLedgerIds.add(linkedComplaint);
    }
    linkedLedgerIds.delete(refundDocId);
    if (linkedLedgerIds.size > 0) {
      const linkedSnaps = await Promise.all(
        Array.from(linkedLedgerIds).map((id) => tx.get(db.collection("walletLedger").doc(id)))
      );
      if (linkedSnaps.some((s) => s.exists)) {
        throw new HttpsError("already-exists", `A refund has already been issued for this ${referenceType}.`);
      }
    }

    const nowTs = FieldValue.serverTimestamp();
    const isRechargeSource = referenceType === "order" || referenceType === "payment";
    const rzpPaymentId = referenceType === "payment" ? referenceId : (typeof refData.paymentId === "string" ? refData.paymentId : "");
    if (isRechargeSource && !rzpPaymentId) {
      throw new HttpsError("failed-precondition", "Missing Razorpay paymentId for recharge refund.");
    }

    const refundPayload = {
      id: refundDocId,
      uid: userId,
      userId,
      amountPaise,
      type: isRechargeSource ? "razorpay_refund" : "admin_refund",
      purpose: "refund",
      ref: refundDocId,
      referenceId,
      referenceType,
      reason,
      status: isRechargeSource ? "pending_razorpay" : "completed",
      refundedBy: request.auth.uid,
      createdAt: nowTs,
    };

    // Never double-credit a recharge already in the wallet; order/payment refunds go back via Razorpay API.
    if (!isRechargeSource) {
      tx.set(userRef, { walletBalance: FieldValue.increment(amountPaise) }, { merge: true });
      tx.set(ledgerRef, refundPayload);
    }
    tx.set(refundRef, refundPayload);

    return {
      success: true,
      refundId: refundDocId,
      isRechargeSource,
      rzpPaymentId,
      creditedPaise: isRechargeSource ? 0 : amountPaise,
    };
  });

  if (result && result.success && !result.alreadyProcessed && result.isRechargeSource && result.rzpPaymentId) {
    const idempotencyKey = `refund_${referenceId}_${refundDocId}`;
    try {
      const rzpRefund = await razorpayClient().payments.refund(result.rzpPaymentId, {
        amount: amountPaise,
        notes: { reason, refundId: refundDocId, referenceType, referenceId, idempotencyKey },
      });
      await refundRef.set({
        status: "completed",
        idempotencyKey,
        razorpayRefundId: rzpRefund?.id || "",
        completedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
      result.razorpayRefundId = rzpRefund?.id || "";
    } catch (err) {
      const statusCode = Number(err?.statusCode || 0);
      const nextStatus = statusCode >= 400 && statusCode < 500 ? "failed" : "needs_reconciliation";
      await refundRef.set({
        status: nextStatus,
        idempotencyKey,
        error: String(err?.message || "Razorpay refund failed").slice(0, 300),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
      throw new HttpsError("internal", "Razorpay refund failed.");
    }
  }

  if (result && result.success && !result.alreadyProcessed) {
    await logAdminAudit(request.auth.uid, "REFUND_TO_WALLET", {
      userId,
      amountPaise,
      referenceId,
      referenceType,
      reason,
      razorpayRefund: !!result.isRechargeSource,
    });
  }

  return result;
});

/**
 * Admin: Review Sadhak application (APPROVED or REJECTED).
 * On approval, updates public sadhaks/{id} doc with public fields only (no phone, email, KYC).
 * Does NOT write any made-up default values.
 * rating starts at 0 and totalReviews at 0 unless real review data exists.
 * If name, at least one price, or languages are missing, refuse approval with failed-precondition "Profile incomplete: <missing fields>".
 * Decision is case-insensitive, stored in uppercase.
 */
/**
 * The provider app writes `spokenLanguages`; older and admin-written documents may hold
 * `languages`. Approval and the public profile use the canonical `languages` array.
 */
function providerLanguages(provData) {
  const source = (Array.isArray(provData.languages) && provData.languages.length > 0)
    ? provData.languages
    : provData.spokenLanguages;
  if (Array.isArray(source)) return source.map(v => String(v).trim()).filter(Boolean).slice(0, 20);
  if (typeof source === "string") return source.split(",").map(v => v.trim()).filter(Boolean).slice(0, 20);
  return [];
}

exports.adminReviewSadhak = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const providerId = requireId(data.providerId, "providerId");
  const decisionUpper = typeof data.decision === "string" ? data.decision.trim().toUpperCase() : "";
  if (decisionUpper !== "APPROVED" && decisionUpper !== "REJECTED") {
    throw new HttpsError("invalid-argument", "decision must be 'APPROVED' or 'REJECTED'.");
  }
  const rawReason = typeof data.reason === "string" ? data.reason.trim() : "";
  if (rawReason.length > 1000) {
    throw new HttpsError("invalid-argument", "Reason must be 1000 characters or fewer.");
  }
  const reason = rawReason;
  if (decisionUpper === "REJECTED" && !reason) {
    throw new HttpsError("invalid-argument", "Rejection reason is required.");
  }

  const provRef = db.collection("providers").doc(providerId);
  const sadhakRef = db.collection("sadhaks").doc(providerId);

  let isVerified = false;
  let rejectionReason = null;

  await db.runTransaction(async tx => {
  const provSnap = await tx.get(provRef);
  const requestId = data.requestId ? requireId(data.requestId,'requestId') : null;
  const queue = requestId ? await tx.get(db.doc(`verification_requests/${requestId}`)) : null;
  const sadhakSnap = await tx.get(sadhakRef);
  if(queue && (!queue.exists || queue.get('providerId') !== providerId)) throw new HttpsError('invalid-argument','Verification request does not match provider.');
  if(queue && queue.get('status') !== 'PENDING') throw new HttpsError('failed-precondition','Verification already reviewed.');
  if (!provSnap.exists) {
    throw new HttpsError("not-found", "Provider not found.");
  }
  const provData = provSnap.data() || {};

  isVerified = decisionUpper === "APPROVED";
  rejectionReason = decisionUpper === "REJECTED" ? reason : null;

  if (decisionUpper === "APPROVED") {
    const missing = [];
    const hasName = (typeof provData.name === "string" && provData.name.trim().length > 0) ||
                    (typeof provData.displayName === "string" && provData.displayName.trim().length > 0);
    if (!hasName) {
      missing.push("name");
    }

    if (!validRates(provData)) {
      throw new HttpsError("failed-precondition", "Invalid rates (chat/call rate must be integer 5-100, 30-min session price must be integer 199-2999).");
    }
    const chatPrice = provData.chatPricePerMin;
    const callPrice = provData.callPricePerMin;
    const sessionPrice = provData.sessionPrice30Min;
    const hasChatPrice = Number.isInteger(chatPrice) && chatPrice >= 5 && chatPrice <= 100;
    const hasCallPrice = Number.isInteger(callPrice) && callPrice >= 5 && callPrice <= 100;
    const hasSessionPrice = Number.isInteger(sessionPrice) && sessionPrice >= 199 && sessionPrice <= 2999;
    if (!hasChatPrice && !hasCallPrice && !hasSessionPrice) {
      missing.push("at least one valid price");
    }

    const languages = providerLanguages(provData);
    if (languages.length === 0) {
      missing.push("languages");
    }

    if (missing.length > 0) {
      throw new HttpsError("failed-precondition", `Profile incomplete: ${missing.join(", ")}`);
    }

    // Copy a field only if it really exists on providers/{id}.
    // rating starts at 0 and totalReviews at 0 unless real review data exists.
    const publicData = {
      id: providerId,
      status: "APPROVED",
      isVerified: true,
      updatedAt: FieldValue.serverTimestamp(),
      rating: typeof provData.rating === "number" ? provData.rating : 0,
      totalReviews: Number.isInteger(provData.totalReviews)
        ? provData.totalReviews
        : (Number.isInteger(provData.reviewsCount) ? provData.reviewsCount : 0),
    };

    if (typeof provData.name === "string" && provData.name.trim().length > 0) {
      publicData.name = provData.name.trim();
    }
    if (typeof provData.displayName === "string" && provData.displayName.trim().length > 0) {
      publicData.displayName = provData.displayName.trim();
    }
    if (!publicData.name && publicData.displayName) {
      publicData.name = publicData.displayName;
    }
    if (!publicData.displayName && publicData.name) {
      publicData.displayName = publicData.name;
    }

    if (typeof provData.bio === "string" && provData.bio.trim().length > 0) {
      publicData.bio = provData.bio.trim();
    }
    if (typeof provData.photo === "string" && provData.photo.trim().length > 0) {
      publicData.photo = provData.photo.trim();
    }
    if (typeof provData.avatarUrl === "string" && provData.avatarUrl.trim().length > 0) {
      publicData.avatarUrl = provData.avatarUrl.trim();
    }
    if (languages.length > 0) {
      publicData.languages = languages;
    }
    if (Array.isArray(provData.specialities) && provData.specialities.length > 0) {
      publicData.specialities = provData.specialities;
    }
    if (Array.isArray(provData.categories) && provData.categories.length > 0) {
      publicData.categories = provData.categories;
    }
    if (provData.experienceYears != null) {
      publicData.experienceYears = provData.experienceYears;
    }
    if (provData.chatPricePerMin != null) {
      publicData.chatPricePerMin = provData.chatPricePerMin;
    }
    if (provData.callPricePerMin != null) {
      publicData.callPricePerMin = provData.callPricePerMin;
    }
    if (provData.sessionPrice30Min != null) {
      publicData.sessionPrice30Min = provData.sessionPrice30Min;
    }
    if (typeof provData.isAvailable === "boolean") {
      publicData.isAvailable = provData.isAvailable;
    } else {
      publicData.isAvailable = true;
    }
    if (typeof provData.isOnline === "boolean") {
      publicData.isOnline = provData.isOnline;
    }
    if (provData.acceptedAgreementVersion) {
      publicData.acceptedAgreementVersion = provData.acceptedAgreementVersion;
    }
    publicData.agreementPending = false;

    tx.set(provRef,{
      status: "APPROVED",
      isVerified: true,
      agreementPending: false,
      rejectionReason: null,
      reviewedBy: request.auth.uid,
      reviewedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });

    tx.set(sadhakRef,publicData, { merge: true });
  } else if (decisionUpper === "REJECTED") {
    tx.set(provRef,{
      status: "REJECTED",
      isVerified: false,
      rejectionReason,
      reviewedBy: request.auth.uid,
      reviewedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });

    if (sadhakSnap.exists) {
      tx.set(sadhakRef,{
        status: "REJECTED",
        isVerified: false,
        isAvailable: false,
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    }
  }

  if(queue) tx.update(queue.ref,{status:decisionUpper==='APPROVED'?'VERIFIED':'REJECTED',reviewedBy:request.auth.uid,
    reviewedAt:FieldValue.serverTimestamp(),rejectionReason:reason});
  });

  await logAdminAudit(request.auth.uid, "REVIEW_SADHAK", {
    providerId,
    decision: decisionUpper,
    reason: rejectionReason,
  });

  return { success: true, providerId, decision: decisionUpper, isVerified };
});

// ---------------------------------------------------------------------------
/**
 * Admin: Send a push notification to a topic or specific user/sadhak.
 * Rate limit: 10 broadcasts (topics) per hour.
 */
exports.adminSendNotification = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const title = String(data.title || "").trim();
  const body = String(data.body || "").trim();
  const imageUrl = validateNotificationUrl(data.imageUrl, "imageUrl", false);
  const link = validateNotificationUrl(data.link, "link", true);
  const audience = String(data.audience || "").trim();
  const targetId = (audience === "user" || audience === "sadhak")
    ? requireId(data.targetId, "targetId")
    : "";

  if (!title || title.length > 60) throw new HttpsError("invalid-argument", "Title required (max 60).");
  if (!body || body.length > 200) throw new HttpsError("invalid-argument", "Body required (max 200).");
  if (!["all_users", "all_sadhaks", "user", "sadhak"].includes(audience)) {
    throw new HttpsError("invalid-argument", "Invalid audience.");
  }

  // Atomic rate limit for broadcasts (10/hour per bucket) inside a Firestore transaction.
  if (audience === "all_users" || audience === "all_sadhaks") {
    const hourBucket = Math.floor(Date.now() / (60 * 60 * 1000));
    const counterRef = db.collection("notification_rate_limits").doc(`broadcast_${hourBucket}`);
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(counterRef);
      const count = snap.exists ? Number(snap.get("count") || 0) : 0;
      if (count >= BROADCAST_RATE_LIMIT_PER_HOUR) {
        throw new HttpsError("resource-exhausted", "Broadcast rate limit reached (10/hr).");
      }
      tx.set(counterRef, {
        count: count + 1,
        hourBucket,
        updatedAt: FieldValue.serverTimestamp(),
        expireAt: Timestamp.fromMillis((hourBucket + 2) * 60 * 60 * 1000),
      }, { merge: true });
    });
  }

  const message = {
    notification: { title, body },
    data: { title, body }
  };
  if (imageUrl) {
    message.notification.imageUrl = imageUrl;
    message.data.imageUrl = imageUrl;
  }
  if (link) message.data.link = link;

  let successCount = 0;
  let failureCount = 0;

  try {
    if (audience === "all_users" || audience === "all_sadhaks") {
      message.topic = audience;
      await getMessaging().send(message);
      successCount = 1; // Topic sends are counted as 1 broadcast
    } else {
      let tokens = [];
      if (audience === "sadhak") {
        tokens = await resolveFcmTokens(targetId, true);
      } else {
        tokens = await resolveFcmTokens(targetId, false);
      }

      if (tokens.length === 0) {
        failureCount = 1;
      } else {
        message.tokens = tokens;
        delete message.token;
        try {
          const response = await getMessaging().sendEachForMulticast(message);
          let sent = 0;
          response.responses.forEach((resp, idx) => {
            if (resp.success) {
              sent++;
            } else {
              const err = resp.error;
              if (err && (err.code === "messaging/registration-token-not-registered" || err.code === "messaging/invalid-registration-token")) {
                const invalidToken = tokens[idx];
                if (audience === "sadhak") {
                  pruneInvalidFcmToken(db.collection("providers").doc(targetId).collection("private").doc("device"), invalidToken).catch(() => {});
                  pruneInvalidFcmToken(db.collection("providers").doc(targetId), invalidToken).catch(() => {});
                  pruneInvalidFcmToken(db.collection("sadhaks").doc(targetId), invalidToken).catch(() => {});
                } else {
                  pruneInvalidFcmToken(db.collection("users").doc(targetId), invalidToken).catch(() => {});
                }
              }
            }
          });
          successCount = sent > 0 ? 1 : 0;
          failureCount = sent > 0 ? 0 : 1;
        } catch (e) {
          failureCount = 1;
        }
      }
    }
  } catch (e) {
    console.error("FCM Send Error", e);
    failureCount = (audience === "all_users" || audience === "all_sadhaks") ? 1 : failureCount;
  }

  await db.collection("notification_log").add({
    adminUid: request.auth.uid,
    audience,
    targetId: targetId || null,
    title,
    body,
    sentAt: FieldValue.serverTimestamp(),
    successCount,
    failureCount,
  });

  return { success: successCount > 0, successCount, failureCount };
});



exports.goOnline = onCall(async (request) => {
  const uid = requireUid(request);
  await assertSadhakAgreement(uid);
  const p=await db.doc(`providers/${uid}`).get();
  if(p.get('status')!=='APPROVED' || p.get('isVerified')!==true) throw new HttpsError('permission-denied','Provider approval required.');
  if (isProviderBlocked(p.data())) {
    throw new HttpsError('permission-denied', 'Provider account is suspended or unavailable.');
  }
  const isOnline = request.data?.isOnline !== false;

  const update = {
    isOnline,
    availability: isOnline ? "available" : "unavailable",
    isAvailable: isOnline,
    lastActiveAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  };

  await Promise.all([
    db.collection("sadhaks").doc(uid).set(update, { merge: true }),
    db.collection("providers").doc(uid).set(update, { merge: true }),
  ]);

  return { success: true, isOnline, uid };
});
exports.acceptSession = onCall(CALL_PATH_WARM_OPTS, sessions.accept);
exports.acceptCall = onCall(async request => {
  const uid=requireUid(request), callId=requireId(request.data?.callId,'callId');
  const ref=db.doc(`active_calls/${callId}`), snap=await ref.get();
  if(!snap.exists) throw new HttpsError('not-found','Call not found.');
  if(snap.get('providerId')!==uid) throw new HttpsError('permission-denied','Not the assigned provider.');
  if(!['ringing','CALLING','WAITING','ACCEPTED'].includes(snap.get('status'))) throw new HttpsError('failed-precondition','Call is not awaiting acceptance.');
  const result=await sessions.accept({...request,data:{sessionId:snap.get('sessionId')}});
  await ref.update({status:'ACCEPTED',acceptedAt:FieldValue.serverTimestamp()});
  return result;
});

exports.adminGetAgreementAcceptances = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  let query = db.collection("sadhakAgreementAcceptances");
  if (data.sadhakId || data.uid) {
    query = query.where("uid", "==", data.sadhakId || data.uid);
  }
  if (data.version) {
    query = query.where("version", "==", data.version);
  }
  query = query.orderBy("acceptedAt", "desc").limit(Math.min(Number(data.limit) || 100, 500));
  const snap = await query.get();
  return {
    count: snap.size,
    acceptances: snap.docs.map(doc => ({ id: doc.id, ...doc.data() })),
  };
});

exports.updateSadhakRates = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const ratesPatch = {};
  if (data.chatPricePerMin !== undefined) ratesPatch.chatPricePerMin = Number(data.chatPricePerMin);
  if (data.callPricePerMin !== undefined) ratesPatch.callPricePerMin = Number(data.callPricePerMin);
  if (data.sessionPrice30Min !== undefined) ratesPatch.sessionPrice30Min = Number(data.sessionPrice30Min);

  if (Object.keys(ratesPatch).length === 0) {
    throw new HttpsError("invalid-argument", "At least one rate (chatPricePerMin, callPricePerMin, or sessionPrice30Min) is required.");
  }
  if (!validRates(ratesPatch)) {
    throw new HttpsError("invalid-argument", "Invalid rates: chat/call rate must be integer ₹5–₹100/min and 30-min session price must be integer ₹199–₹2,999.");
  }

  const update = {
    ...ratesPatch,
    updatedAt: FieldValue.serverTimestamp(),
  };
  const provRef = db.collection("providers").doc(uid);
  const sadhakRef = db.collection("sadhaks").doc(uid);
  await db.runTransaction(async (tx) => {
    const [provSnap, sadhakSnap] = await Promise.all([tx.get(provRef), tx.get(sadhakRef)]);
    if (!provSnap.exists) {
      throw new HttpsError("not-found", "Provider profile not found.");
    }
    if (isProviderBlocked(provSnap.data())) {
      throw new HttpsError("permission-denied", "Provider account is suspended or pending deletion.");
    }
    tx.update(provRef, update);
    if (sadhakSnap.exists) {
      tx.update(sadhakRef, update);
    }
  });
  return { success: true, ...ratesPatch };
});

exports.onSadhakStatusUpdated = onDocumentUpdated(
  { document: "sadhaks/{sadhakId}", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const before = event.data?.before?.data() || {};
    const after = event.data?.after?.data() || {};

    const ratesChanged =
      after.chatPricePerMin !== before.chatPricePerMin ||
      after.callPricePerMin !== before.callPricePerMin ||
      after.sessionPrice30Min !== before.sessionPrice30Min;
    if (ratesChanged) {
      if (!validRates(after)) {
        const revertRates = {};
        if (before.chatPricePerMin !== undefined) revertRates.chatPricePerMin = before.chatPricePerMin;
        if (before.callPricePerMin !== undefined) revertRates.callPricePerMin = before.callPricePerMin;
        if (before.sessionPrice30Min !== undefined) revertRates.sessionPrice30Min = before.sessionPrice30Min;
        await event.data.after.ref.update(revertRates).catch(() => {});
        return null;
      }
      const syncRates = { updatedAt: FieldValue.serverTimestamp() };
      if (after.chatPricePerMin !== undefined) syncRates.chatPricePerMin = after.chatPricePerMin;
      if (after.callPricePerMin !== undefined) syncRates.callPricePerMin = after.callPricePerMin;
      if (after.sessionPrice30Min !== undefined) syncRates.sessionPrice30Min = after.sessionPrice30Min;
      await db.collection("providers").doc(event.params.sadhakId).set(syncRates, { merge: true }).catch(() => {});
    }

    const wentOnline = (after.isOnline === true || after.isAvailable === true || after.availability === true || after.availability === "available") &&
                       (before.isOnline !== true && before.isAvailable !== true && before.availability !== true && before.availability !== "available");
    if (!wentOnline) return null;

    const config = await getServerConfig();
    const requiredVersion = config.agreementVersion || "2.0";
    const provSnap = await db.collection("providers").doc(event.params.sadhakId).get().catch(() => null);
    const provData = provSnap && provSnap.exists ? (provSnap.data() || {}) : {};
    const accepted = after.acceptedAgreementVersion === requiredVersion ||
      provData.acceptedAgreementVersion === requiredVersion;
    const isApproved = (after.status === "APPROVED" && after.isVerified === true) ||
      (provData.status === "APPROVED" && provData.isVerified === true);
    if (!accepted || !isApproved) {
      console.warn(`[onSadhakStatusUpdated] Reverting online status for ${event.params.sadhakId}: accepted=${accepted}, isApproved=${isApproved}`);
      const revertPatch = {
        isOnline: false,
        isAvailable: false,
        availability: "unavailable",
        ...(accepted ? {} : { agreementPending: true }),
      };
      await event.data.after.ref.update(revertPatch);
      await db.collection("providers").doc(event.params.sadhakId).update(revertPatch).catch(() => {});
    }
    return null;
  }
);


exports.adminClawbackFreeTrial = onCall(async (request) => {
  requireRole(request, ["super_admin"]);
  const data = request.data || {};
  const uid = requireId(data.uid, "uid");
  const idempotencyKey = requireId(data.idempotencyKey, "idempotencyKey");
  const amount = Number(data.amountPaise);
  if (!Number.isInteger(amount) || amount <= 0 || amount > MAX_CLAWBACK_PAISE) {
    throw new HttpsError("invalid-argument", `amountPaise must be an integer between 1 and ${MAX_CLAWBACK_PAISE}.`);
  }

  const provRef = db.collection("providers").doc(uid);
  const walletRef = provRef.collection("wallet").doc("summary");
  const clawbackId = `clawback_${idempotencyKey}`;
  const txRef = provRef.collection("transactions").doc(clawbackId);
  const auditRef = db.collection("adminAuditLogs").doc(clawbackId);

  return db.runTransaction(async (tx) => {
    const [provSnap, walletSnap, existingTx] = await Promise.all([
      tx.get(provRef),
      tx.get(walletRef),
      tx.get(txRef),
    ]);
    if (existingTx.exists) {
      return { success: true, alreadyProcessed: true, clawbackId };
    }
    if (!provSnap.exists) {
      throw new HttpsError("not-found", "Provider not found.");
    }
    const currentBalance = walletSnap.exists ? Number(walletSnap.get("balance") || 0) : 0;
    const heldBalance = walletSnap.exists ? Math.max(0, Number(walletSnap.get("heldBalancePaise") || 0)) : 0;
    if (currentBalance - heldBalance < amount) {
      throw new HttpsError("failed-precondition", "Insufficient available provider wallet balance for clawback (funds held for complaints).");
    }
    const currentTotalEarnings = walletSnap.exists ? Number(walletSnap.get("totalEarnings") || 0) : 0;
    tx.set(walletRef, {
      balance: currentBalance - amount,
      totalEarnings: Math.max(0, currentTotalEarnings - amount),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });
    tx.set(txRef, {
      id: clawbackId,
      type: "clawback",
      amountPaise: -amount,
      reason: "free_trial_abuse_clawback",
      timestamp: FieldValue.serverTimestamp(),
    });
    tx.set(auditRef, {
      adminUid: request.auth.uid,
      action: "CLAWBACK_FREE_TRIAL",
      providerId: uid,
      amountPaise: amount,
      idempotencyKey,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { success: true, clawbackId, debitedPaise: amount, newBalancePaise: currentBalance - amount };
  });
});

// ---------------------------------------------------------------------------
// Chat & Conversation Retention: 1 Year Auto-Delete (Daily 03:00 Asia/Kolkata)
// ---------------------------------------------------------------------------
function getRecordMillis(val) {
  if (!val) return null;
  if (typeof val === "number") return val;
  if (typeof val.toMillis === "function") return val.toMillis();
  if (typeof val.toDate === "function") return val.toDate().getTime();
  if (val instanceof Date) return val.getTime();
  return null;
}

async function executeCleanupOldConversations() {
  const RETENTION_MS = 365 * 24 * 60 * 60 * 1000; // 365 days
  const cutoffMs = Date.now() - RETENTION_MS;
  const BATCH_LIMIT = 400;

  let deletedMessagesCount = 0;
  let deletedChatsCount = 0;
  let redactedQuestionsCount = 0;

  let batch = db.batch();
  let batchOps = 0;

  async function flushBatch() {
    if (batchOps > 0) {
      await batch.commit();
      batch = db.batch();
      batchOps = 0;
    }
  }

  // 1. Process chats/{chatId}/messages & chats/{chatId} (cursor-paginated across all docs)
  let chatCursor = null;
  for (;;) {
    let cq = db.collection("chats").orderBy("__name__").limit(BATCH_LIMIT);
    if (chatCursor) cq = cq.startAfter(chatCursor);
    const chatsSnap = await cq.get();
    if (chatsSnap.empty) break;

    for (const chatDoc of chatsSnap.docs) {
      const chatData = chatDoc.data() || {};
      let msgCursor = null;
      let allDeleted = true;
      for (;;) {
        let mq = chatDoc.ref.collection("messages").orderBy("__name__").limit(BATCH_LIMIT);
        if (msgCursor) mq = mq.startAfter(msgCursor);
        const messagesSnap = await mq.get();
        if (messagesSnap.empty) break;

        for (const msgDoc of messagesSnap.docs) {
          const msgData = msgDoc.data() || {};
          const msgTime = getRecordMillis(msgData.timestamp) || getRecordMillis(msgData.createdAt);
          if (msgTime && msgTime <= cutoffMs) {
            batch.delete(msgDoc.ref);
            batchOps++;
            deletedMessagesCount++;
            if (batchOps >= BATCH_LIMIT) await flushBatch();
          } else {
            allDeleted = false;
          }
        }
        msgCursor = messagesSnap.docs[messagesSnap.docs.length - 1];
        if (messagesSnap.size < BATCH_LIMIT) break;
      }

      const chatCreatedMs = getRecordMillis(chatData.createdAt);
      if (allDeleted && chatCreatedMs && chatCreatedMs <= cutoffMs) {
        batch.delete(chatDoc.ref);
        batchOps++;
        deletedChatsCount++;
        if (batchOps >= BATCH_LIMIT) await flushBatch();
      }
    }
    chatCursor = chatsSnap.docs[chatsSnap.docs.length - 1];
    if (chatsSnap.size < BATCH_LIMIT) break;
  }

  // 2. Process questions collection: answered or closed > 365 days old (cursor-paginated)
  let qCursor = null;
  for (;;) {
    let qq = db.collection("questions").orderBy("__name__").limit(BATCH_LIMIT);
    if (qCursor) qq = qq.startAfter(qCursor);
    const questionsSnap = await qq.get();
    if (questionsSnap.empty) break;

    for (const qDoc of questionsSnap.docs) {
      const qData = qDoc.data() || {};
      const status = (qData.status || "").toLowerCase();
      if (status === "answered" || status === "closed") {
        const qTime = getRecordMillis(qData.answeredAt) ||
                      getRecordMillis(qData.closedAt) ||
                      getRecordMillis(qData.settledAt) ||
                      getRecordMillis(qData.createdAt) ||
                      getRecordMillis(qData.updatedAt);

        if (qTime && qTime <= cutoffMs) {
          const redactionUpdates = {};
          for (const key of ["questionText", "text", "question", "providerAnswer", "answer", "answerText"]) {
            if (qData[key] !== undefined) redactionUpdates[key] = FieldValue.delete();
          }
          if (Object.keys(redactionUpdates).length > 0) {
            batch.update(qDoc.ref, redactionUpdates);
            batchOps++;
            redactedQuestionsCount++;
            if (batchOps >= BATCH_LIMIT) await flushBatch();
          }
        }
      }
    }
    qCursor = questionsSnap.docs[questionsSnap.docs.length - 1];
    if (questionsSnap.size < BATCH_LIMIT) break;
  }

  // 3. Scrub PII (names/phone/questionText) from sessions older than 1 year while retaining financial amounts for 8 years.
  let sCursor = null;
  for (;;) {
    let sq = db.collection("sessions").where("settled", "==", true).orderBy("__name__").limit(BATCH_LIMIT);
    if (sCursor) sq = sq.startAfter(sCursor);
    const sessionsSnap = await sq.get();
    if (sessionsSnap.empty) break;
    for (const sDoc of sessionsSnap.docs) {
      const sData = sDoc.data() || {};
      const sTime = getRecordMillis(sData.settledAt) || getRecordMillis(sData.endedAt) || getRecordMillis(sData.createdAt);
      if (sTime && sTime <= cutoffMs && !sData.piiScrubbed) {
        batch.update(sDoc.ref, {
          seekerName: FieldValue.delete(),
          providerName: FieldValue.delete(),
          questionText: FieldValue.delete(),
          phone: FieldValue.delete(),
          phoneNumber: FieldValue.delete(),
          piiScrubbed: true,
        });
        batchOps++;
        if (batchOps >= BATCH_LIMIT) await flushBatch();
      }
    }
    sCursor = sessionsSnap.docs[sessionsSnap.docs.length - 1];
    if (sessionsSnap.size < BATCH_LIMIT) break;
  }

  await flushBatch();

  console.log(`cleanupOldConversations complete: deleted ${deletedMessagesCount} messages, ${deletedChatsCount} chat docs, redacted text on ${redactedQuestionsCount} questions.`);
  return {
    success: true,
    deletedMessagesCount,
    deletedChatsCount,
    redactedQuestionsCount,
    executedAt: new Date().toISOString()
  };
}

exports.cleanupOldConversations = onSchedule({
  schedule: "0 3 * * *",
  timeZone: "Asia/Kolkata"
}, async () => {
  await executeCleanupOldConversations();
});

exports.adminCleanupOldConversationsNow = onCall(async (request) => {
  requireRole(request, ["super_admin"]);
  return executeCleanupOldConversations();
});

// ---------------------------------------------------------------------------
// TTL Backup: Purge Expired Chats, Messages and Sessions (Every 24 hours)
// ---------------------------------------------------------------------------
async function executePurgeExpiredChats() {
  const now = Timestamp.now();
  const BATCH_LIMIT = 400;

  let deletedMessagesCount = 0;
  let deletedChatsCount = 0;
  let deletedSessionsCount = 0;

  let batch = db.batch();
  let batchOps = 0;

  async function flushBatch() {
    if (batchOps > 0) {
      await batch.commit();
      batch = db.batch();
      batchOps = 0;
    }
  }

  // 1. Expired messages across all chats (paginated)
  try {
    for (;;) {
      const expiredMessagesSnap = await db.collectionGroup("messages")
        .where("expireAt", "<=", now)
        .limit(BATCH_LIMIT)
        .get();
      if (expiredMessagesSnap.empty) break;
      for (const doc of expiredMessagesSnap.docs) {
        batch.delete(doc.ref);
        batchOps++;
        deletedMessagesCount++;
        if (batchOps >= BATCH_LIMIT) await flushBatch();
      }
      await flushBatch();
      if (expiredMessagesSnap.size < BATCH_LIMIT) break;
    }
  } catch (err) {
    console.warn("CollectionGroup messages query failed, falling back to chat subcollections:", err.message);
    let cCursor = null;
    for (;;) {
      let cq = db.collection("chats").orderBy("__name__").limit(200);
      if (cCursor) cq = cq.startAfter(cCursor);
      const chatsSnap = await cq.get();
      if (chatsSnap.empty) break;
      for (const chatDoc of chatsSnap.docs) {
        const msgs = await chatDoc.ref.collection("messages").where("expireAt", "<=", now).limit(BATCH_LIMIT).get();
        for (const m of msgs.docs) {
          batch.delete(m.ref);
          batchOps++;
          deletedMessagesCount++;
          if (batchOps >= BATCH_LIMIT) await flushBatch();
        }
      }
      cCursor = chatsSnap.docs[chatsSnap.docs.length - 1];
      if (chatsSnap.size < 200) break;
    }
    await flushBatch();
  }

  // 2. Expired chats (paginated)
  for (;;) {
    const expiredChatsSnap = await db.collection("chats")
      .where("expireAt", "<=", now)
      .limit(BATCH_LIMIT)
      .get();
    if (expiredChatsSnap.empty) break;
    for (const doc of expiredChatsSnap.docs) {
      batch.delete(doc.ref);
      batchOps++;
      deletedChatsCount++;
      if (batchOps >= BATCH_LIMIT) await flushBatch();
    }
    await flushBatch();
    if (expiredChatsSnap.size < BATCH_LIMIT) break;
  }

  // 3. Expired sessions (8-year statutory retention cutoff; paginated)
  const eightYearsAgoMs = Date.now() - 8 * 365 * 86400000;
  for (;;) {
    const expiredSessionsSnap = await db.collection("sessions")
      .where("expireAt", "<=", now)
      .limit(BATCH_LIMIT)
      .get();
    if (expiredSessionsSnap.empty) break;
    let progressed = false;
    for (const doc of expiredSessionsSnap.docs) {
      const createdMs = getRecordMillis(doc.get("createdAt")) || 0;
      if (createdMs === 0 || createdMs > eightYearsAgoMs) {
        // Retain financial record for 8 years (including legacy docs missing createdAt); scrub PII instead of deleting.
        const fallbackCreatedMs = createdMs > 0 ? createdMs : Date.now();
        batch.update(doc.ref, {
          seekerName: FieldValue.delete(),
          providerName: FieldValue.delete(),
          questionText: FieldValue.delete(),
          phone: FieldValue.delete(),
          phoneNumber: FieldValue.delete(),
          piiScrubbed: true,
          expireAt: Timestamp.fromMillis(fallbackCreatedMs + 8 * 365 * 86400000),
        });
      } else {
        batch.delete(doc.ref);
        deletedSessionsCount++;
      }
      progressed = true;
      batchOps++;
      if (batchOps >= BATCH_LIMIT) await flushBatch();
    }
    await flushBatch();
    if (!progressed || expiredSessionsSnap.size < BATCH_LIMIT) break;
  }

  // 4. Expired callableRateLimits (paginated, limit 400)
  try {
    for (;;) {
      const expiredRlSnap = await db.collection("callableRateLimits")
        .where("expireAt", "<=", now)
        .limit(400)
        .get();
      if (expiredRlSnap.empty) break;
      for (const doc of expiredRlSnap.docs) {
        batch.delete(doc.ref);
        batchOps++;
        if (batchOps >= BATCH_LIMIT) await flushBatch();
      }
      await flushBatch();
      if (expiredRlSnap.size < 400) break;
    }
  } catch (rlErr) {
    console.warn("purgeExpiredChats: callableRateLimits cleanup skipped:", rlErr?.message || rlErr);
  }

  console.log(`purgeExpiredChats complete: deleted ${deletedMessagesCount} messages, ${deletedChatsCount} chats, ${deletedSessionsCount} sessions.`);
  return {
    success: true,
    deletedMessagesCount,
    deletedChatsCount,
    deletedSessionsCount,
    executedAt: new Date().toISOString()
  };
}

exports.purgeExpiredChats = onSchedule("every 24 hours", async () => {
  await executePurgeExpiredChats();
});

exports.adminPurgeExpiredChatsNow = onCall(async (request) => {
  requireRole(request, ["super_admin"]);
  return executePurgeExpiredChats();
});

exports.postComment = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const cardId = requireId(data.cardId, "cardId");
  const userName = String(data.userName || "साधक").trim().slice(0, 50);
  const commentText = String(data.commentText || "").trim().slice(0, 1000);
  const rawRating = data.rating;
  const rating = (typeof rawRating === "number" || (typeof rawRating === "string" && rawRating.trim() !== ""))
    ? Number(rawRating)
    : NaN;

  if (!commentText) {
    throw new HttpsError("invalid-argument", "Comment text cannot be empty.");
  }
  if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
    throw new HttpsError("invalid-argument", "Rating must be an integer between 1 and 5.");
  }

  const [userSnap, cardSnap] = await Promise.all([
    db.collection("users").doc(uid).get(),
    db.collection("card_contents").doc(cardId).get(),
  ]);
  if (userSnap.exists && isUserBlocked(userSnap.data())) {
    throw new HttpsError("permission-denied", "Account is suspended or blocked.");
  }
  if (!cardSnap.exists) {
    throw new HttpsError("not-found", "Card not found.");
  }

  const commentRef = db.collection("card_comments").doc();
  const batch = db.batch();
  batch.set(commentRef, {
    cardId,
    userName,
    commentText,
    rating,
    timestamp: FieldValue.serverTimestamp(),
  });
  batch.set(commentRef.collection("private").doc("author"), {
    authorUid: uid,
    createdAt: FieldValue.serverTimestamp(),
  });

  await batch.commit();
  return { success: true, commentId: commentRef.id };
});


// ---------------------------------------------------------------------------
// Payout Slip PDF Generation & Scheduled No-Show Cancellations (A1 & A2)
// ---------------------------------------------------------------------------

async function generateAndUploadPayoutSlipPdf(providerId, requestId, reqData) {
  const [provSnap, sadhakSnap] = await Promise.all([
    db.collection("providers").doc(providerId).get(),
    db.collection("sadhaks").doc(providerId).get(),
  ]);
  const pData = provSnap.exists ? provSnap.data() : (sadhakSnap.exists ? sadhakSnap.data() : {});
  const providerName = pData.name || pData.displayName || pData.fullName || "Sadhak";

  const grossPaise = reqData.grossPaise !== undefined ? reqData.grossPaise : (reqData.amountPaise || 0);
  const tdsPaise = reqData.tdsPaise !== undefined ? reqData.tdsPaise : 0;
  const feePaise = reqData.feePaise !== undefined ? reqData.feePaise : 0;
  const netPaise = reqData.netPaise !== undefined ? reqData.netPaise : (grossPaise - tdsPaise - feePaise);

  const reqDate = reqData.createdAt?.toDate ? reqData.createdAt.toDate().toLocaleDateString("en-IN") : "N/A";
  const paidDate = reqData.paidAt?.toDate ? reqData.paidAt.toDate().toLocaleDateString("en-IN") : "N/A";
  const utr = reqData.utr || "N/A";

  // Bank account masked: "XXXX" + last 4 digits only
  let maskedAccount = "XXXX";
  if (typeof reqData.destination === "string") {
    const match = reqData.destination.match(/XXXX(\d{4})/i) || reqData.destination.match(/(\d{4})/);
    if (match) {
      maskedAccount = `XXXX${match[1]}`;
    }
  }

  const doc = new PDFDocument({ margin: 50, size: "A4" });
  const chunks = [];
  doc.on("data", (chunk) => chunks.push(chunk));

  doc.fontSize(22).font("Helvetica-Bold").text("Devbhasha - Payout Slip", { align: "center" });
  doc.moveDown(0.5);
  doc.fontSize(12).font("Helvetica").text("Official Payout Disbursement Statement", { align: "center" });
  doc.moveDown(1.5);

  doc.strokeColor("#E2E8F0").lineWidth(1).moveTo(50, doc.y).lineTo(545, doc.y).stroke();
  doc.moveDown(1);

  doc.font("Helvetica-Bold").fontSize(11).text("Slip Number (Request ID): ", { continued: true });
  doc.font("Helvetica").text(requestId);
  doc.moveDown(0.5);

  doc.font("Helvetica-Bold").text("Provider Name: ", { continued: true });
  doc.font("Helvetica").text(providerName);
  doc.moveDown(0.5);

  doc.font("Helvetica-Bold").text("Request Date: ", { continued: true });
  doc.font("Helvetica").text(reqDate);
  doc.moveDown(0.5);

  doc.font("Helvetica-Bold").text("Disbursement Date: ", { continued: true });
  doc.font("Helvetica").text(paidDate);
  doc.moveDown(0.5);

  doc.font("Helvetica-Bold").text("UTR / Reference: ", { continued: true });
  doc.font("Helvetica").text(utr);
  doc.moveDown(0.5);

  doc.font("Helvetica-Bold").text("Bank Account: ", { continued: true });
  doc.font("Helvetica").text(maskedAccount);
  doc.moveDown(1.5);

  doc.strokeColor("#E2E8F0").lineWidth(1).moveTo(50, doc.y).lineTo(545, doc.y).stroke();
  doc.moveDown(1);

  doc.fontSize(14).font("Helvetica-Bold").text("Payment Breakdown");
  doc.moveDown(0.8);

  const formatRs = (paise) => `₹ ${(paise / 100).toFixed(2)}`;

  doc.fontSize(11).font("Helvetica").text("Gross Amount:", 50);
  doc.text(formatRs(grossPaise), 400, doc.y - 14, { align: "right", width: 145 });
  doc.moveDown(0.5);

  doc.text("TDS Deducted:", 50);
  doc.text(`- ${formatRs(tdsPaise)}`, 400, doc.y - 14, { align: "right", width: 145 });
  doc.moveDown(0.5);

  doc.text("Platform Fee:", 50);
  doc.text(`- ${formatRs(feePaise)}`, 400, doc.y - 14, { align: "right", width: 145 });
  doc.moveDown(0.8);

  doc.strokeColor("#E2E8F0").lineWidth(1).moveTo(50, doc.y).lineTo(545, doc.y).stroke();
  doc.moveDown(0.8);

  doc.font("Helvetica-Bold").fontSize(13).text("Net Paid Amount:", 50);
  doc.text(formatRs(netPaise), 400, doc.y - 16, { align: "right", width: 145 });
  doc.moveDown(2);

  doc.fontSize(9).font("Helvetica").fillColor("#64748B")
    .text("This is a computer-generated payout slip and does not require a physical signature.", { align: "center" });

  doc.end();

  const buffer = await new Promise((resolve, reject) => {
    doc.on("end", () => resolve(Buffer.concat(chunks)));
    doc.on("error", reject);
  });

  const bucket = getStorage().bucket();
  const filePath = `payout_slips/${providerId}/${requestId}.pdf`;
  const file = bucket.file(filePath);

  await file.save(buffer, {
    metadata: {
      contentType: "application/pdf",
    },
  });

  const [signedUrl] = await file.getSignedUrl({
    action: "read",
    expires: Date.now() + 15 * 60 * 1000, // 15 minutes valid
  });

  return signedUrl;
}

exports.adminGeneratePayoutSlip = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);
  const data = request.data || {};
  const providerId = requireId(data.providerId, "providerId");
  const requestId = requireId(data.requestId, "requestId");

  const reqDoc = await db.collection("providers").doc(providerId).collection("payout_requests").doc(requestId).get();
  if (!reqDoc.exists) throw new HttpsError("not-found", "Payout request not found.");
  const reqData = reqDoc.data();
  if (reqData.status !== "paid") {
    throw new HttpsError("failed-precondition", "Payout slip is only available for paid requests.");
  }

  const url = await generateAndUploadPayoutSlipPdf(providerId, requestId, reqData);
  await logAdminAudit(request.auth.uid, "ADMIN_GENERATE_PAYOUT_SLIP", { providerId, requestId });
  return { url };
});

exports.getMyPayoutSlip = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const requestId = requireId(data.requestId, "requestId");

  const reqDoc = await db.collection("providers").doc(uid).collection("payout_requests").doc(requestId).get();
  if (!reqDoc.exists) throw new HttpsError("not-found", "Payout request not found.");
  const reqData = reqDoc.data();
  if (reqData.status !== "paid") {
    throw new HttpsError("failed-precondition", "Payout slip is only available for paid requests.");
  }

  const url = await generateAndUploadPayoutSlipPdf(uid, requestId, reqData);
  return { url };
});

/**
 * Scheduled function (every 5 minutes):
 * Detects sessions/questions in "accepted" or "pending" status where sadhak did not start
 * within noShowMinutes (config, default 10), marks them "cancelled_noshow", and
 * idempotently refunds the seeker wallet logging reason "NO_SHOW_REFUND".
 */
async function runWithConcurrency(items, concurrency, worker) {
  const queue = Array.from(items);
  if (queue.length === 0) return;
  const workerCount = Math.min(Math.max(1, concurrency), queue.length);
  await Promise.all(
    Array.from({ length: workerCount }, async () => {
      while (queue.length > 0) {
        const item = queue.shift();
        await worker(item);
      }
    })
  );
}

exports.cancelNoShowSessionsAndQuestions = onSchedule("every 5 minutes", async () => {
  const config = await getServerConfig();
  const noShowMinutes = Number(config.noShowMinutes) || 10;
  const cutoffTime = new Date(Date.now() - noShowMinutes * 60 * 1000);

  const cutoffTs = Timestamp.fromDate(cutoffTime);

  // 1. Sessions in pending or accepted
  const pendingSessions = await db.collection("sessions")
    .where("status", "in", ["pending", "accepted"])
    .where("createdAt", "<=", cutoffTs)
    .orderBy("createdAt", "asc")
    .limit(200)
    .get();

  await runWithConcurrency(pendingSessions.docs, 10, async (doc) => {
    const s = doc.data();
    if (Number.isSafeInteger(s.reservedPaise)) return;
    const created = s.createdAt?.toDate ? s.createdAt.toDate() : (s.acceptedAt?.toDate ? s.acceptedAt.toDate() : null);
    if (!created || created >= cutoffTime) return;

    const sessionId = doc.id;
    const seekerId = s.seekerId || s.userId;
    const providerId = s.providerId || s.sadhakId;
    const requestedRefundPaise = Number(s.amountPaise) || Number(s.initialHoldPaise) || 0;
    const refundRefId = `refund_noshow_session_${sessionId}`;
    const ledgerRef = db.collection("walletLedger").doc(refundRefId);
    const sessionRef = doc.ref;
    const seekerLockRef = seekerId ? db.collection("sessionLocks").doc(seekerId) : null;
    const providerLockRef = providerId ? db.collection("sessionLocks").doc(providerId) : null;

    try {
      await db.runTransaction(async (tx) => {
        const reads = [tx.get(sessionRef), tx.get(ledgerRef)];
        if (seekerLockRef) reads.push(tx.get(seekerLockRef));
        if (providerLockRef) reads.push(tx.get(providerLockRef));
        const debitHoldRef = seekerId ? db.collection("walletLedger").doc(`${seekerId}_session_${sessionId}_hold`) : null;
        const debitEndRef = seekerId ? db.collection("walletLedger").doc(`${seekerId}_session_${sessionId}_end`) : null;
        if (debitHoldRef) reads.push(tx.get(debitHoldRef));
        if (debitEndRef) reads.push(tx.get(debitEndRef));
        const snaps = await Promise.all(reads);

        let idx = 0;
        const snap = snaps[idx++];
        const ledgerSnap = snaps[idx++];
        const seekerLockSnap = seekerLockRef ? snaps[idx++] : null;
        const providerLockSnap = providerLockRef ? snaps[idx++] : null;
        const debitHoldSnap = debitHoldRef ? snaps[idx++] : null;
        const debitEndSnap = debitEndRef ? snaps[idx++] : null;

        if (!snap.exists) return;
        const data = snap.data();
        if (data.status !== "pending" && data.status !== "accepted") return;

        // Always release session locks owned by this session.
        if (seekerLockSnap && seekerLockSnap.exists && seekerLockSnap.get("sessionId") === sessionId) {
          tx.delete(seekerLockRef);
        }
        if (providerLockSnap && providerLockSnap.exists && providerLockSnap.get("sessionId") === sessionId) {
          tx.delete(providerLockRef);
        }

        if (ledgerSnap.exists) {
          tx.update(sessionRef, {
            status: "cancelled_noshow",
            settled: true,
            settledAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          });
          return;
        }

        // Only refund legacy sessions if a matching debit ledger entry actually exists.
        let verifiedDebitPaise = 0;
        if (debitHoldSnap && debitHoldSnap.exists && Number(debitHoldSnap.get("amountPaise")) < 0) {
          verifiedDebitPaise += Math.abs(Number(debitHoldSnap.get("amountPaise")));
        }
        if (debitEndSnap && debitEndSnap.exists && Number(debitEndSnap.get("amountPaise")) < 0) {
          verifiedDebitPaise += Math.abs(Number(debitEndSnap.get("amountPaise")));
        }
        const refundPaise = requestedRefundPaise > 0
          ? Math.min(requestedRefundPaise, verifiedDebitPaise)
          : verifiedDebitPaise;

        tx.update(sessionRef, {
          status: "cancelled_noshow",
          settled: true,
          settledAt: FieldValue.serverTimestamp(),
          refundedPaise: refundPaise,
          cancelledReason: "Sadhak did not start within allowed window",
          updatedAt: FieldValue.serverTimestamp(),
        });

        if (seekerId && refundPaise > 0) {
          const userRef = db.collection("users").doc(seekerId);
          tx.set(userRef, { walletBalance: FieldValue.increment(refundPaise) }, { merge: true });
          tx.set(ledgerRef, {
            uid: seekerId,
            userId: seekerId,
            amountPaise: refundPaise,
            type: "refund",
            purpose: "refund",
            ref: refundRefId,
            reason: "NO_SHOW_REFUND",
            sessionId,
            referenceId: sessionId,
            referenceType: "session",
            createdAt: FieldValue.serverTimestamp(),
          });
        }
      });
    } catch (err) {
      console.error(`Failed to cancel no-show session ${sessionId}:`, err);
    }
  });

  // 2. Questions in pending or accepted
  const pendingQuestions = await db.collection("questions")
    .where("status", "in", ["pending", "accepted"])
    .where("createdAt", "<=", cutoffTs)
    .orderBy("createdAt", "asc")
    .limit(200)
    .get();

  await runWithConcurrency(pendingQuestions.docs, 10, async (qDoc) => {
    const q = qDoc.data();
    if (q.sessionId) return;
    const created = q.createdAt?.toDate ? q.createdAt.toDate() : null;
    if (!created || created >= cutoffTime) return;

    const questionId = qDoc.id;
    const seekerId = q.seekerId || q.userId;
    const requestedRefundPaise = Number(q.chargedPaise) || Number(q.amountPaise) || 0;
    const refundRefId = `refund_noshow_question_${questionId}`;
    const ledgerRef = db.collection("walletLedger").doc(refundRefId);
    const debitRef = seekerId ? db.collection("walletLedger").doc(`${seekerId}_question_${questionId}`) : null;
    const questionRef = qDoc.ref;

    try {
      await db.runTransaction(async (tx) => {
        const reads = [tx.get(questionRef), tx.get(ledgerRef)];
        if (debitRef) reads.push(tx.get(debitRef));
        const [snap, ledgerSnap, debitSnap] = await Promise.all(reads);
        if (!snap.exists) return;
        const data = snap.data();
        if (data.status !== "pending" && data.status !== "accepted") return;

        if (ledgerSnap.exists) {
          tx.update(questionRef, {
            status: "cancelled_noshow",
            settled: true,
            settlementStatus: "refunded_noshow",
            updatedAt: FieldValue.serverTimestamp(),
          });
          return;
        }

        const verifiedDebitPaise = debitSnap && debitSnap.exists && Number(debitSnap.get("amountPaise")) < 0
          ? Math.abs(Number(debitSnap.get("amountPaise")))
          : 0;
        const refundPaise = requestedRefundPaise > 0
          ? Math.min(requestedRefundPaise, verifiedDebitPaise)
          : verifiedDebitPaise;

        tx.update(questionRef, {
          status: "cancelled_noshow",
          settled: true,
          settlementStatus: refundPaise > 0 ? "refunded_noshow" : "cancelled_no_charge",
          cancelledReason: "No response within allowed time",
          updatedAt: FieldValue.serverTimestamp(),
        });

        if (seekerId && refundPaise > 0) {
          const userRef = db.collection("users").doc(seekerId);
          tx.set(userRef, { walletBalance: FieldValue.increment(refundPaise) }, { merge: true });
          tx.set(ledgerRef, {
            uid: seekerId,
            userId: seekerId,
            amountPaise: refundPaise,
            type: "refund",
            purpose: "refund",
            ref: refundRefId,
            reason: "NO_SHOW_REFUND",
            questionId,
            referenceId: questionId,
            referenceType: "question",
            createdAt: FieldValue.serverTimestamp(),
          });
        }
      });
    } catch (err) {
      console.error(`Failed to cancel no-show question ${questionId}:`, err);
    }
  });
});

exports.adminUpdateAppContent=onCall(async request=>{
  requireRole(request, ["super_admin", "admin"]);
  const pageId=requireId(request.data?.pageId,'pageId'), content=request.data?.content;
  if(!content || typeof content!=='object' || Array.isArray(content) || Buffer.byteLength(JSON.stringify(content))>200000) throw new HttpsError('invalid-argument','Invalid content.');
  const ref=db.doc(`app_content/${pageId}`), version=ref.collection('versions').doc();
  await db.runTransaction(async tx=>{
    const before=await tx.get(ref);
    tx.create(version,{previous:before.data()||null,content,createdAt:FieldValue.serverTimestamp(),adminUid:request.auth.uid});
    tx.set(ref,{...content,updatedAt:FieldValue.serverTimestamp(),updatedBy:request.auth.uid},{merge:true});
    tx.create(db.collection('adminAuditLogs').doc(),{adminUid:request.auth.uid,action:'UPDATE_CONTENT_PAGE',pageId,versionId:version.id,createdAt:FieldValue.serverTimestamp()});
  });
  return {success:true,versionId:version.id};
});
const DEVANAGARI_DIGITS = { "०": "0", "१": "1", "२": "2", "३": "3", "४": "4", "५": "5", "६": "6", "७": "7", "८": "8", "९": "9" };
const UPI_REGEX = /\b[a-zA-Z0-9._-]{2,64}@(?:upi|ybl|ibl|axl|okaxis|okhdfcbank|okicici|oksbi|paytm|apl|fbl|icici|sbi|hdfcbank|airtel|jio|kotak|indus|barodampay|cnrb|pnb|unionbank|boi|federal|rbl|yesbank|hsbc|citi|sc|dbs|idfcfirst|equitas|aubank|freecharge|mobikwik|phonepe|gpay|bharatpe|slice|jupiteraxis|fam|naviaxis|postbank|ptsbi|pthdfc|ptaxis|ptyes)\b/gi;
const PHONE_CANDIDATE_REGEX = /(?:\+?\s*(?:91|0)?[\s.-]*)?(?:[6-9०-९][\s.-]*)(?:[0-9०-९][\s.-]*){9}/g;

function normalizeDevanagariDigits(str) {
  return String(str || "").replace(/[०-९]/g, (ch) => DEVANAGARI_DIGITS[ch] || ch);
}

function maskContactLeakage(rawText) {
  if (typeof rawText !== "string" || !rawText) {
    return { maskedText: rawText, violations: [] };
  }
  const violations = new Set();
  let maskedText = rawText;

  maskedText = maskedText.replace(UPI_REGEX, () => {
    violations.add("upi");
    return "[UPI Hidden]";
  });

  maskedText = maskedText.replace(PHONE_CANDIDATE_REGEX, (match) => {
    const digitsOnly = normalizeDevanagariDigits(match).replace(/\D/g, "");
    if (digitsOnly.length >= 10 && digitsOnly.length <= 13) {
      violations.add("phone");
      return "[Phone Hidden]";
    }
    return match;
  });

  return { maskedText, violations: Array.from(violations) };
}

exports.sendChatMessage = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const chatId = requireId(data.chatId || data.sessionId, "chatId");
  const rawText = typeof data.text === "string" ? data.text.trim() : "";
  if (!rawText || rawText.length > 4000) {
    throw new HttpsError("invalid-argument", "Message text must be 1 to 4000 characters.");
  }
  const { maskedText, violations } = maskContactLeakage(rawText);
  const chatRef = db.doc(`chats/${chatId}`);
  const msgRef = chatRef.collection("messages").doc();
  const nowMs = Date.now();
  await db.runTransaction(async (tx) => {
    const [chatSnap, userSnap, provSnap] = await Promise.all([
      tx.get(chatRef),
      tx.get(db.doc(`users/${uid}`)),
      tx.get(db.doc(`providers/${uid}`)),
    ]);
    if (!chatSnap.exists) throw new HttpsError("not-found", "Chat not found.");
    if (isUserBlocked(userSnap.data()) || (provSnap.exists && isProviderBlocked(provSnap.data()))) {
      throw new HttpsError("permission-denied", "Account is suspended.");
    }
    const chat = chatSnap.data() || {};
    if (chat.seekerId !== uid && chat.providerId !== uid && chat.sadhakId !== uid) {
      throw new HttpsError("permission-denied", "Not a chat participant.");
    }
    const fromUser = uid === chat.seekerId;
    tx.create(msgRef, {
      id: msgRef.id,
      senderId: uid,
      senderName: String(data.senderName || (fromUser ? chat.seekerName : chat.providerName) || "").slice(0, 50),
      text: maskedText,
      fromUser,
      isFromUser: fromUser,
      redacted: violations.length > 0,
      ...(violations.length > 0 ? { redactionReason: violations.join(",") } : {}),
      timestamp: FieldValue.serverTimestamp(),
      createdAt: FieldValue.serverTimestamp(),
      expireAt: Timestamp.fromMillis(nowMs + 365 * 86400000),
    });
    tx.set(chatRef, {
      lastMessage: maskedText.slice(0, 500),
      lastSenderId: uid,
      lastMessageAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
      expireAt: Timestamp.fromMillis(nowMs + 365 * 86400000),
    }, { merge: true });
  });
  return { success: true, messageId: msgRef.id, text: maskedText, redacted: violations.length > 0 };
});

exports.onSessionMessage = onDocumentCreated(
  { document: "chats/{sessionId}/messages/{messageId}", database: FIRESTORE_DB_ID },
  async (event) => {
    const sessionId = event.params.sessionId;
    const messageId = event.params.messageId;
    const sender = event.data?.get("senderId");
    const rawText = event.data?.get("text");
    const ref = db.doc(`sessions/${sessionId}`);
    const chatRef = db.doc(`chats/${sessionId}`);

    const { maskedText, violations } = maskContactLeakage(rawText);
    const hasLeakage = violations.length > 0 && typeof maskedText === "string" && maskedText !== rawText;
    const safeText = hasLeakage ? maskedText : rawText;

    // Redact contact-leak messages immediately, in parallel with session/chat bookkeeping.
    const redactionPromise = hasLeakage && event.data?.ref
      ? event.data.ref.update({
          text: maskedText,
          redacted: true,
          redactionReason: violations.join(","),
          moderatedAt: FieldValue.serverTimestamp(),
        }).catch((err) => console.error(`[onSessionMessage] mask update failed ${sessionId}/${messageId}`, err))
      : Promise.resolve();

    let sessionMeta = null;

    const sessionTxPromise = db.runTransaction(async (tx) => {
      const [snap, chatSnap] = await Promise.all([tx.get(ref), tx.get(chatRef)]);
      if (!snap.exists) return;
      const s = snap.data() || {};
      sessionMeta = {
        seekerId: s.seekerId || null,
        providerId: s.providerId || null,
        isSeeker: sender === s.seekerId,
        isProvider: sender === s.providerId,
      };
      if (snap.get("settled")) return;

      const isSeeker = sender === s.seekerId;
      const field = isSeeker ? "seekerParticipated" : sender === s.providerId ? "providerParticipated" : null;
      if (field) {
        tx.update(ref, { [field]: true, ...(isSeeker ? { initialMessageSent: true } : {}) });
      }
      if (chatSnap.exists) {
        const chatUpdates = {};
        if (isSeeker && !chatSnap.get("initialMessageSent")) {
          chatUpdates.initialMessageSent = true;
          if (!chatSnap.get("lastMessage") && typeof safeText === "string") {
            chatUpdates.lastMessage = safeText.slice(0, 4000);
            chatUpdates.lastSenderId = sender;
            chatUpdates.lastMessageAt = FieldValue.serverTimestamp();
            chatUpdates.updatedAt = FieldValue.serverTimestamp();
          }
        }
        if (hasLeakage && typeof safeText === "string") {
          chatUpdates.lastMessage = safeText.slice(0, 4000);
          chatUpdates.updatedAt = FieldValue.serverTimestamp();
        }
        if (Object.keys(chatUpdates).length > 0) {
          tx.set(chatRef, chatUpdates, { merge: true });
        }
      }
    });

    await Promise.all([redactionPromise, sessionTxPromise]);

    if (hasLeakage && typeof sender === "string" && sender.trim()) {
      const eventKey = `${sessionId}_${messageId}`;
      const strikeRef = db.collection("moderation_strikes").doc(sender);
      const processedEventRef = strikeRef.collection("processed_events").doc(eventKey);
      const alertRef = db.collection("admin_alerts").doc(`contact_leak_${eventKey}`);

      await db.runTransaction(async (tx) => {
        const [strikeSnap, processedSnap] = await Promise.all([
          tx.get(strikeRef),
          tx.get(processedEventRef),
        ]);
        // Idempotent guard: retries for the same sessionId/messageId must never double-strike or duplicate alerts.
        if (processedSnap.exists) {
          return;
        }
        const prevCount = strikeSnap.exists ? (Number(strikeSnap.get("contactLeakStrikes")) || 0) : 0;
        const strikeCount = prevCount + 1;
        const senderRole = sessionMeta?.isProvider ? "provider" : "seeker";

        tx.set(processedEventRef, {
          sessionId,
          messageId,
          eventKey,
          violations,
          strikeCount,
          createdAt: FieldValue.serverTimestamp(),
        });
        tx.set(strikeRef, {
          uid: sender,
          role: senderRole,
          contactLeakStrikes: strikeCount,
          lastViolationTypes: violations,
          lastSessionId: sessionId,
          lastMessageId: messageId,
          lastEventKey: eventKey,
          updatedAt: FieldValue.serverTimestamp(),
        }, { merge: true });
        tx.set(alertRef, {
          type: "CONTACT_LEAKAGE",
          eventKey,
          severity: strikeCount >= 3 ? "HIGH" : "MEDIUM",
          sessionId,
          messageId,
          senderId: sender,
          senderRole,
          providerId: sessionMeta?.providerId || null,
          seekerId: sessionMeta?.seekerId || null,
          violations,
          strikeCount,
          maskedSnippet: maskedText.slice(0, 200),
          read: false,
          status: "open",
          createdAt: FieldValue.serverTimestamp(),
        });
      });
    }
  }
);

exports.acceptSadhakAgreement = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  if (data.accepted !== true) {
    throw new HttpsError("failed-precondition", "Agreement acceptance must be explicitly confirmed.");
  }
  const config = await getServerConfig();
  const requiredVersion = config.agreementVersion || "2.0";
  const suppliedVersion = (typeof data.version === "string" && data.version.trim())
    ? data.version.trim()
    : ((typeof data.agreementVersion === "string" && data.agreementVersion.trim()) ? data.agreementVersion.trim() : "");
  if (!suppliedVersion) {
    throw new HttpsError("invalid-argument", "Agreement version is required.");
  }
  if (suppliedVersion !== requiredVersion) {
    throw new HttpsError("failed-precondition", "Agreement version is no longer current.");
  }
  const version = suppliedVersion;
  const deviceId = typeof data.deviceId === "string" ? data.deviceId.trim().slice(0, 128) : "";
  const appVersion = typeof data.appVersion === "string" ? data.appVersion.trim().slice(0, 64) : "";

  const sadhakRef = db.collection("sadhaks").doc(uid);
  const provRef = db.collection("providers").doc(uid);
  const acceptanceRef = db.collection("sadhakAgreementAcceptances").doc();

  await db.runTransaction(async (tx) => {
    const [sadhakSnap, provSnap] = await Promise.all([tx.get(sadhakRef), tx.get(provRef)]);
    if (!provSnap.exists) {
      throw new HttpsError("not-found", "Provider profile not found.");
    }
    const provData = provSnap.data() || {};
    if (isProviderBlocked(provData)) {
      throw new HttpsError("permission-denied", "Provider account is suspended or pending deletion.");
    }
    const profile = sadhakSnap.exists ? sadhakSnap.data() : provData;
    const sadhakName = profile.name || profile.displayName || profile.nameHi || profile.nameEn || "";
    const rawPhone = String(profile.phone || profile.phoneNumber || "").replace(/\s+/g, "").trim();
    const sadhakPhoneHash = rawPhone ? crypto.createHash("sha256").update(rawPhone).digest("hex") : "";
    const now = FieldValue.serverTimestamp();
    const updateData = {
      acceptedAgreementVersion: version,
      agreementAccepted: true,
      agreementPending: false,
      agreementAcceptedAt: now,
      hasAcceptedAgreement: true,
      deviceId,
      appVersion,
      updatedAt: now,
    };

    tx.create(acceptanceRef, {
      uid,
      sadhakId: uid,
      version,
      deviceId,
      appVersion,
      sadhakName,
      sadhakPhoneHash,
      acceptedAt: now,
      createdAt: now,
    });
    tx.update(provRef, updateData);
    if (sadhakSnap.exists) {
      tx.update(sadhakRef, updateData);
    }
  });

  return {
    success: true,
    accepted: true,
    acceptanceId: acceptanceRef.id,
    uid,
    version,
    acceptedAgreementVersion: version,
    acceptedAt: Date.now(),
  };
});

function requireVerificationPath(uid, rawPath, fieldName, required = false) {
  if (rawPath == null || rawPath === '') {
    if (required) {
      throw new HttpsError('invalid-argument', `${fieldName} is required and must start with verification/${uid}/`);
    }
    return '';
  }
  if (typeof rawPath !== 'string') {
    throw new HttpsError('invalid-argument', `${fieldName} must be a storage path string.`);
  }
  const trimmed = rawPath.trim();
  if (!trimmed) {
    if (required) {
      throw new HttpsError('invalid-argument', `${fieldName} is required and must start with verification/${uid}/`);
    }
    return '';
  }
  if (/^https?:\/\//i.test(trimmed) || /^gs:\/\//i.test(trimmed)) {
    throw new HttpsError('invalid-argument', `${fieldName} must be a storage path starting with verification/${uid}/, not a download URL.`);
  }
  const clean = trimmed.replace(/^\/+/, '');
  const prefix = `verification/${uid}/`;
  if (clean.length > 512 || clean.includes('..') || !clean.startsWith(prefix) || clean.length <= prefix.length) {
    throw new HttpsError('invalid-argument', `${fieldName} must start with verification/${uid}/`);
  }
  return clean;
}

exports.submitSadhakKyc = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const now = FieldValue.serverTimestamp();

  const rawIdProof = data.idProofPath != null && data.idProofPath !== '' ? data.idProofPath : data.idProofUrl;
  const rawSelfie = data.selfiePath != null && data.selfiePath !== '' ? data.selfiePath : data.selfieUrl;
  const idProofPath = requireVerificationPath(uid, rawIdProof, 'idProofPath', true);
  const selfiePath = requireVerificationPath(uid, rawSelfie, 'selfiePath', true);
  const addressProofPath = requireVerificationPath(uid, data.addressProofPath, 'addressProofPath', false);
  const cancelledChequePath = requireVerificationPath(uid, data.cancelledChequePath, 'cancelledChequePath', false);

  const rawIfsc = typeof data.ifscCode === 'string' ? data.ifscCode.trim().toUpperCase() : '';
  if (rawIfsc && !/^[A-Z]{4}0[A-Z0-9]{6}$/.test(rawIfsc)) {
    throw new HttpsError('invalid-argument', 'Invalid IFSC code format.');
  }

  const rawGovtIdLast4 = typeof data.govtIdNumberLast4 === 'string' && data.govtIdNumberLast4.trim()
    ? data.govtIdNumberLast4.trim()
    : (typeof data.govtIdNumber === 'string' ? data.govtIdNumber.replace(/\s+/g, '') : '');
  const govtIdNumberLast4 = rawGovtIdLast4 ? rawGovtIdLast4.slice(-4) : '';

  const rawAcctLast4 = typeof data.accountNumberLast4 === 'string' && data.accountNumberLast4.trim()
    ? data.accountNumberLast4.trim()
    : (typeof data.accountNumber === 'string' ? data.accountNumber.replace(/\s+/g, '') : '');
  const accountNumberLast4 = rawAcctLast4 ? rawAcctLast4.slice(-4) : '';

  const provRef = db.doc(`providers/${uid}`);
  const sadhakRef = db.doc(`sadhaks/${uid}`);
  const kycRef = db.doc(`providers/${uid}/private/kyc`);
  const verificationReqRef = db.collection('verification_requests').doc();
  const confirmationId = verificationReqRef.id;

  await db.runTransaction(async tx => {
    const [provSnap, kycSnap] = await Promise.all([tx.get(provRef), tx.get(kycRef)]);
    if (provSnap.exists && provSnap.get('status') === 'APPROVED') {
      throw new HttpsError('failed-precondition', 'Approved KYC cannot be resubmitted without admin review.');
    }
    const existingKyc = kycSnap.exists ? (kycSnap.data() || {}) : {};
    const suppliedPan = typeof data.panNumber === 'string' ? data.panNumber.trim().toUpperCase() : '';
    const existingPan = typeof existingKyc.panNumber === 'string' ? existingKyc.panNumber.trim().toUpperCase() : '';
    const panNumber = suppliedPan || existingPan;
    if (panNumber && !/^[A-Z]{5}[0-9]{4}[A-Z]{1}$/.test(panNumber)) {
      throw new HttpsError('invalid-argument', 'Invalid PAN format. Must be 5 letters, 4 digits, 1 letter.');
    }

    const provData = provSnap.exists ? (provSnap.data() || {}) : {};
    const providerName = (typeof provData.name === 'string' && provData.name.trim())
      ? provData.name.trim()
      : ((typeof provData.displayName === 'string' && provData.displayName.trim()) ? provData.displayName.trim() : '');
    const govtIdType = typeof data.govtIdType === 'string' ? data.govtIdType.trim() : (existingKyc.govtIdType || '');
    const idLast4 = govtIdNumberLast4 || existingKyc.govtIdNumberLast4 || '';

    const kycData = {
      panNumber,
      idProofPath,
      selfiePath,
      govtIdType,
      govtIdNumberLast4: idLast4,
      addressProofType: typeof data.addressProofType === 'string' ? data.addressProofType.trim() : (existingKyc.addressProofType || ''),
      addressProofPath: addressProofPath || existingKyc.addressProofPath || '',
      cancelledChequePath: cancelledChequePath || existingKyc.cancelledChequePath || '',
      accountHolderName: typeof data.accountHolderName === 'string' ? data.accountHolderName.trim() : (existingKyc.accountHolderName || ''),
      accountNumberLast4: accountNumberLast4 || existingKyc.accountNumberLast4 || '',
      ifscCode: rawIfsc || existingKyc.ifscCode || '',
      dpdpConsentLogged: typeof data.dpdpConsentLogged === 'boolean' ? data.dpdpConsentLogged : Boolean(existingKyc.dpdpConsentLogged),
      dpdpConsentVersion: typeof data.dpdpConsentVersion === 'string' ? data.dpdpConsentVersion.trim() : (existingKyc.dpdpConsentVersion || ''),
      status: 'PENDING',
      confirmationId,
      submittedAt: now,
      updatedAt: now,
      idProofUrl: FieldValue.delete(),
      selfieUrl: FieldValue.delete(),
      govtIdNumber: FieldValue.delete(),
      accountNumber: FieldValue.delete(),
    };

    tx.set(provRef, { status: 'PENDING', isVerified: false, updatedAt: now }, { merge: true });
    tx.set(sadhakRef, { status: 'PENDING', isVerified: false, updatedAt: now }, { merge: true });
    tx.set(kycRef, kycData, { merge: true });
    tx.set(verificationReqRef, {
      providerId: uid,
      providerName,
      docType: govtIdType,
      idProofPath,
      selfiePath,
      idLast4,
      status: 'PENDING',
      confirmationId,
      submittedAt: now,
    });
  });

  return { success: true, accepted: true, status: 'PENDING', confirmationId };
});

exports.getKycSignedUrl = onCall(async (request) => {
  const callerUid = requireUid(request);
  const isAdminCaller = isPrivilegedAdmin(request);
  const rawPath = typeof request.data?.filePath === 'string' ? request.data.filePath.trim().replace(/^\/+/, '') : '';
  const match = rawPath.match(/^(?:verification\/([A-Za-z0-9_-]{1,128})\/|sadhaks\/([A-Za-z0-9_-]{1,128})\/verification\/|providers\/([A-Za-z0-9_-]{1,128})\/private\/)[A-Za-z0-9_./-]+$/);
  if (!match || rawPath.includes('..') || rawPath.length > 512) {
    throw new HttpsError('invalid-argument', 'Invalid KYC filePath.');
  }
  const ownerUid = match[1] || match[2] || match[3];
  if (!isAdminCaller && callerUid !== ownerUid) {
    throw new HttpsError('permission-denied', 'Not authorized to access this KYC document.');
  }
  const [url] = await getStorage().bucket().file(rawPath).getSignedUrl({
    action: 'read',
    expires: Date.now() + 15 * 60 * 1000,
  });
  return { url };
});

exports.cleanupStaleOnlineSadhaks = onSchedule("every 3 minutes", async () => {
  const threeMinutesAgo = Timestamp.fromMillis(Date.now() - 3 * 60 * 1000);
  const [staleProvidersSnap, staleSadhaksSnap] = await Promise.all([
    db.collection("providers")
      .where("isOnline", "==", true)
      .where("lastActiveAt", "<=", threeMinutesAgo)
      .limit(200)
      .get(),
    db.collection("sadhaks")
      .where("isOnline", "==", true)
      .where("lastActiveAt", "<=", threeMinutesAgo)
      .limit(200)
      .get(),
  ]);

  const candidateIds = new Set();
  staleProvidersSnap.docs.forEach((doc) => candidateIds.add(doc.id));
  staleSadhaksSnap.docs.forEach((doc) => candidateIds.add(doc.id));
  if (candidateIds.size === 0) return;

  const batch = db.batch();
  let updateCount = 0;

  for (const providerId of candidateIds) {
    try {
      const [lockSnap, activeSessionsSnap, activeCallsSnap] = await Promise.all([
        db.collection("sessionLocks").doc(providerId).get(),
        db.collection("sessions")
          .where("providerId", "==", providerId)
          .where("status", "in", ["pending", "accepted", "active"])
          .limit(1)
          .get(),
        db.collection("active_calls")
          .where("providerId", "==", providerId)
          .where("status", "in", ["ringing", "RINGING", "connected", "CONNECTED", "accepted", "ACCEPTED"])
          .limit(1)
          .get(),
      ]);

      const hasLock = lockSnap.exists && Boolean(lockSnap.get("sessionId"));
      const hasActiveSession = !activeSessionsSnap.empty;
      const hasActiveCall = !activeCallsSnap.empty;
      if (hasLock || hasActiveSession || hasActiveCall) {
        continue;
      }

      const offlinePatch = {
        isOnline: false,
        isAvailable: false,
        availability: "offline",
        updatedAt: FieldValue.serverTimestamp(),
      };
      batch.set(db.collection("providers").doc(providerId), offlinePatch, { merge: true });
      batch.set(db.collection("sadhaks").doc(providerId), offlinePatch, { merge: true });
      updateCount++;
    } catch (e) {
      console.error(`[cleanupStaleOnlineSadhaks] ${providerId}`, e);
    }
  }

  if (updateCount > 0) {
    await batch.commit();
  }
});

exports.fileComplaint = onCall(async (request) => {
  const seekerId = requireUid(request);
  const data = request.data || {};
  const sessionId = requireId(data.sessionId, 'sessionId');
  const rawReason = typeof data.reason === 'string' ? data.reason.trim() : '';
  if (rawReason.length > 1000) {
    throw new HttpsError('invalid-argument', 'Complaint reason must be 1000 characters or fewer.');
  }
  const reason = rawReason || 'Unsatisfactory session';

  const sessionRef = db.doc(`sessions/${sessionId}`);
  const now = Date.now();

  return db.runTransaction(async tx => {
    const sessionSnap = await tx.get(sessionRef);
    if (!sessionSnap.exists) throw new HttpsError('not-found', 'Session not found.');
    const s = sessionSnap.data();
    if (s.seekerId !== seekerId) throw new HttpsError('permission-denied', 'Not your session.');
    if (!s.settled) throw new HttpsError('failed-precondition', 'Session is not settled yet.');
    const settledAt = s.settledAt?.toMillis?.() || s.endedAt?.toMillis?.() || 0;
    if (now - settledAt > 30 * 86400000) throw new HttpsError('failed-precondition', 'Complaint window (30 days) has expired.');
    if (s.complaintHeld) return { success: true, alreadyHeld: true };

    const providerId = s.providerId;
    const sadhakShare = s.sadhakShare || s.sadhakPayoutPaise || 0;
    if (sadhakShare <= 0) {
      tx.update(sessionRef, { complaintFiled: true, complaintReason: reason, complaintAt: FieldValue.serverTimestamp(), complaintProcessed: false });
      return { success: true };
    }

    const walletRef = db.doc(`providers/${providerId}/wallet/summary`);
    const holdUntil = Timestamp.fromMillis(now + 30 * 86400000);
    tx.update(sessionRef, {
      complaintFiled: true,
      complaintHeld: true,
      complaintReason: reason,
      complaintAt: FieldValue.serverTimestamp(),
      holdUntil,
      complaintStatus: 'pending',
      complaintProcessed: false
    });

    tx.set(walletRef, {
      heldBalancePaise: FieldValue.increment(sadhakShare),
      updatedAt: FieldValue.serverTimestamp()
    }, { merge: true });

    const ledgerRef = db.collection('walletLedger').doc(`complaint_hold_${sessionId}`);
    tx.set(ledgerRef, {
      uid: providerId,
      providerId,
      seekerId,
      sessionId,
      amountPaise: sadhakShare,
      type: 'complaint_hold',
      purpose: 'complaint_hold',
      ref: `complaint_hold_${sessionId}`,
      createdAt: FieldValue.serverTimestamp()
    });

    return { success: true, heldAmountPaise: sadhakShare };
  });
});

exports.processComplaintHolds = onSchedule("every 24 hours", async () => {
  const now = Timestamp.now();
  const snapshot = await db.collection("sessions")
    .where("complaintHeld", "==", true)
    .where("complaintProcessed", "==", false)
    .where("holdUntil", "<=", now)
    .limit(200)
    .get();

  if (snapshot.empty) return;

  await runWithConcurrency(snapshot.docs, 10, async (doc) => {
    const sessionId = doc.id;

    try {
      await db.runTransaction(async tx => {
        const freshSnap = await tx.get(doc.ref);
        if (!freshSnap.exists) return;
        const fresh = freshSnap.data() || {};
        if (!fresh.complaintHeld || fresh.complaintProcessed) return;
        const holdUntilMs = millisOf(fresh.holdUntil);
        if (holdUntilMs > now.toMillis()) return;

        const providerId = fresh.providerId;
        const seekerId = fresh.seekerId;
        const sadhakShare = Math.max(0, Number(fresh.sadhakShare || fresh.sadhakPayoutPaise || 0));
        const refundAmountPaise = Math.max(0, Number(fresh.amountPaise || fresh.charged || 0));
        const isUpheld = fresh.complaintUpheld === true;

        const walletRef = db.doc(`providers/${providerId}/wallet/summary`);
        const priorAdminRefundRef = db.collection('walletLedger').doc(`refund_${sessionId}`);
        const complaintRefundRef = db.collection('walletLedger').doc(`complaint_upheld_${sessionId}`);
        const [walletSnap, priorAdminRefundSnap, complaintRefundSnap] = await Promise.all([
          tx.get(walletRef),
          tx.get(priorAdminRefundRef),
          tx.get(complaintRefundRef),
        ]);
        const currentBalance = walletSnap.exists ? Math.max(0, Number(walletSnap.get('balance') || 0)) : 0;
        const currentHeld = walletSnap.exists ? Math.max(0, Number(walletSnap.get('heldBalancePaise') || 0)) : 0;
        const currentTotalEarnings = walletSnap.exists ? Math.max(0, Number(walletSnap.get('totalEarnings') || 0)) : 0;
        const newHeld = Math.max(0, currentHeld - sadhakShare);

        if (isUpheld) {
          const alreadyRefunded = priorAdminRefundSnap.exists || complaintRefundSnap.exists;
          const actualDebit = Math.min(sadhakShare, currentBalance);
          const arrearsAdded = Math.max(0, sadhakShare - actualDebit);
          const walletPatch = {
            balance: currentBalance - actualDebit,
            totalEarnings: Math.max(0, currentTotalEarnings - actualDebit),
            heldBalancePaise: newHeld,
            updatedAt: FieldValue.serverTimestamp(),
          };
          if (arrearsAdded > 0) {
            walletPatch.arrearsPaise = FieldValue.increment(arrearsAdded);
          }

          const bonusUsedPaise = Math.min(refundAmountPaise, Math.max(0, Number(fresh.bonusUsedPaise || fresh.bonusHoldPaise || 0)));
          const paidRefundPaise = Math.max(0, refundAmountPaise - bonusUsedPaise);

          if (seekerId && refundAmountPaise > 0 && !alreadyRefunded) {
            const seekerPatch = { updatedAt: FieldValue.serverTimestamp() };
            if (paidRefundPaise > 0) seekerPatch.walletBalance = FieldValue.increment(paidRefundPaise);
            if (bonusUsedPaise > 0) seekerPatch.bonusBalance = FieldValue.increment(bonusUsedPaise);
            tx.set(db.doc(`users/${seekerId}`), seekerPatch, { merge: true });
          }

          tx.set(walletRef, walletPatch, { merge: true });

          if (!complaintRefundSnap.exists) {
            tx.set(complaintRefundRef, {
              uid: seekerId,
              userId: seekerId,
              providerId,
              seekerId,
              sessionId,
              amountPaise: alreadyRefunded ? 0 : refundAmountPaise,
              paidRefundPaise: alreadyRefunded ? 0 : paidRefundPaise,
              bonusRefundPaise: alreadyRefunded ? 0 : bonusUsedPaise,
              alreadyRefundedViaAdmin: priorAdminRefundSnap.exists,
              providerDebitPaise: actualDebit,
              arrearsPaise: arrearsAdded,
              type: 'complaint_upheld_refund',
              purpose: 'refund',
              ref: `complaint_upheld_${sessionId}`,
              createdAt: FieldValue.serverTimestamp()
            });
          }
        } else {
          tx.set(walletRef, {
            heldBalancePaise: newHeld,
            updatedAt: FieldValue.serverTimestamp()
          }, { merge: true });

          tx.set(db.collection('walletLedger').doc(`complaint_released_${sessionId}`), {
            uid: providerId,
            providerId,
            sessionId,
            amountPaise: sadhakShare,
            type: 'complaint_hold_released',
            purpose: 'complaint_hold_released',
            ref: `complaint_released_${sessionId}`,
            createdAt: FieldValue.serverTimestamp()
          });
        }

        tx.update(doc.ref, {
          complaintProcessed: true,
          complaintProcessedAt: FieldValue.serverTimestamp(),
          complaintStatus: isUpheld ? 'upheld_refunded' : 'released'
        });
      });
    } catch (e) {
      console.error(`Failed to process complaint hold for session ${sessionId}:`, e);
    }
  });
});

// Raw-body HMAC authentication; independent of the mobile callback and App Check.
// Keep warm instance for Razorpay webhook only to avoid missed/timed-out payment retries.
exports.razorpayWebhook=onRequest({minInstances:1,secrets:[...RAZORPAY_SECRETS,RAZORPAY_WEBHOOK_SECRET]},async(req,res)=>{
  if(req.method!=='POST'){res.status(405).send('Method not allowed');return;}
  if(!Buffer.isBuffer(req.rawBody) || req.rawBody.length===0){res.status(400).send('Missing raw body');return;}
  const supplied=String(req.get('x-razorpay-signature')||'');
  const expected=crypto.createHmac('sha256',RAZORPAY_WEBHOOK_SECRET.value()).update(req.rawBody).digest('hex');
  if(!/^[a-f0-9]{64}$/i.test(supplied) || !crypto.timingSafeEqual(Buffer.from(expected,'hex'),Buffer.from(supplied,'hex'))){res.status(401).send('Invalid signature');return;}
  if(!['payment.captured','order.paid'].includes(req.body?.event)){res.status(200).send('Ignored');return;}
  const payment=req.body?.payload?.payment?.entity;
  if(!payment?.id || !payment?.order_id){res.status(400).send('Missing payment');return;}
  let safeOrderId, safePaymentId;
  try {
    safeOrderId = requireId(payment.order_id, 'orderId');
    safePaymentId = requireId(payment.id, 'paymentId');
  } catch (err) {
    res.status(400).send('Invalid payment identifiers');
    return;
  }
  try {
    const eventName = String(req.body?.event || '').trim();
    const rawEventId = typeof req.get('x-razorpay-event-id') === 'string' ? req.get('x-razorpay-event-id').trim() : '';
    const validEventId = rawEventId && /^[A-Za-z0-9_-]{1,128}$/.test(rawEventId)
      ? rawEventId
      : `hash_${crypto.createHash('sha256').update(`${eventName}:${safeOrderId}:${safePaymentId}`).digest('hex')}`;
    const eventRef = db.collection('razorpayWebhookEvents').doc(validEventId);
    if (eventRef) {
      const claimStatus = await db.runTransaction(async (tx) => {
        const eventSnap = await tx.get(eventRef);
        if (eventSnap.exists) {
          const existingStatus = eventSnap.get('status');
          if (existingStatus === 'processed') {
            return 'processed';
          }
          if (existingStatus === 'conflict') {
            return 'conflict';
          }
          if (existingStatus === 'processing') {
            const updatedAtMs = eventSnap.get('updatedAt')?.toMillis?.() || eventSnap.get('receivedAt')?.toMillis?.() || 0;
            if (updatedAtMs > 0 && Date.now() - updatedAtMs < 60000) {
              return 'processing';
            }
          }
        }
        tx.set(eventRef, {
          eventId: validEventId,
          event: req.body?.event || '',
          orderId: safeOrderId,
          paymentId: safePaymentId,
          status: 'processing',
          receivedAt: eventSnap?.exists ? (eventSnap.get('receivedAt') || FieldValue.serverTimestamp()) : FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        }, { merge: true });
        return 'claimed';
      });
      if (claimStatus === 'processed') {
        res.status(200).send('Duplicate event ignored');
        return;
      }
      if (claimStatus === 'conflict') {
        res.status(200).send('Payment conflict already flagged');
        return;
      }
      if (claimStatus === 'processing') {
        res.status(503).send('Processing, retry shortly');
        return;
      }
    }
    try {
      const order = await db.doc(`paymentOrders/${safeOrderId}`).get();
      if (!order.exists) {
        if (eventRef) {
          await eventRef.set({
            status: 'processed',
            processedAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          }, { merge: true });
        }
        res.status(200).send('Unrelated order');
        return;
      }
      if (order.get('status') === 'paid') {
        const recordedPaymentId = order.get('paymentId');
        if (recordedPaymentId && recordedPaymentId !== safePaymentId) {
          console.error('Payment conflict detected for order', {
            orderId: safeOrderId,
            recordedPaymentId,
            conflictingPaymentId: safePaymentId,
          });
          await db.collection('admin_alerts').doc(`payment_conflict_${safeOrderId}_${safePaymentId}`).set({
            type: 'payment_conflict',
            read: false,
            orderId: safeOrderId,
            uid: order.get('uid') || '',
            recordedPaymentId,
            conflictingPaymentId: safePaymentId,
            eventId: validEventId || null,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          }, { merge: true });
          if (eventRef) {
            await eventRef.set({
              status: 'conflict',
              conflictingOrderPaymentId: recordedPaymentId,
              updatedAt: FieldValue.serverTimestamp(),
            }, { merge: true });
          }
          res.status(200).send('Payment conflict flagged');
          return;
        }
        if (eventRef) {
          await eventRef.set({
            status: 'processed',
            processedAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          }, { merge: true });
        }
        res.status(200).send('Already paid');
        return;
      }
      await creditCapturedPayment(order.get('uid'), safeOrderId, safePaymentId);
      if (eventRef) {
        await eventRef.set({
          status: 'processed',
          processedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        }, { merge: true });
      }
      res.status(200).send('OK');
    } catch (innerErr) {
      if (eventRef) {
        await eventRef.set({
          status: 'failed',
          lastError: String(innerErr?.code || innerErr?.message || 'unknown').slice(0, 200),
          failedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        }, { merge: true }).catch(() => {});
      }
      throw innerErr;
    }
  } catch(e) {
    console.error('Payment recovery failed', e.code);
    res.status(500).send('Retry later');
  }
});

// ---------------------------------------------------------------------------
// Scalable Admin Dashboard Stats (.count() aggregations)
// ---------------------------------------------------------------------------
exports.adminGetDashboardStats = onCall(async (request) => {
  requireRole(request, ["super_admin", "admin"]);

  const [
    totalUsersSnap,
    totalProvidersSnap,
    approvedSadhaksSnap,
    onlineSadhaksSnap,
    pendingVerificationsSnap,
    activeSessionsSnap,
    totalSessionsSnap,
    pendingPayoutsSnap,
    openSupportTicketsSnap,
    unreadAlertsSnap,
    totalRefundsSnap,
    pendingFaqsSnap,
  ] = await Promise.all([
    db.collection("users").count().get(),
    db.collection("providers").count().get(),
    db.collection("sadhaks").where("status", "==", "APPROVED").where("isVerified", "==", true).count().get(),
    db.collection("sadhaks").where("isOnline", "==", true).count().get(),
    db.collection("verification_requests").where("status", "==", "PENDING").count().get(),
    db.collection("sessions").where("status", "in", ["pending", "accepted", "active"]).count().get(),
    db.collection("sessions").count().get(),
    db.collectionGroup("payout_requests").where("status", "==", "pending").count().get(),
    db.collection("support_tickets").where("status", "==", "open").count().get(),
    db.collection("admin_alerts").where("read", "==", false).count().get(),
    db.collection("refunds").count().get(),
    db.collection("faq_questions").where("status", "==", "pending").count().get(),
  ]);

  return {
    totalUsers: totalUsersSnap.data().count,
    totalProviders: totalProvidersSnap.data().count,
    approvedSadhaks: approvedSadhaksSnap.data().count,
    onlineSadhaks: onlineSadhaksSnap.data().count,
    pendingVerifications: pendingVerificationsSnap.data().count,
    activeSessions: activeSessionsSnap.data().count,
    totalSessions: totalSessionsSnap.data().count,
    pendingPayouts: pendingPayoutsSnap.data().count,
    openSupportTickets: openSupportTicketsSnap.data().count,
    unreadAdminAlerts: unreadAlertsSnap.data().count,
    totalRefunds: totalRefundsSnap.data().count,
    pendingFaqQuestions: pendingFaqsSnap.data().count,
    generatedAt: Date.now(),
  };
});

// ---------------------------------------------------------------------------
// Provider -> Public Sadhak Profile Mirror & Waitlist Online Alerts
// ---------------------------------------------------------------------------
const SAFE_PROVIDER_PUBLIC_FIELDS = [
  "name",
  "displayName",
  "bio",
  "photo",
  "photoUrl",
  "photoPath",
  "avatarUrl",
  "expertise",
  "specialities",
  "categories",
  "spokenLanguages",
  "experienceYears",
  "rate",
  "consultationFee",
  "pricePerCallMinute",
  "pricePerQuestion",
  "availability",
  "availabilityStatus",
  "isAvailable",
  "isOnline",
  "lastActiveAt",
  "lastHeartbeatAt",
];

exports.onProviderProfileWritten = onDocumentWritten(
  { document: "providers/{uid}", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const uid = event.params.uid;
    const before = event.data?.before?.exists ? (event.data.before.data() || {}) : null;
    const after = event.data?.after?.exists ? (event.data.after.data() || {}) : null;
    if (!after || after.deletionPending === true) return null;

    // Fast path: skip full config/profile sync when only heartbeat fields changed.
    if (before) {
      const changedKeys = Array.from(new Set([...Object.keys(before), ...Object.keys(after)]))
        .filter((k) => JSON.stringify(before[k]) !== JSON.stringify(after[k]));
      const heartbeatOnlyKeys = new Set(["lastHeartbeatAt", "lastActiveAt", "updatedAt"]);
      if (changedKeys.length > 0 && changedKeys.every((k) => heartbeatOnlyKeys.has(k))) {
        return null;
      }
    }

    const isApproved = after.status === "APPROVED" && after.isVerified === true;
    const sadhakRef = db.collection("sadhaks").doc(uid);
    const config = await getServerConfig();
    const requiredVersion = config.agreementVersion || "2.0";
    const sadhakSnap = await sadhakRef.get();
    const sadhakData = sadhakSnap.exists ? (sadhakSnap.data() || {}) : {};
    const hasAcceptedAgreement =
      after.acceptedAgreementVersion === requiredVersion ||
      sadhakData.acceptedAgreementVersion === requiredVersion;

    const wantsOnline =
      after.isOnline === true ||
      after.isAvailable === true ||
      after.availability === true ||
      after.availability === "available";

    if (wantsOnline && (!isApproved || !hasAcceptedAgreement)) {
      const revertPatch = {
        isOnline: false,
        isAvailable: false,
        availability: "unavailable",
        ...(hasAcceptedAgreement ? {} : { agreementPending: true }),
        updatedAt: FieldValue.serverTimestamp(),
      };
      await db.collection("providers").doc(uid).set(revertPatch, { merge: true }).catch(() => {});
      if (sadhakSnap.exists) {
        await sadhakRef.set(revertPatch, { merge: true }).catch(() => {});
      }
      return null;
    }

    // 1. Mirror safe public fields to sadhaks/{uid} when provider is approved or public doc exists
    if (isApproved || sadhakSnap.exists) {
      const publicPatch = {};
      for (const field of SAFE_PROVIDER_PUBLIC_FIELDS) {
        if (!isApproved && ["isOnline", "isAvailable", "availability"].includes(field)) {
          continue;
        }
        if (after[field] !== undefined && JSON.stringify(after[field]) !== JSON.stringify(before?.[field])) {
          publicPatch[field] = after[field];
        }
      }

      const normalizedLanguages = providerLanguages(after);
      const prevLanguages = before ? providerLanguages(before) : [];
      if (normalizedLanguages.length > 0 && JSON.stringify(normalizedLanguages) !== JSON.stringify(prevLanguages)) {
        publicPatch.languages = normalizedLanguages;
      }

      if (validRates(after)) {
        for (const rateKey of ["chatPricePerMin", "callPricePerMin", "sessionPrice30Min"]) {
          if (after[rateKey] !== undefined && after[rateKey] !== before?.[rateKey]) {
            publicPatch[rateKey] = after[rateKey];
          }
        }
      }

      if (Object.keys(publicPatch).length > 0) {
        publicPatch.updatedAt = FieldValue.serverTimestamp();
        await sadhakRef.set(publicPatch, { merge: true }).catch((err) => {
          console.error(`[onProviderProfileWritten] mirror to sadhaks/${uid} failed:`, err);
        });
      }
    }

    // 2. Notify waitlisted seekers when an approved provider transitions to isOnline === true
    const becameOnline = after.isOnline === true && before?.isOnline !== true;
    if (becameOnline && isApproved && hasAcceptedAgreement) {
      const sadhakName = String(after.name || after.displayName || "Sadhak").trim().slice(0, 60);
      const [bySadhakIdSnap, byProviderIdSnap] = await Promise.all([
        db.collection("waitlist").where("sadhakId", "==", uid).limit(100).get(),
        db.collection("waitlist").where("providerId", "==", uid).limit(100).get(),
      ]);

      const waitlistDocs = new Map();
      bySadhakIdSnap.docs.forEach((doc) => waitlistDocs.set(doc.id, doc));
      byProviderIdSnap.docs.forEach((doc) => waitlistDocs.set(doc.id, doc));

      const notifiedUsers = new Set();
      for (const [, wDoc] of waitlistDocs) {
        const wData = wDoc.data() || {};
        if (wData.notified === true) continue;
        const seekerUid = typeof wData.userId === "string" ? wData.userId.trim() : "";
        if (!seekerUid || seekerUid === uid || notifiedUsers.has(seekerUid)) continue;
        notifiedUsers.add(seekerUid);

        try {
          const tokens = await resolveFcmTokens(seekerUid, false);
          if (tokens.length > 0) {
            const response = await getMessaging().sendEachForMulticast({
              tokens,
              notification: {
                title: `${sadhakName} अब ऑनलाइन हैं`,
                body: `${sadhakName} is now online and available for consultation.`,
              },
              data: {
                type: "sadhak_online",
                sadhakId: uid,
                providerId: uid,
              },
            });
            response.responses.forEach((resp, idx) => {
              if (!resp.success) {
                const code = resp.error?.code;
                if (code === "messaging/registration-token-not-registered" || code === "messaging/invalid-registration-token") {
                  const invalidToken = tokens[idx];
                  pruneInvalidFcmToken(db.collection("users").doc(seekerUid), invalidToken).catch(() => {});
                }
              }
            });
          }
          await wDoc.ref.set({
            notified: true,
            notifiedAt: FieldValue.serverTimestamp(),
          }, { merge: true });
        } catch (err) {
          console.error(`[onProviderProfileWritten] waitlist notify failed for ${seekerUid}:`, err);
        }
      }
    }

    return null;
  }
);

// ---------------------------------------------------------------------------
// Scheduled Consultation Slot Booking (max 3 active slots per seeker)
// ---------------------------------------------------------------------------
exports.bookConsultationSlot = onCall(async (request) => {
  const seekerId = requireUid(request);
  const data = request.data || {};
  const providerId = requireId(data.providerId || data.sadhakId, "providerId");
  if (providerId === seekerId) {
    throw new HttpsError("invalid-argument", "Cannot book a consultation slot with yourself.");
  }

  const rawStart = data.slotStartAt ?? data.scheduledAt;
  let startMs = 0;
  if (typeof rawStart === "number" && Number.isFinite(rawStart)) {
    startMs = rawStart < 1e12 ? rawStart * 1000 : rawStart;
  } else if (typeof rawStart === "string" && rawStart.trim()) {
    const parsed = Date.parse(rawStart.trim());
    startMs = Number.isFinite(parsed) ? parsed : Number(rawStart.trim());
  }
  const nowMs = Date.now();
  const minFutureMs = nowMs + 5 * 60 * 1000;
  const maxFutureMs = nowMs + 30 * 24 * 60 * 60 * 1000;
  if (!Number.isFinite(startMs) || startMs < minFutureMs || startMs > maxFutureMs) {
    throw new HttpsError("invalid-argument", "Slot time must be between 5 minutes and 30 days in the future.");
  }

  const durationMinutes = Number.isInteger(Number(data.durationMinutes)) ? Number(data.durationMinutes) : 30;
  if (durationMinutes < 15 || durationMinutes > 60) {
    throw new HttpsError("invalid-argument", "durationMinutes must be an integer between 15 and 60.");
  }

  const consultationType = typeof data.consultationType === "string" && data.consultationType.trim()
    ? data.consultationType.trim().toUpperCase()
    : "SESSION_30";
  if (!["SESSION_30", "CALL_PER_MIN", "CHAT_PER_MIN", "VOICE", "CHAT"].includes(consultationType)) {
    throw new HttpsError("invalid-argument", "Invalid consultationType.");
  }

  const notes = typeof data.notes === "string" ? data.notes.trim().slice(0, 500) : "";
  const endMs = startMs + durationMinutes * 60 * 1000;
  const slotDocId = `${providerId}_${Math.floor(startMs / 60000)}`;
  const slotRef = db.collection("scheduled_slots").doc(slotDocId);

  const config = await getServerConfig();
  const requiredAgreementVersion = config.agreementVersion || "2.0";

  const result = await db.runTransaction(async (tx) => {
    const [provSnap, sadhakSnap, userSnap, existingSlotSnap, seekerActiveSlotsSnap] = await Promise.all([
      tx.get(db.collection("providers").doc(providerId)),
      tx.get(db.collection("sadhaks").doc(providerId)),
      tx.get(db.collection("users").doc(seekerId)),
      tx.get(slotRef),
      tx.get(
        db.collection("scheduled_slots")
          .where("seekerId", "==", seekerId)
          .where("status", "in", ["booked", "confirmed", "scheduled"])
          .limit(50)
      ),
    ]);

    if (!provSnap.exists) {
      throw new HttpsError("not-found", "Sadhak not found.");
    }
    const prov = provSnap.data() || {};
    const sadhak = sadhakSnap.exists ? (sadhakSnap.data() || {}) : {};
    const hasAcceptedAgreement =
      prov.acceptedAgreementVersion === requiredAgreementVersion ||
      sadhak.acceptedAgreementVersion === requiredAgreementVersion;
    if (prov.status !== "APPROVED" || prov.isVerified !== true || !hasAcceptedAgreement || prov.deletionPending || prov.suspended || prov.blocked) {
      throw new HttpsError("failed-precondition", "Sadhak is not available for scheduled bookings.");
    }

    const user = userSnap.exists ? (userSnap.data() || {}) : {};
    if (user.deletionPending || user.blocked || user.disabled) {
      throw new HttpsError("permission-denied", "Account is not eligible to book consultation slots.");
    }

    const activeCount = seekerActiveSlotsSnap.docs.filter((doc) => {
      const slotEnd = millisOf(doc.get("slotEndAt")) || millisOf(doc.get("slotStartAt"));
      return slotEnd === 0 || slotEnd > nowMs;
    }).length;
    if (activeCount >= 3) {
      throw new HttpsError("failed-precondition", "Maximum 3 active scheduled consultation slots allowed per seeker.");
    }

    if (existingSlotSnap.exists && ["booked", "confirmed", "scheduled"].includes(existingSlotSnap.get("status"))) {
      throw new HttpsError("already-exists", "This consultation slot is already booked.");
    }

    const seekerName = String(user.name || user.userName || "Devotee").trim().slice(0, 80);
    const providerName = String(prov.name || prov.displayName || "Sadhak").trim().slice(0, 80);

    tx.set(slotRef, {
      slotId: slotDocId,
      seekerId,
      providerId,
      sadhakId: providerId,
      participants: [seekerId, providerId],
      seekerName,
      providerName,
      consultationType,
      durationMinutes,
      slotStartAt: Timestamp.fromMillis(startMs),
      slotEndAt: Timestamp.fromMillis(endMs),
      notes,
      status: "booked",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      slotId: slotDocId,
      status: "booked",
      providerId,
      slotStartAt: startMs,
      slotEndAt: endMs,
      durationMinutes,
      consultationType,
    };
  });

  // Notify provider best-effort
  try {
    const tokens = await resolveFcmTokens(providerId, true);
    if (tokens.length > 0) {
      await getMessaging().sendEachForMulticast({
        tokens,
        notification: {
          title: "नया परामर्श स्लॉट बुक हुआ",
          body: "A seeker has scheduled a consultation slot with you.",
        },
        data: {
          type: "scheduled_slot_booked",
          slotId: result.slotId,
        },
      });
    }
  } catch (err) {
    console.warn("[bookConsultationSlot] provider notify failed:", err.message);
  }

  return result;
});

// ---------------------------------------------------------------------------
// Daily Shlok Reminder Push Notification (07:00 IST)
// ---------------------------------------------------------------------------
exports.sendDailyShlokReminder = onSchedule(
  { schedule: "0 7 * * *", timeZone: "Asia/Kolkata" },
  async () => {
    let title = "प्रातःकालीन वैदिक श्लोक";
    let body = "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन। — श्रीमद्भगवद्गीता";
    let verseId = "default_gita_2_47";

    try {
      const dailySnap = await db.collection("app_content").doc("daily_verse").get();
      let verseData = dailySnap.exists ? (dailySnap.data()?.verse || dailySnap.data()) : null;
      if (dailySnap.exists && dailySnap.data()?.activeVerseId) {
        verseId = String(dailySnap.data().activeVerseId);
      }

      if (!verseData || (!verseData.shlok && !verseData.sanskrit && !verseData.text && !verseData.meaningHi)) {
        const libSnap = await db.collection("verse_library")
          .where("active", "==", true)
          .orderBy("order", "asc")
          .limit(1)
          .get();
        if (!libSnap.empty) {
          verseId = libSnap.docs[0].id;
          verseData = libSnap.docs[0].data() || {};
        }
      }

      if (verseData) {
        const verseTitle = verseData.titleHi || verseData.title || verseData.source;
        const verseBody = verseData.shlok || verseData.sanskrit || verseData.text || verseData.meaningHi || verseData.meaning;
        if (typeof verseTitle === "string" && verseTitle.trim()) {
          title = verseTitle.trim().slice(0, 60);
        }
        if (typeof verseBody === "string" && verseBody.trim()) {
          body = verseBody.trim().slice(0, 200);
        }
      }
    } catch (err) {
      console.warn("[sendDailyShlokReminder] fallback shlok used:", err.message);
    }

    let successCount = 0;
    let failureCount = 0;
    try {
      await getMessaging().send({
        topic: "all_users",
        notification: { title, body },
        data: {
          type: "daily_shlok",
          verseId,
          title,
          body,
        },
      });
      successCount = 1;
    } catch (err) {
      console.error("[sendDailyShlokReminder] FCM send failed:", err);
      failureCount = 1;
    }

    await db.collection("notification_log").add({
      adminUid: "system:sendDailyShlokReminder",
      audience: "all_users",
      type: "daily_shlok",
      verseId,
      title,
      body,
      sentAt: FieldValue.serverTimestamp(),
      successCount,
      failureCount,
    });
  }
);

exports.secureSubmitSessionReview = onCall(async (request) => {
  const uid = requireUid(request);
  const data = request.data || {};
  const sessionId = requireId(data.sessionId, "sessionId");
  const rating = Number(data.rating);
  if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
    throw new HttpsError("invalid-argument", "rating must be an integer between 1 and 5.");
  }
  if (data.comment !== undefined && data.comment !== null && typeof data.comment !== "string") {
    throw new HttpsError("invalid-argument", "comment must be a string.");
  }
  if (data.reviewText !== undefined && data.reviewText !== null && typeof data.reviewText !== "string") {
    throw new HttpsError("invalid-argument", "reviewText must be a string.");
  }
  const primaryComment = typeof data.comment === "string" ? data.comment.trim() : "";
  const legacyComment = typeof data.reviewText === "string" ? data.reviewText.trim() : "";
  const rawComment = primaryComment || legacyComment;
  if (rawComment.length > 1000) {
    throw new HttpsError("invalid-argument", "comment cannot exceed 1000 characters.");
  }
  if (data.isAnonymous !== undefined && data.isAnonymous !== null && typeof data.isAnonymous !== "boolean") {
    throw new HttpsError("invalid-argument", "isAnonymous must be a boolean.");
  }
  const isAnonymous = data.isAnonymous === true;
  if (data.tags !== undefined && data.tags !== null && !Array.isArray(data.tags)) {
    throw new HttpsError("invalid-argument", "tags must be an array of strings.");
  }
  const rawTags = Array.isArray(data.tags) ? data.tags : [];
  if (rawTags.length > 10) {
    throw new HttpsError("invalid-argument", "tags cannot contain more than 10 items.");
  }
  const normalizedTags = [];
  const seenTags = new Set();
  for (const item of rawTags) {
    if (typeof item !== "string") {
      throw new HttpsError("invalid-argument", "each tag must be a string.");
    }
    const trimmedTag = item.trim();
    if (!trimmedTag) continue;
    if (trimmedTag.length > 60) {
      throw new HttpsError("invalid-argument", "each tag cannot exceed 60 characters.");
    }
    if (!seenTags.has(trimmedTag)) {
      seenTags.add(trimmedTag);
      normalizedTags.push(trimmedTag);
    }
  }

  const reviewId = `session_${sessionId}`;
  const deletionJobRef = db.doc(`accountDeletionJobs/${uid}`);
  const sessionRef = db.doc(`sessions/${sessionId}`);
  const reviewRef = db.doc(`reviews/${reviewId}`);

  await db.runTransaction(async (tx) => {
    const [deletionJobSnap, sessionSnap, existingReviewSnap] = await Promise.all([
      tx.get(deletionJobRef),
      tx.get(sessionRef),
      tx.get(reviewRef),
    ]);

    if (deletionJobSnap.exists) {
      throw new HttpsError("failed-precondition", "Account deletion is in progress.");
    }
    if (!sessionSnap.exists) {
      throw new HttpsError("not-found", "Session not found.");
    }

    const session = sessionSnap.data() || {};
    if (session.seekerId !== uid && session.userId !== uid) {
      throw new HttpsError("permission-denied", "Only the session seeker can submit a review.");
    }

    const statusLower = String(session.status || "").toLowerCase();
    const isCompleted = statusLower !== "cancelled_noshow" &&
      session.providerAccepted === true &&
      (["completed", "ended", "settled", "closed"].includes(statusLower) || session.settled === true);
    if (!isCompleted) {
      throw new HttpsError("failed-precondition", "Only completed, provider-accepted sessions can be reviewed.");
    }

    if (existingReviewSnap.exists || session.hasReview || session.reviewId) {
      throw new HttpsError("already-exists", "Session has already been reviewed.");
    }

    const providerId = requireId(session.providerId || session.sadhakId, "providerId");
    const providerRef = db.doc(`providers/${providerId}`);
    const sadhakRef = db.doc(`sadhaks/${providerId}`);
    const providerReviewRef = providerRef.collection("reviews").doc(reviewId);

    const [provSnap, sadhakSnap] = await Promise.all([
      tx.get(providerRef),
      tx.get(sadhakRef),
    ]);

    const provData = provSnap.exists ? (provSnap.data() || {}) : {};
    const sadhakData = sadhakSnap.exists ? (sadhakSnap.data() || {}) : {};
    const baseTotal = Number(provData.totalReviews ?? sadhakData.totalReviews ?? 0) || 0;
    const baseSum = Number(
      provData.ratingSum ??
      sadhakData.ratingSum ??
      ((Number(provData.rating ?? sadhakData.rating ?? 0) || 0) * baseTotal)
    ) || 0;
    const totalReviews = baseTotal + 1;
    const ratingSum = baseSum + rating;
    const newRating = Math.round((ratingSum / totalReviews) * 100) / 100;

    const now = FieldValue.serverTimestamp();
    const reviewDoc = {
      reviewId,
      ...(isAnonymous ? {} : { sessionId, seekerId: uid, userId: uid }),
      providerId,
      sadhakId: providerId,
      rating,
      comment: rawComment,
      tags: normalizedTags,
      isAnonymous,
      createdAt: now,
      updatedAt: now,
    };

    const reviewerInitial = isAnonymous
      ? ""
      : String(session.seekerName || "").trim().slice(0, 1).toUpperCase();
    const publicReviewDoc = {
      reviewId,
      providerId,
      sadhakId: providerId,
      rating,
      comment: rawComment,
      tags: normalizedTags,
      reviewerInitial,
      isAnonymous,
      hidden: false,
      createdAt: now,
    };

    tx.set(reviewRef, reviewDoc);
    tx.set(providerReviewRef, reviewDoc);
    tx.set(db.doc(`public_reviews/${reviewId}`), publicReviewDoc);
    tx.update(sessionRef, {
      hasReview: true,
      reviewId,
      rating,
      ratedAt: now,
    });

    const ratingPatch = {
      totalReviews,
      ratingSum,
      rating: newRating,
      updatedAt: now,
    };
    tx.set(providerRef, ratingPatch, { merge: true });
    tx.set(sadhakRef, ratingPatch, { merge: true });
  });

  return { reviewId };
});

exports.onVerificationDocumentCreated = onDocumentCreated(
  { document: "verification_requests/{requestId}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const snap = event.data;
    if (!snap) return null;
    const requestId = event.params.requestId;
    const data = snap.data() || {};
    const providerId = typeof data.providerId === "string" ? data.providerId.trim() : "";
    const providerName = typeof data.providerName === "string" && data.providerName.trim()
      ? data.providerName.trim()
      : "Sadhak";
    const docType = typeof data.docType === "string" ? data.docType.trim() : "";
    const confirmationId = typeof data.confirmationId === "string" && data.confirmationId.trim()
      ? data.confirmationId.trim()
      : requestId;
    const now = FieldValue.serverTimestamp();

    const batch = db.batch();

    batch.set(db.collection("adminAuditLogs").doc(`verif_${requestId}`), {
      action: "VERIFICATION_DOCUMENT_UPLOADED",
      category: "KYC",
      requestId,
      providerId,
      providerName,
      docType,
      confirmationId,
      createdAt: now,
    });

    batch.set(db.collection("admin_alerts").doc(`alert_${requestId}`), {
      type: "DOCUMENT_VERIFICATION",
      title: `KYC Verification Request — ${providerName}`,
      message: `${providerName} submitted KYC verification documents (${docType || "ID"}) for review.`,
      providerId,
      providerName,
      requestId,
      confirmationId,
      priority: "HIGH",
      status: "PENDING_REVIEW",
      read: false,
      createdAt: now,
    });

    if (providerId) {
      batch.set(
        db.collection("providers").doc(providerId).collection("notifications").doc(`verification_${requestId}`),
        {
          title: "Documents received",
          message: `Your KYC verification request (${confirmationId}) has been received and queued for review.`,
          type: "VERIFICATION",
          requestId,
          confirmationId,
          isRead: false,
          timestamp: now,
        }
      );
    }

    batch.set(
      snap.ref,
      {
        routedToAdmin: true,
        adminAlertDispatched: true,
        routedAt: now,
        updatedAt: now,
      },
      { merge: true }
    );

    await batch.commit();
    return null;
  }
);

// ---------------------------------------------------------------------------
// High-Priority Data-Only FCM Push for Incoming Call & Chat Sessions
// ---------------------------------------------------------------------------
async function sendIncomingSessionPush(sessionId) {
  const safeSessionId = requireId(sessionId, "sessionId");
  const sessionRef = db.collection("sessions").doc(safeSessionId);
  const SEND_LEASE_MS = 30 * 1000;

  let sessionData = null;
  const shouldSend = await db.runTransaction(async (tx) => {
    const snap = await tx.get(sessionRef);
    if (!snap.exists) return false;
    const s = snap.data() || {};
    if (s.incomingPushDispatched === true || s.settled === true || s.status !== "pending") {
      return false;
    }
    const acceptByMs = millisOf(s.acceptBy);
    if (acceptByMs > 0 && acceptByMs <= Date.now()) {
      return false;
    }
    if (s.incomingPushState === "sending") {
      const leasedAtMs = millisOf(s.incomingPushLeasedAt);
      if (leasedAtMs > 0 && Date.now() - leasedAtMs < SEND_LEASE_MS) {
        return false;
      }
    }
    sessionData = s;
    tx.update(sessionRef, {
      incomingPushState: "sending",
      incomingPushLeasedAt: FieldValue.serverTimestamp(),
    });
    return true;
  });

  if (!shouldSend || !sessionData) return { skipped: true };

  const providerId = typeof sessionData.providerId === "string" ? sessionData.providerId.trim() : "";
  if (!providerId) {
    await sessionRef.update({ incomingPushState: "failed" }).catch(() => {});
    return { skipped: true };
  }

  let tokens;
  try {
    tokens = await resolveFcmTokens(providerId, true);
  } catch (err) {
    await sessionRef.update({ incomingPushState: "failed" }).catch(() => {});
    throw err;
  }
  if (tokens.length === 0) {
    await sessionRef.update({ incomingPushState: "no_tokens" }).catch(() => {});
    return { skipped: true, reason: "no_tokens" };
  }

  const isCall = CALL_TYPES.includes(sessionData.type);
  const pushType = isCall ? "incoming_call" : "chat_message";
  const callerName = String(sessionData.seekerName || "Devotee").trim().slice(0, 80);
  const questionSnippet = String(sessionData.questionText || "").trim().slice(0, 500);

  const pushTitle = isCall ? `Incoming call from ${callerName}` : `New chat request from ${callerName}`;
  const pushBody = questionSnippet || (isCall ? "Tap to answer" : pushTitle);

  let response;
  try {
    response = await getMessaging().sendEachForMulticast({
      tokens,
      data: {
        type: pushType,
        sessionId: safeSessionId,
        callId: safeSessionId,
        chatId: safeSessionId,
        callerId: String(sessionData.seekerId || ""),
        seekerId: String(sessionData.seekerId || ""),
        callerName,
        senderName: callerName,
        providerId,
        consultationType: String(sessionData.type || ""),
        sessionType: String(sessionData.type || ""),
        channelName: String(sessionData.channel || channelFor(safeSessionId)),
        questionText: questionSnippet,
        title: pushTitle,
        body: pushBody,
        text: pushBody,
        isFreeTrial: String(Boolean(sessionData.isFreeTrial)),
        timestamp: String(Date.now()),
      },
      android: isCall
        ? { priority: "high", directBootOk: true, ttl: 45000 }
        : { priority: "high", ttl: 300000 },
    });
  } catch (err) {
    await sessionRef.update({ incomingPushState: "failed" }).catch(() => {});
    throw err;
  }

  const anySuccess = response.successCount > 0;
  await sessionRef.update({
    incomingPushDispatched: anySuccess,
    incomingPushState: anySuccess ? "sent" : "failed",
    ...(anySuccess ? { incomingPushDispatchedAt: FieldValue.serverTimestamp() } : {}),
  }).catch(() => {});

  response.responses.forEach((resp, idx) => {
    if (!resp.success) {
      const code = resp.error?.code;
      if (code === "messaging/registration-token-not-registered" || code === "messaging/invalid-registration-token") {
        const invalidToken = tokens[idx];
        pruneInvalidFcmToken(db.collection("providers").doc(providerId).collection("private").doc("device"), invalidToken).catch(() => {});
        pruneInvalidFcmToken(db.collection("providers").doc(providerId), invalidToken).catch(() => {});
        pruneInvalidFcmToken(db.collection("sadhaks").doc(providerId), invalidToken).catch(() => {});
      }
    }
  });

  return { sent: true, type: pushType, tokenCount: tokens.length };
}

exports.onSessionCreatedPush = onDocumentCreated(
  { document: "sessions/{sessionId}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const sessionId = event.params.sessionId;
    if (!sessionId) return null;
    try {
      await sendIncomingSessionPush(sessionId);
    } catch (err) {
      console.error(`[onSessionCreatedPush] failed for ${sessionId}:`, err);
    }
    return null;
  }
);

// ---------------------------------------------------------------------------
// Public Dreams Counter, Cleanup & Verified-Sadhak Highlight Triggers
// ---------------------------------------------------------------------------
exports.onPublicDreamDeleted = onDocumentDeleted(
  { document: "public_dreams/{dreamId}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const dreamId = event.params.dreamId;
    if (!dreamId) return null;
    const dreamRef = db.collection("public_dreams").doc(dreamId);
    try {
      await Promise.all([
        db.recursiveDelete(dreamRef.collection("comments")),
        db.recursiveDelete(dreamRef.collection("likes")),
      ]);
    } catch (err) {
      console.error(`[onPublicDreamDeleted] failed to clean subcollections for ${dreamId}:`, err);
    }
    return null;
  }
);

exports.onPublicDreamLikeWritten = onDocumentWritten(
  { document: "public_dreams/{dreamId}/likes/{likerId}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const dreamId = event.params.dreamId;
    const beforeExists = Boolean(event.data?.before?.exists);
    const afterExists = Boolean(event.data?.after?.exists);
    if (beforeExists === afterExists) return null;

    const dreamRef = db.collection("public_dreams").doc(dreamId);
    await db.runTransaction(async (tx) => {
      const dreamSnap = await tx.get(dreamRef);
      if (!dreamSnap.exists) return;
      const currentLikes = Number(dreamSnap.get("likeCount")) || 0;
      const delta = afterExists ? 1 : -1;
      const nextLikes = Math.max(0, currentLikes + delta);
      tx.update(dreamRef, {
        likeCount: nextLikes,
        updatedAt: FieldValue.serverTimestamp(),
      });
    });
    return null;
  }
);

exports.onPublicDreamCommentWritten = onDocumentWritten(
  { document: "public_dreams/{dreamId}/comments/{commentId}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const dreamId = event.params.dreamId;
    const commentId = event.params.commentId;
    const beforeExists = Boolean(event.data?.before?.exists);
    const afterExists = Boolean(event.data?.after?.exists);
    if (!beforeExists && !afterExists) return null;

    const beforeData = beforeExists ? (event.data.before.data() || {}) : null;
    const afterData = afterExists ? (event.data.after.data() || {}) : null;
    const authorId = afterData && typeof afterData.userId === "string" ? afterData.userId.trim() : "";

    let isVerifiedSadhakAuthor = false;
    let verifiedSadhakName = "";
    if (afterExists && authorId) {
      const [provSnap, sadhakSnap] = await Promise.all([
        db.collection("providers").doc(authorId).get(),
        db.collection("sadhaks").doc(authorId).get(),
      ]);
      const prov = provSnap.exists ? (provSnap.data() || {}) : {};
      const sadhak = sadhakSnap.exists ? (sadhakSnap.data() || {}) : {};
      isVerifiedSadhakAuthor =
        (prov.status === "APPROVED" && prov.isVerified === true) ||
        (sadhak.status === "APPROVED" && sadhak.isVerified === true);
      verifiedSadhakName = String(
        prov.name || prov.displayName || sadhak.name || sadhak.displayName || afterData.authorName || "Sadhak"
      ).trim().slice(0, 80);

      const commentPatch = {};
      if (Boolean(afterData.isSadhak) !== isVerifiedSadhakAuthor) {
        commentPatch.isSadhak = isVerifiedSadhakAuthor;
      }
      if (isVerifiedSadhakAuthor && verifiedSadhakName && afterData.authorName !== verifiedSadhakName) {
        commentPatch.authorName = verifiedSadhakName;
      }
      if (Object.keys(commentPatch).length > 0 && event.data?.after?.ref) {
        await event.data.after.ref.set(commentPatch, { merge: true }).catch(() => {});
      }
    }

    const dreamRef = db.collection("public_dreams").doc(dreamId);
    let replacementTopComment = undefined;
    if (beforeExists && !afterExists) {
      const dreamSnap = await dreamRef.get();
      if (!dreamSnap.exists) return null;
      const currentTop = dreamSnap.get("topSadhakComment");
      const matchesDeletedTop = currentTop && (
        currentTop.commentId === commentId ||
        (!currentTop.commentId &&
          currentTop.sadhakId === (beforeData?.userId || "") &&
          currentTop.text === String(beforeData?.text || "").trim().slice(0, 500))
      );
      if (matchesDeletedTop) {
        const recentCommentsSnap = await dreamRef.collection("comments")
          .orderBy("createdAt", "desc")
          .limit(50)
          .get();
        const nextSadhakDoc = recentCommentsSnap.docs.find((doc) => {
          const d = doc.data() || {};
          return d.isSadhak === true && typeof d.text === "string" && d.text.trim().length > 0;
        });
        if (nextSadhakDoc) {
          const d = nextSadhakDoc.data() || {};
          const nextAvatar = sanitizeDreamAvatarFields({
            avatarId: d.authorAvatarId,
            avatarUrl: d.authorPhotoUrl,
          });
          replacementTopComment = {
            commentId: nextSadhakDoc.id,
            sadhakId: String(d.userId || "").trim(),
            sadhakName: String(d.authorName || "Sadhak").trim().slice(0, 80),
            text: d.text.trim().slice(0, 500),
            createdAt: d.createdAt || FieldValue.serverTimestamp(),
            authorAvatarId: nextAvatar.authorAvatarId,
            authorPhotoUrl: nextAvatar.authorPhotoUrl,
          };
        } else {
          replacementTopComment = null;
        }
      }
    }

    await db.runTransaction(async (tx) => {
      const dreamSnap = await tx.get(dreamRef);
      if (!dreamSnap.exists) return;
      const updates = { updatedAt: FieldValue.serverTimestamp() };

      if (beforeExists !== afterExists) {
        const currentComments = Number(dreamSnap.get("commentCount")) || 0;
        const delta = afterExists ? 1 : -1;
        updates.commentCount = Math.max(0, currentComments + delta);
      }

      const currentTop = dreamSnap.get("topSadhakComment");
      if (afterExists && isVerifiedSadhakAuthor && typeof afterData.text === "string" && afterData.text.trim()) {
        const isCreate = !beforeExists;
        const isEditingCurrentTop = beforeExists && (
          !currentTop ||
          currentTop.commentId === commentId ||
          (!currentTop.commentId &&
            currentTop.sadhakId === (beforeData?.userId || "") &&
            currentTop.text === String(beforeData?.text || "").trim().slice(0, 500))
        );
        if (isCreate || isEditingCurrentTop) {
          const topAvatar = sanitizeDreamAvatarFields({
            avatarId: afterData.authorAvatarId,
            avatarUrl: afterData.authorPhotoUrl,
          });
          updates.topSadhakComment = {
            commentId,
            sadhakId: authorId,
            sadhakName: verifiedSadhakName,
            text: afterData.text.trim().slice(0, 500),
            createdAt: afterData.createdAt || FieldValue.serverTimestamp(),
            authorAvatarId: topAvatar.authorAvatarId,
            authorPhotoUrl: topAvatar.authorPhotoUrl,
          };
        }
      } else if (beforeExists && !afterExists && replacementTopComment !== undefined) {
        const stillMatchesDeletedTop = currentTop && (
          currentTop.commentId === commentId ||
          (!currentTop.commentId &&
            currentTop.sadhakId === (beforeData?.userId || "") &&
            currentTop.text === String(beforeData?.text || "").trim().slice(0, 500))
        );
        if (stillMatchesDeletedTop) {
          updates.topSadhakComment = replacementTopComment === null
            ? FieldValue.delete()
            : replacementTopComment;
        }
      } else if (beforeExists && afterExists && !isVerifiedSadhakAuthor && currentTop?.commentId === commentId) {
        updates.topSadhakComment = FieldValue.delete();
      }

      tx.update(dreamRef, updates);
    });
    return null;
  }
);

function sanitizeDreamAvatarFields(userData) {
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

async function commitBatchedUpdates(docRefs, payload, chunkSize = 400) {
  for (let i = 0; i < docRefs.length; i += chunkSize) {
    const batch = db.batch();
    const slice = docRefs.slice(i, i + chunkSize);
    for (const ref of slice) {
      batch.update(ref, payload);
    }
    await batch.commit();
  }
}

exports.onUserAvatarUpdated = onDocumentUpdated(
  { document: "users/{uid}", region: "us-central1", ...FIRESTORE_TRIGGER_OPTS },
  async (event) => {
    const uid = event.params.uid;
    if (!uid) return null;

    const beforeAvatar = sanitizeDreamAvatarFields(event.data?.before?.data());
    const afterAvatar = sanitizeDreamAvatarFields(event.data?.after?.data());
    if (
      beforeAvatar.authorAvatarId === afterAvatar.authorAvatarId &&
      beforeAvatar.authorPhotoUrl === afterAvatar.authorPhotoUrl
    ) {
      return null;
    }

    const avatarPatch = {
      authorAvatarId: afterAvatar.authorAvatarId,
      authorPhotoUrl: afterAvatar.authorPhotoUrl,
    };

    const dreamsSnap = await db.collection("public_dreams").where("userId", "==", uid).get();
    if (!dreamsSnap.empty) {
      await commitBatchedUpdates(
        dreamsSnap.docs.map((doc) => doc.ref),
        avatarPatch
      );
    }

    try {
      const commentsSnap = await db.collectionGroup("comments").where("userId", "==", uid).get();
      if (!commentsSnap.empty) {
        await commitBatchedUpdates(
          commentsSnap.docs.map((doc) => doc.ref),
          avatarPatch
        );
      }
    } catch (err) {
      console.warn(
        `onUserAvatarUpdated: collectionGroup("comments") query failed for uid=${uid}. ` +
        `Ensure a COLLECTION_GROUP single-field index override exists for comments.userId.`,
        err?.message || err
      );
    }

    return null;
  }
);
