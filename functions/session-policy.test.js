const {test}=require('node:test');const assert=require('node:assert/strict');
const {settlement,eligibleProvider,validRates}=require('./session-policy');

const base={type:'CHAT_PER_MIN',reservedPaise:5000,pricePerMinPaise:1000,amountPaise:0,providerAccepted:true,startedAt:100000,endsAt:400000};

test('no-show returns every reserved paise and earns nothing',()=>assert.deepEqual(settlement({...base,providerAccepted:false,startedAt:null},200000),{charged:0,refund:5000,minutes:0,payout:0}));

test('per-minute billing rounds up and refunds unused balance',()=>assert.deepEqual(settlement(base,161000),{charged:2000,refund:3000,minutes:2,payout:1000}));

test('validRates limits 5 to 100 whole rupees', ()=>{
  assert.equal(validRates(4), false);
  assert.equal(validRates(5), true);
  assert.equal(validRates(50), true);
  assert.equal(validRates(100), true);
  assert.equal(validRates(101), false);
  assert.equal(validRates(10.5), false);
});

test('free 5 min then paid with 50rs subsidy', ()=>{
  const trial={...base,isFreeTrial:true,reservedPaise:10000,startedAt:100000,endsAt:100000+900000,seekerParticipated:true,providerParticipated:true};
  // 6 minutes elapsed: first 5 mins free (subsidy 5000 paise = 50rs), 1 paid minute (1000 paise). Total charged 1000, payout = 5000 + 500 = 5500.
  const res = settlement(trial, 100000 + 360000);
  assert.equal(res.minutes, 6);
  assert.equal(res.charged, 1000);
  assert.equal(res.payout, 5500);
  // Missing explicit seekerParticipated === true or providerParticipated === true gets 0 subsidy
  assert.equal(settlement({...trial, providerParticipated: undefined}, 100000 + 240000).payout, 0);
  assert.equal(settlement({...trial, seekerParticipated: undefined}, 100000 + 240000).payout, 0);
  // Settlement clamps elapsed time to endsAt
  assert.equal(settlement({...base, startedAt: 100000, endsAt: 400000}, 900000).minutes, 5);
});

test('pending call connection has no charge even after provider accepts',()=>assert.equal(settlement({...base,startedAt:null},200000).charged,0));

test('provider must be approved verified online and not deleting or suspended',()=>{
 const p={status:'APPROVED',isVerified:true,isOnline:true};assert.equal(eligibleProvider(p),true);
 for(const change of [{status:'PENDING'},{isVerified:false},{isOnline:false},{isAvailable:false},{blocked:true},{disabled:true},{deletionPending:true},{suspended:true},{isSuspended:true},{accountStatus:'suspended'}])assert.equal(eligibleProvider({...p,...change}),false);
});

