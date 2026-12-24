// one-off: node setAdmin.js <admin-email> [super_admin|admin]  (run inside functions/ in Cloud Shell)
const admin = require('firebase-admin');
admin.initializeApp({ projectId: 'devbhasha-d9e22' });
const adminEmail = process.argv[2] || process.env.ADMIN_EMAIL;
const role = process.argv[3] || 'super_admin';
const VALID_ROLES = ['super_admin', 'admin'];
if (!adminEmail) {
  console.error("Usage: node setAdmin.js <admin-email> [super_admin|admin] or set ADMIN_EMAIL environment variable");
  process.exit(1);
}
if (!VALID_ROLES.includes(role)) {
  console.error(`Invalid role "${role}". Expected one of: ${VALID_ROLES.join(', ')}`);
  process.exit(1);
}
admin.auth().getUserByEmail(adminEmail)
  .then(u => admin.auth().setCustomUserClaims(u.uid, {
    ...(u.customClaims || {}),
    admin: true,
    role,
    super_admin: role === 'super_admin',
  }).then(() => console.log(`admin claim (${role}) set for`, u.uid)))
  .catch(e => { console.error(e.message); process.exit(1); });
