'use strict';
const crypto = require('crypto');
const MIN_PAYOUT_PAISE = 10000;
const DELETED_LABEL = 'हटाया गया उपयोगकर्ता';

function sha256(val) {
  return crypto.createHash('sha256').update(String(val || '').trim()).digest('hex');
}

module.exports=({db,admin,FieldValue:F,Timestamp:T,HttpsError:E,requireUid})=>({
  async request(request) {
    const uid=requireUid(request),authTime=request.auth.token.auth_time;
    if(request.data?.confirm!=='DELETE')throw new E('invalid-argument','Type DELETE to confirm.');
    if(!Number.isFinite(authTime) || authTime>Date.now()/1000+30 || Date.now()/1000-authTime>300)throw new E('failed-precondition','Verify your phone again before deleting.');
    const acknowledgeRefund = request.data?.acknowledgeRefund === true;
    const job=db.doc(`accountDeletionJobs/${uid}`),provider=db.doc(`providers/${uid}`);
    await db.runTransaction(async tx=>{
      const [j,p,s,w,lock,user]=await Promise.all([tx.get(job),tx.get(provider),tx.get(db.doc(`sadhaks/${uid}`)),tx.get(db.doc(`providers/${uid}/wallet/summary`)),tx.get(db.doc(`sessionLocks/${uid}`)),tx.get(db.doc(`users/${uid}`))]);
      if(j.exists)return;
      if(!p.exists && !user.exists)throw new E('permission-denied','Account profile required.');
      if(lock.exists)throw new E('failed-precondition','Finish your pending or active session first.');
      const [providerSessions, seekerSessions]=await Promise.all([
        p.exists?tx.get(db.collection('sessions').where('providerId','==',uid).where('status','in',['pending','active','accepted']).limit(1)):Promise.resolve({empty:true}),
        tx.get(db.collection('sessions').where('seekerId','==',uid).where('status','in',['pending','active','accepted']).limit(1)),
      ]);
      if(!providerSessions.empty || !seekerSessions.empty)throw new E('failed-precondition','Finish your pending or active session first.');

      const seekerBalance = user.exists ? (Number(user.get('walletBalance')||0) + Number(user.get('reservedBalance')||0)) : 0;
      const providerSummaryBalance = p.exists ? Number(w.get('balance')||0) : 0;
      const providerWalletBalance = p.exists ? Number(p.get('walletBalance')||0) : 0;
      const providerTotalBalance = providerSummaryBalance > 0 ? providerSummaryBalance : providerWalletBalance;

      if (seekerBalance > 0 && !acknowledgeRefund) {
        throw new E('failed-precondition', 'REFUND_ACKNOWLEDGEMENT_REQUIRED');
      }

      const lastPaymentSnap = seekerBalance > 0
        ? await tx.get(db.collection('walletLedger').where('uid','==',uid).where('purpose','==','recharge').orderBy('createdAt','desc').limit(1))
        : { empty: true };
      const lastPaymentId = !lastPaymentSnap.empty ? String(lastPaymentSnap.docs[0].get('paymentId') || lastPaymentSnap.docs[0].id) : '';

      if (seekerBalance > 0) {
        tx.set(db.collection('refund_pending').doc(`del_${sha256(uid).slice(0,24)}`), {
          amountPaise: seekerBalance,
          uidHash: sha256(uid),
          lastPaymentId,
          role: 'seeker',
          status: 'pending',
          createdAt: F.serverTimestamp(),
        });
        tx.set(user.ref, {
          walletBalance: 0,
          reservedBalance: 0,
          bonusBalance: 0,
          deletionPending: true,
        }, { merge: true });
      } else if (user.exists) {
        tx.set(user.ref, { deletionPending: true }, { merge: true });
      }

      if (p.exists && providerTotalBalance > 0) {
        const finalReqRef = provider.collection('payout_requests').doc(`final_deletion_${uid}`);
        tx.set(finalReqRef, {
          id: finalReqRef.id,
          providerId: uid,
          amountPaise: providerTotalBalance,
          grossPaise: providerTotalBalance,
          belowMinimumFinal: providerTotalBalance < MIN_PAYOUT_PAISE,
          reason: 'account_deletion_final_payout',
          status: 'pending',
          createdAt: F.serverTimestamp(),
        });
        if (providerSummaryBalance > 0) {
          tx.set(db.doc(`providers/${uid}/wallet/summary`), {
            balance: 0,
            pendingPayout: F.increment(providerSummaryBalance),
            updatedAt: F.serverTimestamp(),
          }, { merge: true });
        }
        if (providerWalletBalance > 0) {
          tx.set(provider, { walletBalance: 0 }, { merge: true });
        }
      }

      if(p.exists)tx.set(provider,{deletionPending:true,isOnline:false,isAvailable:false},{merge:true});
      if(s.exists)tx.set(s.ref,{deletionPending:true,isOnline:false,isAvailable:false},{merge:true});
      tx.create(job,{status:'queued',role:p.exists?'provider':'seeker',requestedAt:F.serverTimestamp(),reason:String(request.data.reason||'').slice(0,500)});
    });
    return {accepted:true,status:'queued'};
  },
  async process(event) {
    const uid=event.params.uid,job=db.doc(`accountDeletionJobs/${uid}`);
    const jobSnap=await job.get();
    if(!jobSnap.exists || jobSnap.get('status')==='completed')return;
    await job.set({status:'processing',updatedAt:F.serverTimestamp()},{merge:true});
    try {await admin.auth().updateUser(uid,{disabled:true});await admin.auth().revokeRefreshTokens(uid);}catch(e){if(e.code!=='auth/user-not-found')throw e;}
    const provider=db.doc(`providers/${uid}`),archive=db.doc(`deleted_providers/${uid}`);
    const isProvider=jobSnap.get('role')!=='seeker' || (await provider.get()).exists;
    const bucket=admin.storage().bucket();
    if(isProvider){
      await archive.set({deletedAt:F.serverTimestamp(),retainUntil:T.fromMillis(Date.now()+8*365*86400000)},{merge:true});
      // Archive before removing anything. Retrying never replaces the archive with an empty record.
      for(const collection of ['transactions','payout_requests','wallet']) {
        let cursor;
        while(true){
          let q=provider.collection(collection).orderBy('__name__').limit(200);
          if(cursor)q=q.startAfter(cursor);
          const page=await q.get();if(page.empty)break;
          const batch=db.batch();
          for(const doc of page.docs){
            const {name,phone,phoneNumber,email,photo,upiId,accountNumber,ifsc,accountHolder,destination,panNumber,bankDetails,...financial}=doc.data();
            batch.set(archive.collection(collection).doc(doc.id),financial);
          }
          await batch.commit();cursor=page.docs.at(-1);
        }
      }
      // Scrub phone and name from sadhakAgreementAcceptances
      {
        let cursor;
        while(true){
          let q=db.collection('sadhakAgreementAcceptances').where('uid','==',uid).orderBy('__name__').limit(200);
          if(cursor)q=q.startAfter(cursor);
          const page=await q.get();if(page.empty)break;
          const batch=db.batch();
          for(const doc of page.docs){
            batch.update(doc.ref,{sadhakPhone:F.delete(),phone:F.delete(),phoneNumber:F.delete(),sadhakName:DELETED_LABEL});
          }
          await batch.commit();cursor=page.docs.at(-1);
        }
      }
      for(const coll of ['sessions','active_calls','questions','reviews','remedies','verification_requests','admin_alerts','scheduled_slots','waitlist']) {
        let cursor;
        while(true){
          let q=db.collection(coll).where('providerId','==',uid).orderBy('__name__').limit(200);
          if(cursor)q=q.startAfter(cursor);
          const page=await q.get();if(page.empty)break;
          const batch=db.batch();
          for(const doc of page.docs){
            if(['verification_requests','admin_alerts','waitlist'].includes(coll)){batch.delete(doc.ref);continue;}
            const changes={providerName:DELETED_LABEL};
            for(const k of ['providerPhone','providerEmail','phone','phoneNumber','email'])changes[k]=F.delete();
            if(coll==='questions'){
              for(const qk of ['questionText','text','question','answer','answerText','providerAnswer'])changes[qk]=F.delete();
              if(['pending','assigned'].includes(doc.get('status')))Object.assign(changes,{status:'rejected',rejectReason:'provider_deleted'});
            }
            if(coll==='scheduled_slots' && ['booked','confirmed','scheduled'].includes(doc.get('status')))Object.assign(changes,{status:'cancelled',cancelReason:'provider_deleted'});
            batch.update(doc.ref,changes);
          }
          await batch.commit();cursor=page.docs.at(-1);
        }
      }
      // Delete provider chats & messages
      {
        let cursor;
        while(true){
          let q=db.collection('chats').where('providerId','==',uid).orderBy('__name__').limit(100);
          if(cursor)q=q.startAfter(cursor);
          const page=await q.get();if(page.empty)break;
          for(const doc of page.docs){await db.recursiveDelete(doc.ref);}
          cursor=page.docs.at(-1);
        }
      }
      await Promise.all([
        bucket.deleteFiles({prefix:`providers/${uid}/`}),
        bucket.deleteFiles({prefix:`sadhaks/${uid}/`}),
        bucket.deleteFiles({prefix:`verification/${uid}/`}),
        bucket.deleteFiles({prefix:`payout_slips/${uid}/`}),
      ]);
      // Always purge private KYC/PII subcollection documents immediately regardless of pending payout status.
      for (const privDoc of ['contact', 'kyc', 'device']) {
        await db.recursiveDelete(provider.collection('private').doc(privDoc));
      }
      const pendingPayoutSnap = await provider.collection('payout_requests').where('status', '==', 'pending').get();
      if (pendingPayoutSnap.empty) {
        await db.recursiveDelete(provider);
        await db.recursiveDelete(db.doc(`payout_destinations/${uid}`));
      } else {
        // Store minimal non-PII tokenized payout ledger references for pending settlement, then purge provider doc PII.
        const settleBatch = db.batch();
        const uidToken = sha256(uid).slice(0, 24);
        for (const pDoc of pendingPayoutSnap.docs) {
          settleBatch.set(archive.collection('pending_payout_refs').doc(pDoc.id), {
            requestId: pDoc.id,
            providerToken: uidToken,
            amountPaise: Number(pDoc.get('amountPaise') || 0),
            grossPaise: Number(pDoc.get('grossPaise') || pDoc.get('amountPaise') || 0),
            status: 'pending',
            createdAt: pDoc.get('createdAt') || F.serverTimestamp(),
          }, { merge: true });
        }
        await settleBatch.commit();
        await provider.set({
          deletionPending: true,
          deleted: true,
          isOnline: false,
          isAvailable: false,
          name: DELETED_LABEL,
          displayName: DELETED_LABEL,
          phone: F.delete(),
          phoneNumber: F.delete(),
          email: F.delete(),
          photo: F.delete(),
          photoUrl: F.delete(),
          avatarUrl: F.delete(),
          upiId: F.delete(),
          panNumber: F.delete(),
          bankDetails: F.delete(),
          fcmToken: F.delete(),
        }, { merge: true });
      }
      await db.recursiveDelete(db.doc(`sadhaks/${uid}`));
    }
    // Delete chats & messages owned by seeker
    {
      let cursor;
      while(true){
        let q=db.collection('chats').where('seekerId','==',uid).orderBy('__name__').limit(100);
        if(cursor)q=q.startAfter(cursor);
        const page=await q.get();if(page.empty)break;
        for(const doc of page.docs){await db.recursiveDelete(doc.ref);}
        cursor=page.docs.at(-1);
      }
    }
    // Scrub callerName on active_calls for seeker
    {
      let cursor;
      while(true){
        let q=db.collection('active_calls').where('callerId','==',uid).orderBy('__name__').limit(200);
        if(cursor)q=q.startAfter(cursor);
        const page=await q.get();if(page.empty)break;
        const batch=db.batch();
        for(const doc of page.docs){
          batch.update(doc.ref,{callerName:DELETED_LABEL,phone:F.delete(),phoneNumber:F.delete()});
        }
        await batch.commit();cursor=page.docs.at(-1);
      }
    }
    // Scrub seeker-owned records and delete seeker personal profile, subcollections & storage files.
    for(const [coll,field] of [['sessions','seekerId'],['questions','userId'],['consultation_requests','userId'],['consultation_history','userId'],['public_dreams','userId'],['support_tickets','userId'],['scheduled_slots','seekerId'],['waitlist','userId'],['reviews','seekerId'],['reviews','userId'],['remedies','userId']]) {
      let cursor;
      while(true){
        let q=db.collection(coll).where(field,'==',uid).orderBy('__name__').limit(200);
        if(cursor)q=q.startAfter(cursor);
        const page=await q.get();if(page.empty)break;
        if(['public_dreams','support_tickets'].includes(coll)){
          for(const doc of page.docs){
            await db.recursiveDelete(doc.ref);
          }
          cursor=page.docs.at(-1);
          continue;
        }
        const batch=db.batch();
        for(const doc of page.docs){
          if(coll==='waitlist'){batch.delete(doc.ref);continue;}
          if(coll==='reviews'){
            batch.update(doc.ref,{userName:DELETED_LABEL,seekerName:DELETED_LABEL,authorName:DELETED_LABEL,phone:F.delete(),phoneNumber:F.delete(),email:F.delete()});
            continue;
          }
          if(coll==='remedies'){
            batch.update(doc.ref,{devoteeName:DELETED_LABEL,userName:DELETED_LABEL,phone:F.delete(),phoneNumber:F.delete(),email:F.delete()});
            continue;
          }
          const changes={userName:DELETED_LABEL,phone:F.delete(),phoneNumber:F.delete(),email:F.delete()};
          if(coll==='sessions'){
            changes.seekerName=DELETED_LABEL;
          }
          if(coll==='questions'){
            for(const qk of ['questionText','text','question','answer','answerText','providerAnswer'])changes[qk]=F.delete();
          }
          if(coll==='scheduled_slots'){
            changes.seekerName=DELETED_LABEL;
            if(['booked','confirmed','scheduled'].includes(doc.get('status')))Object.assign(changes,{status:'cancelled',cancelReason:'seeker_deleted'});
          }
          batch.update(doc.ref,changes);
        }
        await batch.commit();cursor=page.docs.at(-1);
      }
    }
    // Anonymise card_comments authored by this user (via private/author subdoc)
    {
      let cursor;
      while(true){
        let q=db.collectionGroup('private').where('authorUid','==',uid).limit(200);
        if(cursor)q=q.startAfter(cursor);
        const page=await q.get();if(page.empty)break;
        const batch=db.batch();
        for(const doc of page.docs){
          const parentRef=doc.ref.parent?.parent;
          if(parentRef && parentRef.parent?.id==='card_comments'){
            batch.update(parentRef,{userName:DELETED_LABEL});
          }
        }
        await batch.commit();cursor=page.docs.at(-1);
      }
    }
    await bucket.deleteFiles({prefix:`users/${uid}/`});
    await bucket.deleteFiles({prefix:`payout_slips/${uid}/`});
    await db.recursiveDelete(db.doc(`moderation_strikes/${uid}`));
    {
      let commentCursor = null;
      for (;;) {
        let cq = db.collectionGroup('comments').where('userId', '==', uid).limit(200);
        if (commentCursor) cq = cq.startAfter(commentCursor);
        const cPage = await cq.get();
        if (cPage.empty) break;
        const cBatch = db.batch();
        for (const cDoc of cPage.docs) {
          cBatch.update(cDoc.ref, {
            authorName: DELETED_LABEL,
            authorAvatarId: '',
            authorPhotoUrl: '',
            providerId: F.delete(),
          });
        }
        await cBatch.commit();
        commentCursor = cPage.docs.at(-1);
      }
    }
    const user=db.doc(`users/${uid}`);
    if(isProvider){
      for(const sub of ['dreams','favorites','history','blocked']){
        await db.recursiveDelete(user.collection(sub));
      }
      if((await user.get()).exists)await user.set({name:DELETED_LABEL,phone:F.delete(),email:F.delete(),fcmToken:F.delete(),fcmTokens:F.delete(),birthDate:F.delete(),birthTime:F.delete(),birthPlace:F.delete(),gotra:F.delete(),deletionPending:true},{merge:true});
    }else{
      await db.recursiveDelete(user);
    }
    try{await admin.auth().deleteUser(uid);}catch(e){if(e.code!=='auth/user-not-found')throw e;}
    await job.set({status:'completed',completedAt:F.serverTimestamp()},{merge:true});
    await db.doc(`account_deletions/${uid}`).set({uid,status:'completed',deletedAt:F.serverTimestamp()});
  }
});
