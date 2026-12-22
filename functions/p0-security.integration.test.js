'use strict';

const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const Module = require('node:module');

if (!process.env.FIRESTORE_EMULATOR_HOST) {
  throw new Error('FIRESTORE_EMULATOR_HOST is required');
}
process.env.GCLOUD_PROJECT = process.env.GCLOUD_PROJECT || 'demo-devbhasha';

const { getApps, getApp, initializeApp: realInitializeApp, deleteApp } = require('firebase-admin/app');
const { getFirestore, Timestamp } = require('firebase-admin/firestore');

class MockHttpsError extends Error {
  constructor(code, message) {
    super(message);
    this.code = code;
  }
}

const sentMessages = [];
const originalLoad = Module._load;
Module._load = function patchedLoad(request, parent, isMain) {
  if (request === 'firebase-functions') {
    return {};
  }
  if (request === 'firebase-functions/v2') {
    return { setGlobalOptions: () => {} };
  }
  if (request === 'firebase-functions/v2/https') {
    return {
      HttpsError: MockHttpsError,
      onCall: (optsOrHandler, maybeHandler) => {
        const handler = typeof optsOrHandler === 'function' ? optsOrHandler : maybeHandler;
        const wrapped = (req) => handler(req);
        wrapped.run = handler;
        return wrapped;
      },
      onRequest: (optsOrHandler, maybeHandler) => {
        const handler = typeof optsOrHandler === 'function' ? optsOrHandler : maybeHandler;
        handler.run = handler;
        return handler;
      },
    };
  }
  if (request === 'firebase-functions/v2/firestore') {
    return {
      onDocumentCreated: (opts, handler) => ({ run: handler }),
      onDocumentUpdated: (opts, handler) => ({ run: handler }),
      onDocumentWritten: (opts, handler) => ({ run: handler }),
      onDocumentDeleted: (opts, handler) => ({ run: handler }),
    };
  }
  if (request === 'firebase-functions/v2/scheduler') {
    return {
      onSchedule: (sched, handler) => ({ run: handler }),
    };
  }
  if (request === 'firebase-functions/params') {
    return {
      defineSecret: (name) => ({ value: () => `test_${name}` }),
      defineString: (name) => ({ value: () => `test_${name}` }),
    };
  }
  if (request === 'firebase-admin/messaging') {
    return {
      getMessaging: () => ({
        send: async (msg) => {
          sentMessages.push(msg);
          return 'msg_id';
        },
        sendEachForMulticast: async (msg) => {
          sentMessages.push(msg);
          return { responses: (msg.tokens || []).map(() => ({ success: true })) };
        },
      }),
    };
  }
  if (request === 'firebase-admin') {
    const realAdmin = originalLoad.call(this, request, parent, isMain);
    return new Proxy(realAdmin, {
      get(target, prop, receiver) {
        if (prop === 'initializeApp') {
          return (opts, name) => {
            if (!name && getApps().length > 0) return getApp();
            return realInitializeApp({ projectId: 'demo-devbhasha', ...(opts || {}) }, name);
          };
        }
        if (prop === 'apps') {
          return getApps();
        }
        if (prop === 'app') {
          return (name) => getApp(name);
        }
        return Reflect.get(target, prop, receiver);
      },
    });
  }
  if (request === 'firebase-admin/firestore') {
    return {
      ...originalLoad.call(this, request, parent, isMain),
      // Keep real emulator API across firebase-admin v12 and v14.
    };
  }
  if (request === 'razorpay') {
    return class MockRazorpay {};
  }
  if (request === 'agora-token') {
    return { RtcTokenBuilder: { buildTokenWithUid: () => 'tok' }, RtcRole: { PUBLISHER: 1 } };
  }
  if (request === 'pdfkit') {
    return class MockPDFDocument {};
  }
  return originalLoad.call(this, request, parent, isMain);
};

// Initialize demo app upfront without mutating firebase-admin getter exports (v14 safe).
const testApp = getApps().length > 0
  ? getApp()
  : realInitializeApp({ projectId: 'demo-devbhasha' });

const fn = require('./index');
const db = getFirestore(testApp, require('./backend-config').database);

const authReq = (uid, data = {}, token = {}) => ({
  auth: {
    uid,
    token: { firebase: { sign_in_provider: 'phone' }, ...token },
  },
  data,
});

before(() => {
  // Ensure test DB initialized
  assert.ok(db);
});

