const {initializeTestEnvironment,assertFails,assertSucceeds}=require('@firebase/rules-unit-testing');
const {createRequire}=require('node:module');
const {serverTimestamp}=createRequire(require.resolve('@firebase/rules-unit-testing'))('firebase/firestore');
const {test,before,after,beforeEach}=require('node:test');const fs=require('fs');let env;
before(async()=>{const [host,port]=process.env.FIRESTORE_EMULATOR_HOST.split(':');env=await initializeTestEnvironment({projectId:'demo-rules-regression',firestore:{host,port:Number(port),rules:fs.readFileSync('firestore.rules','utf8')}});});
after(()=>env.cleanup());beforeEach(()=>env.clearFirestore());
const auth=uid=>env.authenticatedContext(uid,{firebase:{sign_in_provider:'phone'}}).firestore();
test('self approval and forged consent blocked on both profile paths',async()=>{
 const db=auth('p');await assertSucceeds(db.doc('providers/p').set({name:'P',status:'PENDING'}));
 await assertFails(db.doc('providers/p').update({status:'APPROVED',isVerified:true}));
 await assertFails(db.doc('providers/p').update({acceptedAgreementVersion:'2.0'}));
 await assertFails(db.doc('sadhaks/p').set({status:'APPROVED',isVerified:true}));
});
test('private kyc and verification docs, verification_requests, and admin_alerts client injection are denied',async()=>{
 const db=auth('p');
 await assertSucceeds(db.doc('providers/p').set({name:'P',status:'PENDING'}));
 await assertFails(db.doc('providers/p/private/verification').set({idProofUrl:'gs://bucket/providers/p/private/doc.jpg'}));
 await assertFails(db.doc('providers/p/private/kyc').set({idProofUrl:'gs://bucket/providers/p/private/doc.jpg'}));
 await assertFails(db.doc('verification_requests/r').set({providerId:'p',providerName:'P',status:'PENDING',docType:'ID',confirmationId:'r',submittedAt:new Date()}));
 await assertFails(db.doc('admin_alerts/fake').set({providerId:'p'}));
 await assertFails(db.doc('providers/p/notifications/fake').set({isRead:false}));
});
test('approved KYC immutable, contact remains editable, unallowlisted user subcollections and comment spoofing blocked',async()=>{
 await env.withSecurityRulesDisabled(async c=>{await c.firestore().doc('providers/p').set({status:'APPROVED',isVerified:true});await c.firestore().doc('public_dreams/d1').set({userId:'u',text:'Dream'});});
 const db=auth('p');await assertFails(db.doc('providers/p/private/verification').set({idProofUrl:'changed'}));
 await assertSucceeds(db.doc('providers/p/private/contact').set({phone:'123'}));
 await assertFails(db.doc('providers/p/private/contact').set({phone:'123',panNumber:'ABCDE1234F'}));
 await assertFails(db.doc('providers/p/private/contact').set({phone:'1'.repeat(31)}));
 await assertSucceeds(db.doc('providers/p/private/device').set({fcmToken:'tok123',platform:'android'}));
 await assertFails(db.doc('providers/p/private/device').set({fcmToken:'t'.repeat(4097)}));
 await assertFails(db.doc('providers/p/private/device').set({fcmToken:'tok',evil:true}));
 const u=auth('u');
 await assertSucceeds(u.doc('users/u/favorites/s1').set({id:'s1'}));
 await assertSucceeds(u.doc('users/u/dreams/dr1').set({title:'Dream'}));
 await assertFails(u.doc('users/u/arbitrary_sub/x1').set({evil:true}));
 await assertFails(u.doc('public_dreams/d1/comments/c1').set({userId:'u',text:'hi',isSadhak:true}));
 await assertFails(u.doc('public_dreams/d1/comments/c2').set({userId:'u',authorId:'u',text:'hi'}));
 await assertSucceeds(u.doc('public_dreams/d1/comments/c3').set({userId:'u',authorName:'U',authorRole:'user',text:'Valid',timestamp:serverTimestamp()}));
 await assertFails(u.doc('public_dreams/d1/comments/c3').update({isSadhak:true}));
});
test('wallet holds, calls, content versions and linked questions are server owned',async()=>{
 const db=auth('u');await assertFails(db.doc('users/u').set({reservedBalance:999}));
 await assertFails(db.doc('active_calls/c').set({callerId:'u',providerId:'p',status:'ringing'}));
 await assertFails(db.doc('questions/q').set({userId:'u',providerId:'p',status:'pending',sessionId:'fake'}));
 const admin=env.authenticatedContext('admin',{admin:true,role:'admin',firebase:{sign_in_provider:'password'}}).firestore();
 await assertFails(admin.doc('app_content/home').set({text:'bypass'}));
 await assertFails(admin.doc('payout_destinations/p/bank/current').get());
});