test('sendInitialMessage enforces seeker-only, non-expired pending state, and first-message-only', async () => {
  const store = new Map();
  const makeSnap = (path) => {
    const val = store.get(path);
    return {
      exists: val !== undefined,
      data: () => (val ? { ...val } : undefined),
      get: (k) => (val ? val[k] : undefined),
      ref: { path }
    };
  };
  const db = {
    doc: (path) => ({ path }),
    runTransaction: async (fn) => {
      const tx = {
        get: async (ref) => makeSnap(ref.path),
        create: (ref, data) => {
          if (store.has(ref.path)) throw new Error(`Already exists: ${ref.path}`);
          store.set(ref.path, { ...data });
        },
        set: (ref, data, opts) => {
          const prev = opts?.merge ? (store.get(ref.path) || {}) : {};
          store.set(ref.path, { ...prev, ...data });
        },
        update: (ref, data) => {
          const prev = store.get(ref.path) || {};
          store.set(ref.path, { ...prev, ...data });
        },
        delete: (ref) => store.delete(ref.path),
      };
      return fn(tx);
    }
  };
  class HttpsError extends Error {
    constructor(code, message) { super(message); this.code = code; }
  }
  const sessions = require('./sessions')({
    db,
    FieldValue: { serverTimestamp: () => 'SERVER_TS', increment: (n) => n, delete: () => undefined },
    Timestamp: { fromMillis: (ms) => ({ toMillis: () => ms }), now: () => ({ toMillis: () => Date.now() }) },
    HttpsError,
    config: async () => ({ agreementVersion: '2.0', sadhakSharePercent: 50 }),
    id: (v, name) => { if (!v) throw new HttpsError('invalid-argument', name); return v; },
    uid: (r) => { if (!r?.auth?.uid) throw new HttpsError('unauthenticated', 'auth'); return r.auth.uid; },
    channel: (id) => `devbhasha_${id}`
  });

  store.set('users/seeker1', { name: 'Aarav', walletBalance: 50000 });
  store.set('providers/prov1', {
    name: 'Acharya',
    status: 'APPROVED',
    isVerified: true,
    isOnline: true,
    isAvailable: true,
    acceptedAgreementVersion: '2.0',
    chatPricePerMin: 20,
    callPricePerMin: 30
  });

  const started = await sessions.start({
    auth: { uid: 'seeker1', token: {} },
    data: { type: 'CHAT_PER_MIN', providerId: 'prov1', idempotencyKey: 'key_init_1' }
  });
  assert.equal(started.status, 'pending');
  assert.equal(store.get(`chats/${started.sessionId}`).sadhakId, 'prov1');
  assert.equal(store.get(`chats/${started.sessionId}`).status, 'pending');

  // Non-seeker (provider or outsider) cannot send initial pending message
  await assert.rejects(
    sessions.sendInitialMessage({ auth: { uid: 'prov1' }, data: { sessionId: started.sessionId, text: 'Hello' } }),
    { code: 'permission-denied' }
  );

  // First initial message from seeker succeeds
  const msgRes = await sessions.sendInitialMessage({
    auth: { uid: 'seeker1' },
    data: { sessionId: started.sessionId, text: 'Pranam Guruji' }
  });
  assert.equal(msgRes.success, true);
  assert.equal(msgRes.messageId, 'initial');
  assert.equal(store.get(`chats/${started.sessionId}/messages/initial`).text, 'Pranam Guruji');
  assert.equal(store.get(`chats/${started.sessionId}`).lastMessage, 'Pranam Guruji');
  assert.equal(store.get(`sessions/${started.sessionId}`).initialMessageSent, true);

  // Second pending message from seeker is rejected (first-message-only while pending)
  await assert.rejects(
    sessions.sendInitialMessage({ auth: { uid: 'seeker1' }, data: { sessionId: started.sessionId, text: 'Second pending msg' } }),
    { code: 'already-exists' }
  );

  // Accepting the session activates both session and chat consistently with lowercase canonical status
  const accepted = await sessions.accept({
    auth: { uid: 'prov1' },
    data: { sessionId: started.sessionId }
  });
  assert.equal(accepted.status, 'active');
  assert.equal(store.get(`sessions/${started.sessionId}`).status, 'active');
  assert.equal(store.get(`chats/${started.sessionId}`).status, 'active');

  // Expired pending session rejects initial message
  store.set('sessions/s_expired', {
    sessionId: 's_expired',
    seekerId: 'seeker1',
    providerId: 'prov1',
    status: 'pending',
    settled: false,
    acceptBy: { toMillis: () => Date.now() - 1000 }
  });
  store.set('chats/s_expired', { sessionId: 's_expired', seekerId: 'seeker1', sadhakId: 'prov1', status: 'pending' });
  await assert.rejects(
    sessions.sendInitialMessage({ auth: { uid: 'seeker1' }, data: { sessionId: 's_expired', text: 'Too late' } }),
    { code: 'failed-precondition' }
  );
});

test('validRates validates chat/call (5-100) and sessionPrice30Min (199-2999)', () => {
  assert.equal(validRates({ chatPricePerMin: 5, callPricePerMin: 100, sessionPrice30Min: 199 }), true);
  assert.equal(validRates({ chatPricePerMin: 50, callPricePerMin: 50, sessionPrice30Min: 2999 }), true);
  assert.equal(validRates({ chatPricePerMin: 4, callPricePerMin: 50, sessionPrice30Min: 500 }), false);
  assert.equal(validRates({ chatPricePerMin: 50, callPricePerMin: 101, sessionPrice30Min: 500 }), false);
  assert.equal(validRates({ chatPricePerMin: 50, callPricePerMin: 50, sessionPrice30Min: 198 }), false);
  assert.equal(validRates({ chatPricePerMin: 50, callPricePerMin: 50, sessionPrice30Min: 3000 }), false);
  assert.equal(validRates({ sessionPrice30Min: 499.5 }), false);
});

