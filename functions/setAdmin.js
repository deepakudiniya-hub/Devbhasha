// one-off: node setAdmin.js  (run inside functions/ in Cloud Shell)
const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'devbhasha-d9e22' });
const adminEmail = process.argv[2] || process.env.ADMIN_EMAIL;
if (!adminEmail) {
  console.error("Usage: node setAdmin.js <admin-email> or set ADMIN_EMAIL environment variable");
  process.exit(1);
}
admin.auth().getUserByEmail(adminEmail)
  .then(u => admin.auth().setCustomUserClaims(u.uid, { ...(u.customClaims||{}), admin: true }).then(() => console.log('admin claim set for', u.uid)))
  .catch(e => { console.error(e.message); process.exit(1); });
