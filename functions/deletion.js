'use strict';
module.exports=({db,admin,FieldValue:F,Timestamp:T,HttpsError:E,requireUid})=>({
  async request(request) {
    const uid=requireUid(request),authTime=request.auth.token.auth_time;
    if(request.data?.confirm!=='DELETE')throw new E('invalid-argument','Type DELETE to confirm.');
    if(!Number.isFinite(authTime) || authTime>Date.now()/1000+30 || Date.now()/1000-authTime>300)throw new E('failed-precondition','Verify your phone again before deleting.');
    const job=db.doc(`accountDeletionJobs/${uid}`),provider=db.doc(`providers/${uid}`);
    await db.runTransaction(async tx=>{
      const [j,p,s,w,lock,user]=await Promise.all([tx.get(job),tx.get(provider),tx.get(db.doc(`sadhaks/${uid}`)),tx.get(db.doc(`providers/${uid}/wallet/summary`)),tx.get(db.doc(`sessionLocks/${uid}`)),tx.get(db.doc(`users/${uid}`))]);
      if(j.exists)return;
      if(!p.exists && !user.exists)throw new E('permission-denied','Account profile required.');
      if(lock.exists)throw new E('failed-precondition','Finish your pending or active session first.');
      const hasProviderWalletBalance = p.exists && Number(p.get('walletBalance')||0)!==0;
      const hasSeekerWalletBalance = user.exists && (Number(user.get('walletBalance')||0)!==0 || Number(user.get('reservedBalance')||0)!==0);
      const hasProviderSummaryBalance = ['balance','pendingPayout','pendingBalance','heldBalancePaise','arrearsPaise'].some(k=>Number(w.get(k)||0)!==0);
      if(hasProviderSummaryBalance || hasProviderWalletBalance || hasSeekerWalletBalance)throw new E('failed-precondition','Settle wallet balances and payouts first.');
      const pending=p.exists?await tx.get(provider.collection('payout_requests').where('status','==','pending').limit(1)):{empty:true};
      const [providerSessions, seekerSessions]=await Promise.all([
        p.exists?tx.get(db.collection('sessions').where('providerId','==',uid).where('status','in',['pending','active','accepted']).limit(1)):Promise.resolve({empty:true}),
        tx.get(db.collection('sessions').where('seekerId','==',uid).where('status','in',['pending','active','accepted']).limit(1)),
      ]);
      if(!pending.empty || !providerSessions.empty || !seekerSessions.empty)throw new E('failed-precondition','Finish pending sessions and payouts.');
      if(p.exists)tx.set(provider,{deletionPending:true,isOnline:false,isAvailable:false},{merge:true});
      if(s.exists)tx.set(s.ref,{deletionPending:true,isOnline:false,isAvailable:false},{merge:true});
      if(user.exists)tx.set(user.ref,{deletionPending:true},{merge:true});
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
      for(const coll of ['sessions','active_calls','questions','reviews','remedies','verification_requests','admin_alerts','scheduled_slots','waitlist']) {
        let cursor;
        while(true){
          let q=db.collection(coll).where('providerId','==',uid).orderBy('__name__').limit(200);
          if(cursor)q=q.startAfter(cursor);
          const page=await q.get();if(page.empty)break;
          const batch=db.batch();
          for(const doc of page.docs){
            if(['verification_requests','admin_alerts','waitlist'].includes(coll)){batch.delete(doc.ref);continue;}
            const changes={providerName:'Deleted account'};
            for(const k of ['providerPhone','providerEmail','phone','phoneNumber','email'])changes[k]=F.delete();
            if(coll==='questions' && ['pending','assigned'].includes(doc.get('status')))Object.assign(changes,{status:'rejected',rejectReason:'provider_deleted'});
            if(coll==='scheduled_slots' && ['booked','confirmed','scheduled'].includes(doc.get('status')))Object.assign(changes,{status:'cancelled',cancelReason:'provider_deleted'});
            batch.update(doc.ref,changes);
          }
          await batch.commit();cursor=page.docs.at(-1);
        }
      }
      const bucket=admin.storage().bucket();
      await Promise.all([
        bucket.deleteFiles({prefix:`providers/${uid}/`}),
        bucket.deleteFiles({prefix:`sadhaks/${uid}/`}),
        bucket.deleteFiles({prefix:`verification/${uid}/`}),
      ]);
      await db.recursiveDelete(provider);
      await db.recursiveDelete(db.doc(`sadhaks/${uid}`));
      await db.recursiveDelete(db.doc(`payout_destinations/${uid}`));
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
            batch.update(doc.ref,{userName:'Deleted account',seekerName:'Deleted account',authorName:'Deleted account',phone:F.delete(),phoneNumber:F.delete(),email:F.delete()});
            continue;
          }
          if(coll==='remedies'){
            batch.update(doc.ref,{devoteeName:'Deleted account',userName:'Deleted account',phone:F.delete(),phoneNumber:F.delete(),email:F.delete()});
            continue;
          }
          const changes={userName:'Deleted account',phone:F.delete(),phoneNumber:F.delete(),email:F.delete()};
          if(coll==='sessions'){
            changes.seekerName='Deleted account';
          }
          if(coll==='scheduled_slots'){
            changes.seekerName='Deleted account';
            if(['booked','confirmed','scheduled'].includes(doc.get('status')))Object.assign(changes,{status:'cancelled',cancelReason:'seeker_deleted'});
          }
          batch.update(doc.ref,changes);
        }
        await batch.commit();cursor=page.docs.at(-1);
      }
    }
    await admin.storage().bucket().deleteFiles({prefix:`users/${uid}/`});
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
            authorName: 'Deleted account',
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
      if((await user.get()).exists)await user.set({name:'Deleted account',phone:F.delete(),email:F.delete(),fcmToken:F.delete(),fcmTokens:F.delete(),birthDate:F.delete(),birthTime:F.delete(),birthPlace:F.delete(),gotra:F.delete(),deletionPending:true},{merge:true});
    }else{
      await db.recursiveDelete(user);
    }
    try{await admin.auth().deleteUser(uid);}catch(e){if(e.code!=='auth/user-not-found')throw e;}
    await job.set({status:'completed',completedAt:F.serverTimestamp()},{merge:true});
    await db.doc(`account_deletions/${uid}`).set({uid,status:'completed',deletedAt:F.serverTimestamp()});
  }
});