after(async () => {
  Module._load = originalLoad;
  await Promise.all(getApps().map((a) => deleteApp(a)));
});

beforeEach(async () => {
  sentMessages.length = 0;
  for (const coll of [
    'users',
    'providers',
    'sadhaks',
    'sessions',
    'questions',
    'payments',
    'paymentOrders',
    'refunds',
    'sessionLocks',
    'walletLedger',
    'sadhakAgreementAcceptances',
    'adminAuditLogs',
    'notification_log',
    'notification_rate_limits',
    'reviews',
    'support_tickets',
    'payout_destinations',
  ]) {
    await db.recursiveDelete(db.collection(coll));
  }
});

test('acceptSadhakAgreement rejects non-providers and suspended providers; does not create sadhaks doc', async () => {
  await assert.rejects(
    fn.acceptSadhakAgreement.run(authReq('seeker1', { version: '2.0' })),
    { code: 'not-found' }
  );
  assert.equal((await db.doc('providers/seeker1').get()).exists, false);
  assert.equal((await db.doc('sadhaks/seeker1').get()).exists, false);

  await db.doc('providers/susp').set({ status: 'APPROVED', suspended: true });
  await assert.rejects(
    fn.acceptSadhakAgreement.run(authReq('susp', { version: '2.0' })),
    { code: 'permission-denied' }
  );

  await db.doc('providers/p1').set({ status: 'PENDING', name: 'P1' });
  const res = await fn.acceptSadhakAgreement.run(authReq('p1', { version: '2.0' }));
  assert.equal(res.accepted, true);
  assert.equal((await db.doc('providers/p1').get()).get('agreementAccepted'), true);
  assert.equal((await db.doc('sadhaks/p1').get()).exists, false);
});

test('updateSadhakRates rejects non-providers and suspended providers; updates existing docs only', async () => {
  await assert.rejects(
    fn.updateSadhakRates.run(authReq('seeker1', { chatPricePerMin: 20 })),
    { code: 'not-found' }
  );
  assert.equal((await db.doc('providers/seeker1').get()).exists, false);

  await db.doc('providers/p_del').set({ status: 'APPROVED', deletionPending: true });
  await assert.rejects(
    fn.updateSadhakRates.run(authReq('p_del', { chatPricePerMin: 20 })),
    { code: 'failed-precondition' }
  );

  await db.doc('providers/p1').set({ status: 'APPROVED', isVerified: true });
  const res = await fn.updateSadhakRates.run(authReq('p1', { chatPricePerMin: 25 }));
  assert.equal(res.success, true);
  assert.equal((await db.doc('providers/p1').get()).get('chatPricePerMin'), 25);
  assert.equal((await db.doc('sadhaks/p1').get()).exists, false);
});

test('requireRole enforces explicit roles while preserving legacy { admin: true } compatibility', async () => {
  await db.doc('providers/p1').set({ status: 'APPROVED' });
  await db.doc('providers/p1/wallet/summary').set({ balance: 10000, totalEarnings: 10000 });

  // Normal admin cannot invoke super_admin-only clawback
  await assert.rejects(
    fn.adminClawbackFreeTrial.run(authReq('adm', { uid: 'p1', idempotencyKey: 'k1', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'permission-denied' }
  );
  // Operator without admin: true denied
  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('op', { userId: 'u1', referenceId: 'r1', referenceType: 'payment', amountPaise: 100 }, { role: 'operator' })),
    { code: 'permission-denied' }
  );
  // Legacy bootstrap admin ({ admin: true } with no role) still works
  const ok = await fn.adminClawbackFreeTrial.run(
    authReq('legacy', { uid: 'p1', idempotencyKey: 'k_leg', amountPaise: 1000 }, { admin: true })
  );
  assert.equal(ok.success, true);
  assert.equal(ok.newBalancePaise, 9000);
});

