'use strict';
const crypto = require('crypto');
const {eligibleProvider, settlementBreakdown} = require('./session-policy');
function hashPhone(phone) {
  const normalized = String(phone || '').replace(/\s+/g, '').trim();
  return crypto.createHash('sha256').update(normalized).digest('hex');
}
// Dependency injection keeps transaction behavior testable without production credentials.
module.exports = function sessions({db, FieldValue:F, Timestamp:T, HttpsError:E, config, id, uid, channel}) {
  const stamp = () => F.serverTimestamp();
  const ms = v => v?.toMillis?.() || Number(v) || 0;
  const lock = u => db.doc(`sessionLocks/${u}`);
  const ledger = (u,s,k) => db.doc(`walletLedger/${u}_session_${s}_${k}`);
  const types = ['DREAM_CHAT','DREAM_CALL','CHAT_PER_MIN','CALL_PER_MIN','SESSION_30'];
  const EIGHT_YEARS_MS = 8 * 365 * 86400000;
  async function start(request) {
    const seekerId = uid(request), d = request.data || {}, type = d.type;
    if (!types.includes(type)) throw new E('invalid-argument','Invalid session type.');
    const providerId = id(d.providerId,'providerId');
    if (providerId === seekerId) throw new E('invalid-argument','Cannot consult yourself.');
    const key = id(d.idempotencyKey,'idempotencyKey');
    const sessionId = crypto.createHash('sha256').update(`${seekerId}:${key}`).digest('hex');
    const ref = db.doc(`sessions/${sessionId}`), userRef = db.doc(`users/${seekerId}`);
    const phone = request.auth.token.phone_number;
    const trial = typeof phone === 'string' && phone.trim() ? db.doc(`freeTrialClaims/${hashPhone(phone)}`) : null;
    const c = await config();
    return db.runTransaction(async tx => {
      const [existing, user, provider, a, b, trialSnap] = await Promise.all([
        tx.get(ref), tx.get(userRef), tx.get(db.doc(`providers/${providerId}`)),
        tx.get(lock(seekerId)), tx.get(lock(providerId)), trial ? tx.get(trial) : null
      ]);
      if (existing.exists) {
        const s=existing.data();
        if (s.providerId !== providerId || s.type !== type) throw new E('invalid-argument','Request key was already used.');
        return response(s);
      }
      const p=provider.data(), u=user.data() || {};
      if (!eligibleProvider(p)) throw new E('failed-precondition','Provider is not approved and available.');
      if (p.acceptedAgreementVersion !== (c.agreementVersion || '2.0')) throw new E('failed-precondition','Provider agreement is pending.');
      if (u.blocked || u.disabled || u.deletionPending || u.suspended || u.isSuspended || String(u.status || '').trim().toLowerCase() === 'suspended' || String(u.accountStatus || '').trim().toLowerCase() === 'suspended') throw new E('permission-denied','Account unavailable.');
      if (a.exists || b.exists) throw new E('failed-precondition','A participant already has a pending or active session.');
      const walletBal = Number.isSafeInteger(u.walletBalance) ? Math.max(0, u.walletBalance) : 0;
      const bonusBal = Number.isSafeInteger(u.bonusBalance) ? Math.max(0, u.bonusBalance) : 0;
      const balance = walletBal + bonusBal;
      const isFreeTrial = type === 'DREAM_CHAT' && !!trial && !trialSnap.exists;
      let amountPaise = 0, pricePerMinPaise = 0, durationMinutes = 5, reservedPaise = 0;
      if (type === 'SESSION_30') {
        if (!Number.isInteger(p.sessionPrice30Min) || p.sessionPrice30Min < 199 || p.sessionPrice30Min > 2999) {
          throw new E('failed-precondition', 'Invalid session rate.');
        }
        amountPaise = p.sessionPrice30Min * 100;
        durationMinutes = 30;
        reservedPaise = amountPaise;
      } else {
        const isChatType = type === 'CHAT_PER_MIN' || type === 'DREAM_CHAT';
        const rate = isChatType ? p.chatPricePerMin : p.callPricePerMin;
        if (!Number.isInteger(rate) || rate < 5 || rate > 100) {
          throw new E('failed-precondition', 'Invalid minute rate.');
        }
        pricePerMinPaise = rate * 100;
        if (isFreeTrial) {
          const extraPaidMinutes = Math.min(60, Math.floor(balance / pricePerMinPaise));
          durationMinutes = 5 + extraPaidMinutes;
          reservedPaise = extraPaidMinutes * pricePerMinPaise;
        } else {
          durationMinutes = Math.min(60, Math.floor(balance / pricePerMinPaise));
          if (durationMinutes < 1) throw new E('failed-precondition', 'Insufficient balance.');
          reservedPaise = durationMinutes * pricePerMinPaise;
        }
      }
      if (balance < reservedPaise) throw new E('failed-precondition', 'Insufficient balance.');
      const bonusReservedPaise = Math.min(bonusBal, reservedPaise);
      const paidReservedPaise = Math.max(0, reservedPaise - bonusReservedPaise);
      const now=Date.now(), acceptBy=T.fromMillis(now+120000);
      const questionText=typeof d.questionText==='string' ? d.questionText.trim().slice(0,4000) : '';
      const userName = String(u.userName || u.name || 'Devotee');
      const firstName = userName.trim().split(' ')[0].slice(0, 50) || 'Devotee';
      const s={sessionId,seekerId,providerId,sadhakId:providerId,participants:[seekerId,providerId],type,status:'pending',
        isFreeTrial,amountPaise,pricePerMinPaise,reservedPaise,bonusReservedPaise,paidReservedPaise,durationMinutes,sharePercent:Number.isInteger(c.sadhakSharePercent) && c.sadhakSharePercent>=0 && c.sadhakSharePercent<=100 ? c.sadhakSharePercent : 50,
        createdAt:stamp(),lastHeartbeatAt:stamp(),acceptBy,endsAt:acceptBy,settleAfter:acceptBy,settled:false,
        providerAccepted:false,channel:channel(sessionId),chatId:sessionId,
        seekerName: firstName, providerName:String(p.name || p.displayName || 'Provider').slice(0,100), questionText,
        ...(questionText ? {initialMessageSent:true,seekerParticipated:true} : {})};
      if (isFreeTrial) {s.trialClaimPath=trial.path;tx.create(trial,{uidHash:crypto.createHash('sha256').update(seekerId).digest('hex'),sessionId,providerId,claimedAt:stamp()});}
      tx.set(ref,s);
      for (const participant of [seekerId,providerId]) tx.create(lock(participant),{sessionId,createdAt:stamp()});
      if (reservedPaise>0) {
        const userPatch = {reservedBalance:F.increment(reservedPaise)};
        if (paidReservedPaise > 0) userPatch.walletBalance = F.increment(-paidReservedPaise);
        if (bonusReservedPaise > 0) {
          userPatch.bonusBalance = F.increment(-bonusReservedPaise);
          userPatch.bonusReservedBalance = F.increment(bonusReservedPaise);
        }
        tx.set(userRef,userPatch,{merge:true});
        tx.create(ledger(seekerId,sessionId,'hold'),{uid:seekerId,sessionId,amountPaise:-reservedPaise,paidAmountPaise:-paidReservedPaise,bonusAmountPaise:-bonusReservedPaise,type:'session_hold',purpose:'session_hold',ref:`session_${sessionId}_hold`,createdAt:stamp()});
      }
      const chatDoc={sessionId,chatId:sessionId,seekerId,providerId,sadhakId:providerId,participants:s.participants,
        seekerName:s.seekerName,providerName:s.providerName,sadhakName:s.providerName,type,status:'pending',createdAt:stamp(),
        expireAt:T.fromMillis(now+365*86400000),
        ...(questionText ? {lastMessage:questionText,lastMessageAt:stamp(),lastSenderId:seekerId,updatedAt:stamp(),initialMessageSent:true} : {})};
      tx.create(db.doc(`chats/${sessionId}`),chatDoc);
      if (questionText) {
        tx.create(db.doc(`chats/${sessionId}/messages/initial`),{id:'initial',senderId:seekerId,senderName:s.seekerName,
          text:questionText,isFromUser:true,fromUser:true,timestamp:now,createdAt:stamp(),expireAt:T.fromMillis(now+365*86400000)});
      }
      if (['DREAM_CALL','CALL_PER_MIN','SESSION_30'].includes(type)) tx.create(db.doc(`active_calls/${sessionId}`),{
        sessionId,callId:sessionId,callerId:seekerId,callerName:s.seekerName,providerId,status:'ringing',
        consultationType:type,channelName:s.channel,createdAt:stamp(),timestamp:stamp()});
      if (questionText) tx.create(db.doc(`questions/${sessionId}`),{sessionId,userId:seekerId,userName:s.seekerName,
        providerId,questionText,status:'pending',type:'dream',category:'Dream',createdAt:stamp()});
      return response(s);
    });
  }
  function response(s) {return {sessionId:s.sessionId,status:s.status,endsAt:ms(s.endsAt),amountPaise:s.amountPaise,
    pricePerMinPaise:s.pricePerMinPaise,isFreeTrial:s.isFreeTrial,type:s.type};}
  async function accept(request) {
    const providerId=uid(request), sessionId=id(request.data?.sessionId,'sessionId'), ref=db.doc(`sessions/${sessionId}`);
    const c=await config();
    return db.runTransaction(async tx=>{
      const [snap,provider]=await Promise.all([tx.get(ref),tx.get(db.doc(`providers/${providerId}`))]);
      if (!snap.exists) throw new E('not-found','Session not found.');
      const s=snap.data(),p=provider.data();
      if (s.providerId!==providerId) throw new E('permission-denied','Only the assigned provider may accept.');
      if (!eligibleProvider(p) || p.acceptedAgreementVersion!==(c.agreementVersion||'2.0')) throw new E('failed-precondition','Provider unavailable or agreement pending.');
      if (s.settled || ms(s.endsAt)<=Date.now()) throw new E('failed-precondition','Session expired or settled.');
      if (['active','accepted'].includes(s.status) && s.providerAccepted) {
        tx.set(db.doc(`chats/${sessionId}`),{status:'active',updatedAt:stamp()},{merge:true});
        return response(s);
      }
      if (s.status!=='pending' || ms(s.acceptBy)<=Date.now()) throw new E('failed-precondition','Session is no longer awaiting acceptance.');
      if(['DREAM_CALL','CALL_PER_MIN','SESSION_30'].includes(s.type)) {
        const graceUntil=T.fromMillis(Date.now()+120000);
        tx.update(ref,{status:'accepted',providerAccepted:true,acceptedAt:stamp(),lastHeartbeatAt:stamp(),endsAt:graceUntil,settleAfter:graceUntil});
        tx.set(db.doc(`chats/${sessionId}`),{status:'active',updatedAt:stamp()},{merge:true});
        return {...response(s),status:'accepted',endsAt:ms(graceUntil)};
      }
      const nowMs=Date.now(), endsAt=T.fromMillis(nowMs+s.durationMinutes*60000), warnAt=T.fromMillis(nowMs+Math.max(0,(s.durationMinutes-1))*60000);
      tx.update(ref,{status:'active',providerAccepted:true,acceptedAt:stamp(),startedAt:stamp(),lastHeartbeatAt:stamp(),endsAt,warnAt,settleAfter:endsAt});
      tx.set(db.doc(`chats/${sessionId}`),{status:'active',updatedAt:stamp()},{merge:true});
      return {...response(s),status:'active',endsAt:ms(endsAt),warnAt:ms(warnAt)};
    });
  }
  async function sendInitialMessage(request) {
    const seekerId=uid(request), d=request.data||{}, sessionId=id(d.sessionId,'sessionId');
    const text=typeof d.text==='string' ? d.text.trim() : '';
    if (!text || text.length>4000) throw new E('invalid-argument','Message text must be 1 to 4000 characters.');
    const ref=db.doc(`sessions/${sessionId}`), chatRef=db.doc(`chats/${sessionId}`), msgRef=db.doc(`chats/${sessionId}/messages/initial`);
    return db.runTransaction(async tx=>{
      const [snap,chatSnap,msgSnap]=await Promise.all([tx.get(ref),tx.get(chatRef),tx.get(msgRef)]);
      if (!snap.exists) throw new E('not-found','Session not found.');
      const s=snap.data();
      if (s.seekerId!==seekerId) throw new E('permission-denied','Only the session seeker may send the initial message.');
      const now=Date.now();
      if (s.settled || s.status!=='pending' || ms(s.acceptBy)<=now) throw new E('failed-precondition','Session is not awaiting initial message.');
      if (s.initialMessageSent || chatSnap.get('initialMessageSent') || msgSnap.exists) throw new E('already-exists','Initial message already sent while session is pending.');
      const senderName=typeof d.senderName==='string' && d.senderName.trim() ? d.senderName.trim().slice(0,50) : (s.seekerName || 'Devotee');
      const expireAt=T.fromMillis(now+365*86400000);
      tx.create(msgRef,{id:'initial',senderId:seekerId,senderName,text,isFromUser:true,fromUser:true,timestamp:now,createdAt:stamp(),expireAt});
      tx.set(chatRef,{lastMessage:text,lastMessageAt:stamp(),lastSenderId:seekerId,updatedAt:stamp(),initialMessageSent:true},{merge:true});
      tx.update(ref,{initialMessageSent:true,seekerParticipated:true,questionText:s.questionText||text});
      return {success:true,sessionId,messageId:'initial'};
    });
  }
  async function heartbeat(request) {
    const participant = uid(request);
    const sessionId = id(request.data?.sessionId, 'sessionId');
    const ref = db.doc(`sessions/${sessionId}`);
    return db.runTransaction(async tx => {
      const snap = await tx.get(ref);
      if (!snap.exists) throw new E('not-found', 'Session not found.');
      const s = snap.data();
      if (!s || !Array.isArray(s.participants) || !s.participants.includes(participant)) {
        throw new E('permission-denied', 'Not a participant.');
      }
      if (s.settled || !['accepted', 'active'].includes(s.status)) {
        return { ok: false, status: s.status, settled: !!s.settled };
      }
      tx.update(ref, { lastHeartbeatAt: stamp() });
      return { ok: true, sessionId };
    });
  }
  async function settle(sessionId, endedBy, overrideEndMs) {
    const ref=db.doc(`sessions/${sessionId}`);
    return db.runTransaction(async tx=>{
      const snap=await tx.get(ref);
      if (!snap.exists) return {skipped:true};
      const s=snap.data();
      if(s.settled) return {alreadySettled:true};
      // Old sessions are settled by the preserved migration-compatible implementation.
      if(!Number.isSafeInteger(s.reservedPaise)) throw new E('failed-precondition','Legacy session requires legacy settlement.');
      const aRef=lock(s.seekerId),bRef=lock(s.providerId),pTx=db.doc(`providers/${s.providerId}/transactions/session_${sessionId}`);
      const [a,b,prior,question,call,claim]=await Promise.all([tx.get(aRef),tx.get(bRef),tx.get(pTx),tx.get(db.doc(`questions/${sessionId}`)),
        tx.get(db.doc(`active_calls/${sessionId}`)),s.trialClaimPath?tx.get(db.doc(s.trialClaimPath)):null]);
      const r=settlementBreakdown(s,Date.now(),overrideEndMs);
      if (s.reservedPaise>0) {
        const userPatch = {reservedBalance:F.increment(-s.reservedPaise)};
        if (r.paidRefund > 0) userPatch.walletBalance = F.increment(r.paidRefund);
        if (r.bonusHeld > 0) {
          userPatch.bonusReservedBalance = F.increment(-r.bonusHeld);
          if (r.bonusRefund > 0) userPatch.bonusBalance = F.increment(r.bonusRefund);
        }
        tx.set(db.doc(`users/${s.seekerId}`),userPatch,{merge:true});
      }
      if(r.refund>0) tx.create(ledger(s.seekerId,sessionId,'release'),{uid:s.seekerId,sessionId,amountPaise:r.refund,paidAmountPaise:r.paidRefund,bonusAmountPaise:r.bonusRefund,type:'refund',purpose:'session_hold_release',ref:`session_${sessionId}_release`,createdAt:stamp()});
      if(!prior.exists && r.payout>0) {
        tx.create(pTx,{id:pTx.id,type:'session_earning',sessionId,seekerId:s.seekerId,amountPaise:r.payout,grossPaise:r.paidCharged,bonusExcludedPaise:r.bonusCharged,status:'completed',timestamp:stamp()});
        tx.set(db.doc(`providers/${s.providerId}/wallet/summary`),{balance:F.increment(r.payout),totalEarnings:F.increment(r.payout),updatedAt:stamp()},{merge:true});
      }
      if(a.get('sessionId')===sessionId)tx.delete(aRef);
      if(b.get('sessionId')===sessionId)tx.delete(bRef);
      if(!s.providerAccepted && claim?.get('sessionId')===sessionId)tx.delete(claim.ref);
      const status=s.providerAccepted?'ended':'cancelled_noshow';
      const sadhakShare = r.payout;
      const platformFee = Math.max(0, r.charged - r.payout);
      const nowMs = Date.now();
      const effectiveEnd = (Number.isFinite(overrideEndMs) && overrideEndMs > 0) ? Math.min(nowMs, overrideEndMs) : nowMs;
      const settledEndsAt = ms(s.endsAt) > effectiveEnd ? T.fromMillis(effectiveEnd) : s.endsAt;
      tx.update(ref,{status,settled:true,settledAt:stamp(),endedAt:stamp(),endedBy:endedBy||'system',endsAt:settledEndsAt,
        settleAfter:F.delete(),amountPaise:r.charged,paidAmountPaise:r.paidCharged,bonusUsedPaise:r.bonusCharged,
        refundedPaise:r.refund,sadhakPayoutPaise:sadhakShare,sadhakShare,platformSharePaise:platformFee,platformFee,
        durationMinutes:r.minutes,expireAt:T.fromMillis(nowMs+EIGHT_YEARS_MS)});
      tx.set(db.doc(`chats/${sessionId}`),{status,expireAt:T.fromMillis(nowMs+365*86400000)},{merge:true});
      if(question.exists)tx.update(question.ref,{settled:true,settlementStatus:'paid_via_session',...(s.providerAccepted?{}:{status:'rejected',rejectReason:'no_show'})});
      if(call.exists)tx.update(call.ref,{status:'ENDED',endedAt:stamp()});
      return {settled:true,amountPaise:r.charged,sadhakPayoutPaise:sadhakShare,sadhakShare,platformFee,refundedPaise:r.refund};
    });
  }
  async function confirm(request) {
    const participant=uid(request),sessionId=id(request.data?.sessionId,'sessionId'),ref=db.doc(`sessions/${sessionId}`);
    return db.runTransaction(async tx=>{
      const snap=await tx.get(ref);
      if(!snap.exists)throw new E('not-found','Session not found.');
      const s=snap.data();
      if(!s || !Array.isArray(s.participants) || !s.participants.includes(participant))throw new E('permission-denied','Not a participant.');
      if(s.settled || !['pending','accepted','active'].includes(s.status) || ms(s.endsAt)<=Date.now())throw new E('failed-precondition','Session is closed.');
      const field=participant===s.providerId?'providerJoined':'seekerJoined';
      const changes={[field]:true,lastHeartbeatAt:stamp()};
      const bothJoined=(s.providerJoined || field==='providerJoined') && (s.seekerJoined || field==='seekerJoined');
      const nowMs=Date.now();
      const acceptedAtMs=ms(s.acceptedAt);
      const past30sCap=acceptedAtMs>0 && nowMs>=acceptedAtMs+30000;
      if(s.providerAccepted && !s.startedAt && (bothJoined || past30sCap)) {
        const effectiveStartMs=acceptedAtMs>0?Math.min(nowMs,acceptedAtMs+30000):nowMs;
        const endsAt=T.fromMillis(effectiveStartMs+s.durationMinutes*60000), warnAt=T.fromMillis(effectiveStartMs+Math.max(0,(s.durationMinutes-1))*60000);
        Object.assign(changes,{status:'active',startedAt:T.fromMillis(effectiveStartMs),endsAt,warnAt,settleAfter:endsAt});
        tx.set(db.doc(`chats/${sessionId}`),{status:'active',updatedAt:stamp()},{merge:true});
      }
      tx.update(ref,changes);return {success:true};
    });
  }
  return {start,accept,sendInitialMessage,heartbeat,settle,confirm,hashPhone};
};
