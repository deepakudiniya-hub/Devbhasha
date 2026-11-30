// Shared named database. A typo or fallback must never silently select (default) or another database.
const expected='ai-studio-android-devbhash-c2b59e88-80f5-4209-81ce-859c3cb917d9';
const configured=(process.env.FIRESTORE_DB_ID || process.env.FIRESTORE_DATABASE_ID || expected).trim();
if(configured!==expected) throw Error(`Unexpected Firestore database ID: ${configured}`);
module.exports={database:expected};