test('adminClawbackFreeTrial requires idempotencyKey, caps amount, prevents negative balance, and deduplicates', async () => {
  await db.doc('providers/p1').set({ status: 'APPROVED' });
  await db.doc('providers/p1/wallet/summary').set({ balance: 2000, totalEarnings: 2000 });

  await assert.rejects(
    fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'p1', amountPaise: 500 }, { admin: true, role: 'super_admin' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'p1', idempotencyKey: 'too_big', amountPaise: 9999999 }, { admin: true, role: 'super_admin' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'p1', idempotencyKey: 'overdraw', amountPaise: 5000 }, { admin: true, role: 'super_admin' })),
    { code: 'failed-precondition' }
  );
  await assert.rejects(
    fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'missing', idempotencyKey: 'no_prov', amountPaise: 500 }, { admin: true, role: 'super_admin' })),
    { code: 'not-found' }
  );

  const r1 = await fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'p1', idempotencyKey: 'dup1', amountPaise: 1500 }, { admin: true, role: 'super_admin' }));
  const r2 = await fn.adminClawbackFreeTrial.run(authReq('sa', { uid: 'p1', idempotencyKey: 'dup1', amountPaise: 1500 }, { admin: true, role: 'super_admin' }));
  assert.equal(r1.newBalancePaise, 500);
  assert.equal(r2.alreadyProcessed, true);
  assert.equal((await db.doc('providers/p1/wallet/summary').get()).get('balance'), 500);
});

test('adminRefundToWallet validates reference existence, owner, status, dedup, and amount ceiling', async () => {
  await db.doc('users/u1').set({ walletBalance: 0 });
  await db.doc('payments/pay1').set({ uid: 'u1', orderId: 'ord_paid', amountPaise: 5000, status: 'credited' });
  await db.doc('payments/pay_other').set({ uid: 'u2', amountPaise: 5000, status: 'credited' });
  await db.doc('paymentOrders/ord_unpaid').set({ uid: 'u1', amountPaise: 5000, status: 'created' });
  await db.doc('paymentOrders/ord_paid').set({ uid: 'u1', paymentId: 'pay1', amountPaise: 5000, status: 'paid' });

  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'missing', referenceType: 'payment', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'not-found' }
  );
  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'pay_other', referenceType: 'payment', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'permission-denied' }
  );
  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'ord_unpaid', referenceType: 'order', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'failed-precondition' }
  );
  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'pay1', referenceType: 'payment', amountPaise: 6000 }, { admin: true, role: 'admin' })),
    { code: 'failed-precondition' }
  );
  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'pay1', referenceType: 'arbitrary', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );

  const ok = await fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'pay1', referenceType: 'payment', amountPaise: 3000, reason: 'Partial' }, { admin: true, role: 'admin' }));
  assert.equal(ok.creditedPaise, 3000);
  const ledger = (await db.doc('walletLedger/refund_pay1').get()).data();
  assert.equal(ledger.uid, 'u1');
  assert.equal(ledger.type, 'admin_refund');
  assert.equal(ledger.purpose, 'refund');
  assert.equal(ledger.ref, 'refund_pay1');

  await assert.rejects(
    fn.adminRefundToWallet.run(authReq('adm', { userId: 'u1', referenceId: 'ord_paid', referenceType: 'order', amountPaise: 1000 }, { admin: true, role: 'admin' })),
    { code: 'already-exists' }
  );
});