test('admin can read operating queues and financial summaries, never raw payout destinations',async()=>{
 const admin=env.authenticatedContext('admin',{admin:true,role:'admin',firebase:{sign_in_provider:'password'}}).firestore();
 await env.withSecurityRulesDisabled(async c=>{const db=c.firestore();await db.doc('users/u').set({name:'U'});await db.doc('providers/p/wallet/summary').set({balance:100});});
 await assertSucceeds(admin.doc('users/u').get());await assertSucceeds(admin.doc('providers/p/wallet/summary').get());
 await assertSucceeds(admin.collection('verification_requests').get());await assertFails(admin.doc('payout_destinations/p/bank/current').get());
});

test('cross-user provider scraping, waitlist hijacking and consultation reassignment blocked',async()=>{
 const anon=env.unauthenticatedContext().firestore(),u1=auth('u1'),u2=auth('u2'),p1=auth('p1');
 await env.withSecurityRulesDisabled(async c=>{
  const db=c.firestore();
  await db.doc('providers/p1').set({name:'P1',status:'APPROVED',isVerified:true});
  await db.doc('waitlist/w1').set({userId:'u1',sadhakId:'p1'});
  await db.doc('consultation_requests/cr1').set({userId:'u1',providerId:'p1',status:'PENDING'});
 });
 await assertFails(anon.doc('providers/p1').get());
 await assertFails(u1.doc('providers/p1').get());
 await assertSucceeds(p1.doc('providers/p1').get());
 await assertFails(u2.doc('waitlist/w1').set({userId:'u2',sadhakId:'p1'}));
 await assertSucceeds(u1.doc('waitlist/w1').update({sadhakId:'p2'}));
 await assertFails(u1.doc('consultation_requests/cr1').update({providerId:'p2'}));
});

 test('public_dreams and comments allow guest and cross-user reads while writes stay authenticated and owner-bound',async()=>{
 const anon=env.unauthenticatedContext().firestore(),u1=auth('u1'),u2=auth('u2');
 await assertSucceeds(u1.doc('public_dreams/dr1').set({dreamId:'dr1',userId:'u1',authorName:'Aarav',dreamText:'Sacred temple water dream',createdAt:serverTimestamp(),timestamp:serverTimestamp(),likeCount:0,commentCount:0}));
 await assertFails(u1.doc('public_dreams/dr_bad_field').set({dreamId:'dr_bad_field',userId:'u1',authorName:'Aarav',dreamText:'Extra field',createdAt:serverTimestamp(),timestamp:serverTimestamp(),verifiedBySadhak:true}));
 await assertFails(u1.doc('public_dreams/dr_bad_time').set({dreamId:'dr_bad_time',userId:'u1',authorName:'Aarav',dreamText:'No server time',createdAt:new Date(),timestamp:new Date()}));
 await assertSucceeds(u2.collection('public_dreams').get());
 await assertSucceeds(anon.collection('public_dreams').get());
 await assertSucceeds(anon.collection('public_dreams/dr1/comments').get());
 await assertFails(anon.doc('public_dreams/dr2').set({dreamId:'dr2',userId:'anon',dreamText:'Blocked',createdAt:serverTimestamp(),timestamp:serverTimestamp()}));
 await assertFails(u2.doc('public_dreams/dr3').set({dreamId:'dr3',userId:'u1',dreamText:'Spoofed owner',createdAt:serverTimestamp(),timestamp:serverTimestamp()}));
 await assertFails(anon.doc('public_dreams/dr1/comments/c1').set({userId:'anon',text:'Blocked',timestamp:serverTimestamp()}));
 await assertSucceeds(u1.doc('public_dreams/dr1/comments/c_ok').set({userId:'u1',authorName:'Aarav',authorRole:'user',text:'Peaceful',authorAvatarId:'avatar_03',authorPhotoUrl:'https://lh3.googleusercontent.com/a.jpg',timestamp:serverTimestamp()}));
 await assertFails(u1.doc('public_dreams/dr1/comments/c_long').set({userId:'u1',authorName:'Aarav',authorRole:'user',text:'x'.repeat(2001),timestamp:serverTimestamp()}));
 await assertSucceeds(u1.doc('public_dreams/dr1/comments/c_ok').update({text:'Peaceful reply',authorAvatarId:'avatar_05',authorPhotoUrl:''}));
 await assertFails(u1.doc('public_dreams/dr1/comments/c_bad_url').set({userId:'u1',authorName:'Aarav',authorRole:'user',text:'Bad',authorAvatarId:'',authorPhotoUrl:'http://example.com/a.jpg'}));
 await assertFails(u1.doc('public_dreams/dr1/comments/c_bad_id').set({userId:'u1',authorName:'Aarav',authorRole:'user',text:'Bad',authorAvatarId:'avatar_'+'x'.repeat(30),authorPhotoUrl:''}));
 await assertFails(u1.doc('public_dreams/dr1/comments/c_ok').update({text:'Bad update',authorPhotoUrl:'http://insecure.example/a.jpg'}));
 await assertFails(u2.doc('public_dreams/dr1/comments/c_ok').delete());
 await assertSucceeds(u1.doc('public_dreams/dr1/comments/c_ok').delete());
 await assertFails(u2.doc('public_dreams/dr1').delete());
 await assertSucceeds(u1.doc('public_dreams/dr1').delete());
});