test('index.js contracts: single acceptSadhakAgreement with accepted:true, strict submitSadhakKyc, validRates, and complaintProcessed==false', () => {
  const fs = require('node:fs');
  const path = require('node:path');
  const indexSrc = fs.readFileSync(path.join(__dirname, 'index.js'), 'utf8');
  const indexesJson = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'firestore.indexes.json'), 'utf8'));

  const agreementMatches = indexSrc.match(/exports\.acceptSadhakAgreement\s*=/g) || [];
  assert.equal(agreementMatches.length, 1);
  assert.match(indexSrc, /accepted:\s*true/);
  assert.match(indexSrc, /confirmationId/);
  assert.match(indexSrc, /verification_requests/);
  assert.match(indexSrc, /\.where\("complaintProcessed",\s*"==",\s*false\)/);

  const hasComplaintIndex = indexesJson.indexes.some(idx =>
    idx.collectionGroup === 'sessions' &&
    Array.isArray(idx.fields) &&
    idx.fields.length === 3 &&
    idx.fields[0].fieldPath === 'complaintHeld' &&
    idx.fields[1].fieldPath === 'complaintProcessed' &&
    idx.fields[2].fieldPath === 'holdUntil'
  );
  assert.equal(hasComplaintIndex, true);
});

test('SESSION_30 ₹999, 30 min = 99900 charge, payout 49950', () => {
  const res = settlement({
    type: 'SESSION_30',
    amountPaise: 99900,
    reservedPaise: 99900,
    pricePerMinPaise: 0,
    providerAccepted: true,
    startedAt: 100000,
    seekerJoinedAt: 100000,
  }, 100000 + 30 * 60000);
  assert.equal(res.charged, 99900);
  assert.equal(res.payout, 49950);
  assert.equal(res.refund, 0);
  assert.equal(res.minutes, 30);

  const unjoined = settlement({
    type: 'SESSION_30',
    amountPaise: 99900,
    reservedPaise: 99900,
    pricePerMinPaise: 0,
    providerAccepted: true,
    acceptedAt: 100000,
    startedAt: 100000,
    seekerJoinedAt: null,
  }, 100000 + 30 * 60000);
  assert.equal(unjoined.charged, 0);
  assert.equal(unjoined.refund, 99900);
});

test('Chat ₹20/min, 7 min = 14000 charge', () => {
  const res = settlement({
    type: 'CHAT_PER_MIN',
    pricePerMinPaise: 2000,
    reservedPaise: 20000,
    providerAccepted: true,
    startedAt: 100000,
  }, 100000 + 7 * 60000);
  assert.equal(res.charged, 14000);
  assert.equal(res.payout, 7000);
  assert.equal(res.refund, 6000);
  assert.equal(res.minutes, 7);
});

test('Dream chat ₹15/min, 4 min = 6000 charge', () => {
  const res = settlement({
    type: 'DREAM_CHAT',
    pricePerMinPaise: 1500,
    reservedPaise: 15000,
    providerAccepted: true,
    startedAt: 100000,
  }, 100000 + 4 * 60000);
  assert.equal(res.charged, 6000);
  assert.equal(res.payout, 3000);
  assert.equal(res.refund, 9000);
  assert.equal(res.minutes, 4);
});

test('Free trial 8 min at ₹20/min = 6000 charge (3 paid min), payout 5000 + 3000', () => {
  const res = settlement({
    type: 'DREAM_CHAT',
    isFreeTrial: true,
    pricePerMinPaise: 2000,
    reservedPaise: 10000,
    providerAccepted: true,
    seekerParticipated: true,
    providerParticipated: true,
    startedAt: 100000,
  }, 100000 + 8 * 60000);
  assert.equal(res.charged, 6000);
  assert.equal(res.payout, 5000 + 3000);
  assert.equal(res.refund, 4000);
  assert.equal(res.minutes, 8);
});

test('Free trial 4 min = 0 charge, payout 5000', () => {
  const res = settlement({
    type: 'DREAM_CHAT',
    isFreeTrial: true,
    pricePerMinPaise: 2000,
    reservedPaise: 0,
    providerAccepted: true,
    seekerParticipated: true,
    providerParticipated: true,
    startedAt: 100000,
  }, 100000 + 4 * 60000);
  assert.equal(res.charged, 0);
  assert.equal(res.payout, 5000);
  assert.equal(res.refund, 0);
  assert.equal(res.minutes, 4);
});