test('adminProcessPayout validates utr/reason and sends notification once after commit', async () => {
  await db.doc('providers/p1').set({ status: 'APPROVED', fcmToken: 'tok1' });
  await db.doc('providers/p1/wallet/summary').set({ balance: 0, pendingPayout: 5000, totalPaidOut: 0 });
  await db.doc('providers/p1/payout_requests/pr1').set({ status: 'pending', amountPaise: 5000 });
  await db.doc('providers/p1/transactions/payout_pr1').set({ status: 'pending', amountPaise: 5000 });
  await db.doc('payout_destinations/p1/requests/pr1').set({ bank: 'masked' });

  await assert.rejects(
    fn.adminProcessPayout.run(authReq('adm', { providerId: 'p1', requestId: 'pr1', action: 'paid', utr: '' }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.adminProcessPayout.run(authReq('adm', { providerId: 'p1', requestId: 'pr1', action: 'rejected', reason: 'x'.repeat(501) }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );

  const r1 = await fn.adminProcessPayout.run(authReq('adm', { providerId: 'p1', requestId: 'pr1', action: 'paid', utr: 'UTR12345' }, { admin: true, role: 'admin' }));
  const r2 = await fn.adminProcessPayout.run(authReq('adm', { providerId: 'p1', requestId: 'pr1', action: 'paid', utr: 'UTR12345' }, { admin: true, role: 'admin' }));
  assert.equal(r1.success, true);
  assert.equal(r2.alreadyProcessed, true);
  assert.equal(sentMessages.length, 1);
});

test('adminSendNotification validates URLs/targetId and enforces atomic 10/hr broadcast rate limit', async () => {
  await assert.rejects(
    fn.adminSendNotification.run(authReq('adm', { title: 'Hi', body: 'Body', audience: 'all_users', imageUrl: 'http://evil.com/x.png' }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.adminSendNotification.run(authReq('adm', { title: 'Hi', body: 'Body', audience: 'all_users', link: 'javascript:alert(1)' }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.adminSendNotification.run(authReq('adm', { title: 'Hi', body: 'Body', audience: 'user', targetId: '' }, { admin: true, role: 'admin' })),
    { code: 'invalid-argument' }
  );

  const calls = Array.from({ length: 12 }, (_, i) =>
    fn.adminSendNotification.run(authReq('adm', { title: `Hi ${i}`, body: 'Body', audience: 'all_users', link: 'devbhasha://home' }, { admin: true, role: 'admin' }))
  );
  const results = await Promise.allSettled(calls);
  assert.equal(results.filter((r) => r.status === 'fulfilled').length, 10);
  assert.equal(results.filter((r) => r.status === 'rejected' && r.reason.code === 'resource-exhausted').length, 2);
});

test('processComplaintHolds prevents negative provider balance, records arrears, and writes canonical seeker ledger', async () => {
  await db.doc('users/u1').set({ walletBalance: 0 });
  await db.doc('providers/p1/wallet/summary').set({ balance: 1000, totalEarnings: 1000, heldBalancePaise: 3000 });
  await db.doc('sessions/s_upheld').set({
    seekerId: 'u1',
    providerId: 'p1',
    amountPaise: 5000,
    sadhakShare: 3000,
    complaintHeld: true,
    complaintProcessed: false,
    complaintUpheld: true,
    holdUntil: Timestamp.fromMillis(Date.now() - 1000),
  });

  await fn.processComplaintHolds.run();
  const wallet = (await db.doc('providers/p1/wallet/summary').get()).data();
  assert.equal(wallet.balance, 0);
  assert.equal(wallet.totalEarnings, 0);
  assert.equal(wallet.heldBalancePaise, 0);
  assert.equal(wallet.arrearsPaise, 2000);
  assert.equal((await db.doc('users/u1').get()).get('walletBalance'), 5000);

  const ledger = (await db.doc('walletLedger/complaint_upheld_s_upheld').get()).data();
  assert.equal(ledger.uid, 'u1');
  assert.equal(ledger.amountPaise, 5000);
  assert.equal(ledger.providerDebitPaise, 1000);
  assert.equal(ledger.arrearsPaise, 2000);
  assert.equal(ledger.type, 'complaint_upheld_refund');
  assert.equal(ledger.purpose, 'refund');
  assert.equal(ledger.ref, 'complaint_upheld_s_upheld');
});

test('cancelNoShowSessionsAndQuestions verifies debit ledger and releases sessionLocks', async () => {
  const oldTs = Timestamp.fromMillis(Date.now() - 30 * 60 * 1000);
  await db.doc('users/u1').set({ walletBalance: 0 });
  // Legacy session WITHOUT debit ledger -> no refund, locks released, settled: true
  await db.doc('sessions/leg_unpaid').set({ seekerId: 'u1', providerId: 'p1', status: 'pending', amountPaise: 2000, createdAt: oldTs });
  await db.doc('sessionLocks/u1').set({ sessionId: 'leg_unpaid' });
  await db.doc('sessionLocks/p1').set({ sessionId: 'leg_unpaid' });

  // Legacy session WITH debit ledger -> refunds verified debit, releases locks, settled: true
  await db.doc('users/u2').set({ walletBalance: 0 });
  await db.doc('sessions/leg_paid').set({ seekerId: 'u2', providerId: 'p2', status: 'pending', amountPaise: 5000, createdAt: oldTs });
  await db.doc('walletLedger/u2_session_leg_paid_hold').set({ uid: 'u2', sessionId: 'leg_paid', amountPaise: -2500 });
  await db.doc('sessionLocks/u2').set({ sessionId: 'leg_paid' });
  await db.doc('sessionLocks/p2').set({ sessionId: 'leg_paid' });

  await fn.cancelNoShowSessionsAndQuestions.run();

  assert.equal((await db.doc('users/u1').get()).get('walletBalance'), 0);
  assert.equal((await db.doc('sessions/leg_unpaid').get()).get('settled'), true);
  assert.equal((await db.doc('sessionLocks/u1').get()).exists, false);
  assert.equal((await db.doc('sessionLocks/p1').get()).exists, false);

  assert.equal((await db.doc('users/u2').get()).get('walletBalance'), 2500);
  assert.equal((await db.doc('sessions/leg_paid').get()).get('settled'), true);
  assert.equal((await db.doc('sessionLocks/u2').get()).exists, false);
  assert.equal((await db.doc('sessionLocks/p2').get()).exists, false);
});

test('secureSubmitSessionReview rejects cancelled_noshow and unaccepted sessions', async () => {
  await db.doc('providers/p1').set({ status: 'APPROVED', rating: 0, totalReviews: 0 });
  await db.doc('sessions/s_noshow').set({ seekerId: 'u1', providerId: 'p1', status: 'cancelled_noshow', settled: true, providerAccepted: false });
  await db.doc('sessions/s_unacc').set({ seekerId: 'u1', providerId: 'p1', status: 'ended', settled: true, providerAccepted: false });
  await db.doc('sessions/s_ok').set({ seekerId: 'u1', providerId: 'p1', status: 'ended', settled: true, providerAccepted: true });

  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_noshow', rating: 5, comment: 'No show' })),
    { code: 'failed-precondition' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_unacc', rating: 5, comment: 'Never accepted' })),
    { code: 'failed-precondition' }
  );
  const ok = await fn.secureSubmitSessionReview.run(
    authReq('u1', {
      sessionId: 's_ok',
      rating: 5,
      comment: 'Great session',
      tags: ['Practical Remedies', '  Patient & Polite  ', 'Practical Remedies', '   '],
      isAnonymous: true,
    })
  );
  assert.equal(ok.reviewId, 'session_s_ok');
  const savedOk = (await db.doc('reviews/session_s_ok').get()).data();
  assert.equal(savedOk.comment, 'Great session');
  assert.deepEqual(savedOk.tags, ['Practical Remedies', 'Patient & Polite']);
  assert.equal(savedOk.isAnonymous, true);
  const savedProvOk = (await db.doc('providers/p1/reviews/session_s_ok').get()).data();
  assert.deepEqual(savedProvOk.tags, ['Practical Remedies', 'Patient & Polite']);
  assert.equal(savedProvOk.isAnonymous, true);

  await db.doc('sessions/s_legacy').set({ seekerId: 'u1', providerId: 'p1', status: 'ended', settled: true, providerAccepted: true });
  const okLegacy = await fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, reviewText: 'Legacy feedback' }));
  assert.equal(okLegacy.reviewId, 'session_s_legacy');
  const savedLegacy = (await db.doc('reviews/session_s_legacy').get()).data();
  assert.equal(savedLegacy.comment, 'Legacy feedback');
  assert.deepEqual(savedLegacy.tags, []);
  assert.equal(savedLegacy.isAnonymous, false);

  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, reviewText: 123 })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, reviewText: 'x'.repeat(1001) })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, isAnonymous: 'yes' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, tags: 'not-an-array' })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, tags: Array(11).fill('tag') })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, tags: [123] })),
    { code: 'invalid-argument' }
  );
  await assert.rejects(
    fn.secureSubmitSessionReview.run(authReq('u1', { sessionId: 's_legacy', rating: 4, tags: ['x'.repeat(61)] })),
    { code: 'invalid-argument' }
  );
});

test('onPublicDreamDeleted recursively removes comments and likes without touching other dreams', async () => {
  await db.doc('public_dreams/dream_del/comments/c1').set({ userId: 'u1', text: 'first' });
  await db.doc('public_dreams/dream_del/comments/c2').set({ userId: 'u2', text: 'second' });
  await db.doc('public_dreams/dream_del/likes/u1').set({ userId: 'u1' });
  await db.doc('public_dreams/dream_keep/comments/c1').set({ userId: 'u1', text: 'keep me' });
  await db.doc('public_dreams/dream_keep/likes/u1').set({ userId: 'u1' });

  await fn.onPublicDreamDeleted.run({ params: { dreamId: 'dream_del' } });

  const [delComments, delLikes, keepComments, keepLikes] = await Promise.all([
    db.collection('public_dreams/dream_del/comments').get(),
    db.collection('public_dreams/dream_del/likes').get(),
    db.collection('public_dreams/dream_keep/comments').get(),
    db.collection('public_dreams/dream_keep/likes').get(),
  ]);
  assert.equal(delComments.size, 0);
  assert.equal(delLikes.size, 0);
  assert.equal(keepComments.size, 1);
  assert.equal(keepLikes.size, 1);
});