test('consultation_requests blocks review overwrite and active_calls bounds durationSeconds',async()=>{
 const u1=auth('u1');
 await env.withSecurityRulesDisabled(async c=>{
  const db=c.firestore();
  await db.doc('consultation_requests/cr_rev').set({userId:'u1',providerId:'p1',status:'completed',hasReviewed:false});
  await db.doc('active_calls/call_ok').set({callerId:'u1',providerId:'p1',status:'CONNECTED',durationSeconds:0});
 });
 await assertSucceeds(u1.doc('consultation_requests/cr_rev').update({feedback:'Great',rating:5,hasReviewed:true}));
 await assertFails(u1.doc('consultation_requests/cr_rev').update({feedback:'Overwritten',rating:1}));
 await assertFails(u1.doc('active_calls/call_ok').update({status:'ENDED',durationSeconds:86401}));
 await assertFails(u1.doc('active_calls/call_ok').update({status:'ENDED',durationSeconds:-1}));
 await assertSucceeds(u1.doc('active_calls/call_ok').update({status:'ENDED',durationSeconds:120}));
});

test('scoped admin reads block restricted roles from KYC, ledger, payments, deletions and tickets',async()=>{
 await env.withSecurityRulesDisabled(async c=>{
  const db=c.firestore();
  await db.doc('providers/p/private/kyc').set({panLast4:'1234'});
  await db.doc('payments/pay1').set({uid:'u',amountPaise:1000});
  await db.doc('walletLedger/l1').set({uid:'u',amountPaise:1000});
  await db.doc('account_deletions/u').set({uid:'u',status:'completed'});
  await db.doc('support_tickets/t1').set({userId:'u',status:'open'});
 });
 const support=env.authenticatedContext('sup',{admin:true,role:'support',firebase:{sign_in_provider:'password'}}).firestore();
 const operator=env.authenticatedContext('op',{role:'operator',firebase:{sign_in_provider:'password'}}).firestore();
 const superAdmin=env.authenticatedContext('sa',{admin:true,role:'super_admin',firebase:{sign_in_provider:'password'}}).firestore();
 const legacyAdmin=env.authenticatedContext('leg',{admin:true,firebase:{sign_in_provider:'password'}}).firestore();
 for (const path of ['providers/p/private/kyc','payments/pay1','walletLedger/l1','account_deletions/u','support_tickets/t1']) {
  await assertFails(support.doc(path).get());
  await assertFails(operator.doc(path).get());
  await assertSucceeds(superAdmin.doc(path).get());
  await assertFails(legacyAdmin.doc(path).get());
 }
});