test('Chat ₹10/min, 150 min = 150000 charge (no 120 min cap)', async () => {
  const res = settlement({
    type: 'CHAT_PER_MIN',
    pricePerMinPaise: 1000,
    reservedPaise: 150000,
    providerAccepted: true,
    startedAt: 100000,
  }, 100000 + 150 * 60000);
  assert.equal(res.charged, 150000);
  assert.equal(res.payout, 75000);
  assert.equal(res.refund, 0);
  assert.equal(res.minutes, 150);

  // Also verify sessions.start caps initial hold to 60 minutes (60000 paise)
  const store = new Map();
  const makeSnap = (path) => {
    const val = store.get(path);
    return {
      exists: val !== undefined,
      data: () => (val ? { ...val } : undefined),
      get: (k) => (val ? val[k] : undefined),
      ref: { path },
    };
  };
  class HttpsError extends Error {
    constructor(code, message) { super(message); this.code = code; }
  }
  const sessions = require('./sessions')({
    db: {
      doc: (path) => ({ path }),
      runTransaction: async (fn) => fn({
        get: async (ref) => makeSnap(ref.path),
        create: (ref, data) => store.set(ref.path, { ...data }),
        set: (ref, data, opts) => store.set(ref.path, { ...(opts?.merge ? (store.get(ref.path) || {}) : {}), ...data }),
        update: (ref, data) => store.set(ref.path, { ...(store.get(ref.path) || {}), ...data }),
        delete: (ref) => store.delete(ref.path),
      }),
    },
    FieldValue: { serverTimestamp: () => 'SERVER_TS', increment: (n) => n, delete: () => undefined },
    Timestamp: { fromMillis: (ms) => ({ toMillis: () => ms }), now: () => ({ toMillis: () => Date.now() }) },
    HttpsError,
    config: async () => ({ agreementVersion: '2.0', sadhakSharePercent: 50 }),
    id: (v) => v,
    uid: (r) => r.auth.uid,
    channel: (id) => `devbhasha_${id}`,
  });

  store.set('users/seeker150', { name: 'Aarav', walletBalance: 150000 });
  store.set('providers/prov150', {
    name: 'Acharya',
    status: 'APPROVED',
    isVerified: true,
    isOnline: true,
    isAvailable: true,
    acceptedAgreementVersion: '2.0',
    chatPricePerMin: 10,
  });

  const started = await sessions.start({
    auth: { uid: 'seeker150', token: {} },
    data: { type: 'CHAT_PER_MIN', providerId: 'prov150', idempotencyKey: 'k150' },
  });
  const savedSession = store.get(`sessions/${started.sessionId}`);
  assert.equal(savedSession.durationMinutes, 60);
  assert.equal(savedSession.reservedPaise, 60000);
});

test('per-minute session with pricePerMinPaise 0 throws error', () => {
  assert.throws(() => {
    settlement({
      type: 'CHAT_PER_MIN',
      pricePerMinPaise: 0,
      reservedPaise: 5000,
      providerAccepted: true,
      startedAt: 100000,
    }, 100000 + 60000);
  }, /Invalid pricePerMinPaise/);
});

