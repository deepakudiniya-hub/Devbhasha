const admin=require("firebase-admin");const {getFirestore}=require("firebase-admin/firestore");
admin.initializeApp({projectId:"devbhasha-d9e22"});
async function scan(id){const db=id==="(default)"?getFirestore():getFirestore(id);const cs=await db.listCollections();const out=[];for(const c of cs){const n=(await c.count().get()).data().count;out.push(c.id+":"+n)}return id+" => "+(out.join(", ")||"EMPTY")}
const namedDbId = require("./backend-config").database;
(async()=>{for(const id of ["(default)",namedDbId]){try{console.log(await scan(id))}catch(e){console.log(id,"ERR",e.message)}}process.exit(0)})();