test('sessions.accept extends endsAt and settleAfter by 120s for call sessions', async () => {
  const store = new Map();
  const makeSnap = (path) => {
    const val = store.get(path);
    return {
      exists: val !== undefined,
      data: () => (val ? { ...val } : undefined),
      get: (k) => (val ? val[k] : undefined),
      ref: { path },
    };
  };
  class HttpsError extends Error {
    constructor(code, message) { super(message); this.code = code; }
  }
  const sessions = require('./sessions')({
    db: {
      doc: (path) => ({ path }),
      runTransaction: async (fn) => fn({
        get: async (ref) => makeSnap(ref.path),
        create: (ref, data) => store.set(ref.path, { ...data }),
        set: (ref, data, opts) => store.set(ref.path, { ...(opts?.merge ? (store.get(ref.path) || {}) : {}), ...data }),
        update: (ref, data) => store.set(ref.path, { ...(store.get(ref.path) || {}), ...data }),
        delete: (ref) => store.delete(ref.path),
      }),
    },
    FieldValue: { serverTimestamp: () => 'SERVER_TS', increment: (n) => n, delete: () => undefined },
    Timestamp: { fromMillis: (ms) => ({ toMillis: () => ms }), now: () => ({ toMillis: () => Date.now() }) },
    HttpsError,
    config: async () => ({ agreementVersion: '2.0', sadhakSharePercent: 50 }),
    id: (v) => v,
    uid: (r) => r.auth.uid,
    channel: (id) => `devbhasha_${id}`,
  });

  store.set('users/seekerCall', { name: 'Aarav', walletBalance: 50000 });
  store.set('providers/provCall', {
    name: 'Acharya',
    status: 'APPROVED',
    isVerified: true,
    isOnline: true,
    isAvailable: true,
    acceptedAgreementVersion: '2.0',
    callPricePerMin: 20,
  });

  const started = await sessions.start({
    auth: { uid: 'seekerCall', token: {} },
    data: { type: 'CALL_PER_MIN', providerId: 'provCall', idempotencyKey: 'k_call_grace' },
  });
  const beforeAccept = Date.now();
  await sessions.accept({
    auth: { uid: 'provCall' },
    data: { sessionId: started.sessionId },
  });
  const saved = store.get(`sessions/${started.sessionId}`);
  assert.equal(saved.status, 'accepted');
  assert.ok(saved.endsAt.toMillis() >= beforeAccept + 119000);
  assert.ok(saved.settleAfter.toMillis() >= beforeAccept + 119000);
});

test('P0 backend contracts: userId-only comment check, webhook status retries, transactional FCM prune, notification_log index', () => {
  const fs = require('node:fs');
  const path = require('node:path');
  const indexSrc = fs.readFileSync(path.join(__dirname, 'index.js'), 'utf8');
  const indexesJson = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'firestore.indexes.json'), 'utf8'));

  assert.match(indexSrc, /async function pruneInvalidFcmToken\(/);
  assert.doesNotMatch(indexSrc, /arrayRemove\(invalidToken\)/);
  assert.match(indexSrc, /status:\s*['"]processed['"]/);
  assert.match(indexSrc, /status:\s*['"]failed['"]/);
  const commentFnMatch = indexSrc.match(/exports\.onPublicDreamCommentWritten[\s\S]{0,1200}/);
  assert.ok(commentFnMatch);
  assert.match(commentFnMatch[0], /afterData\.userId/);
  assert.doesNotMatch(commentFnMatch[0], /afterData\.authorId/);

  const hasNotificationLogIndex = indexesJson.indexes.some(idx =>
    idx.collectionGroup === 'notification_log' &&
    Array.isArray(idx.fields) &&
    idx.fields.length === 2 &&
    idx.fields[0].fieldPath === 'audience' &&
    idx.fields[1].fieldPath === 'sentAt'
  );
  assert.equal(hasNotificationLogIndex, true);
});

test('50:50 revenue share and GST_ENABLED=false contracts in index.js', () => {
  const fs = require('node:fs');
  const path = require('node:path');
  const indexSrc = fs.readFileSync(path.join(__dirname, 'index.js'), 'utf8');

  assert.match(indexSrc, /const SADHAK_SHARE_PERCENT\s*=\s*50;/);
  assert.match(indexSrc, /sadhakSharePercent:\s*50,/);
  assert.match(indexSrc, /const GST_ENABLED\s*=\s*false;/);
  assert.match(indexSrc, /const GST_RATE_PERCENT\s*=\s*0;/);
  assert.match(indexSrc, /const gstPaise\s*=\s*GST_ENABLED\s*\?\s*Math\.round\(amountPaise \* GST_RATE_PERCENT \/ 100\)\s*:\s*0;/);
  assert.match(indexSrc, /const payablePaise\s*=\s*amountPaise \+ gstPaise;/);
  assert.match(indexSrc, /amount:\s*payablePaise,/);
  assert.match(indexSrc, /const expectedPayablePaise\s*=\s*Number\(order\.payablePaise \?\? order\.amountPaise\);/);
  assert.match(indexSrc, /Number\(payment\.amount\)\s*!==\s*expectedPayablePaise/);
  assert.match(indexSrc, /walletBalance:\s*FieldValue\.increment\(order\.amountPaise\)/);
  assert.match(indexSrc, /return\s*\{\s*orderId:\s*order\.id,\s*amountPaise,\s*gstPaise,\s*payablePaise,\s*keyId:\s*RAZORPAY_KEY_ID\.value\(\)\s*\};/);
});





