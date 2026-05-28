/**
 * EngMastery — Firestore Seed Script
 *
 * Run:
 *   1. Place serviceAccountKey.json (downloaded from Firebase Console) into this folder
 *   2. npm install
 *   3. node seed.js
 */

const admin = require('firebase-admin');
const fs = require('fs');
const path = require('path');

const KEY_PATH = path.join(__dirname, 'serviceAccountKey.json');

if (!fs.existsSync(KEY_PATH)) {
  console.error('');
  console.error('================================================================');
  console.error('  ERROR: serviceAccountKey.json NOT FOUND');
  console.error('================================================================');
  console.error('');
  console.error('  Download from:');
  console.error('    Firebase Console -> Project Settings (gear icon)');
  console.error('    -> Service accounts -> Generate new private key');
  console.error('');
  console.error('  Save the file as:');
  console.error('    ' + KEY_PATH);
  console.error('');
  console.error('================================================================');
  process.exit(1);
}

const serviceAccount = require(KEY_PATH);

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();
const data = require('./data.json');

async function clearCollection(collectionName) {
  const snap = await db.collection(collectionName).get();
  if (snap.empty) return 0;

  const batches = [];
  let batch = db.batch();
  let opCount = 0;
  snap.docs.forEach((doc) => {
    batch.delete(doc.ref);
    opCount++;
    if (opCount === 450) {
      batches.push(batch.commit());
      batch = db.batch();
      opCount = 0;
    }
  });
  if (opCount > 0) batches.push(batch.commit());
  await Promise.all(batches);
  return snap.size;
}

async function seedCollection(collectionName, items, idResolver) {
  console.log('');
  console.log('Seeding "' + collectionName + '" (' + items.length + ' docs)...');

  const removed = await clearCollection(collectionName);
  if (removed > 0) console.log('  Cleared ' + removed + ' old docs');

  const batches = [];
  let batch = db.batch();
  let opCount = 0;
  items.forEach((item) => {
    const docId = idResolver ? idResolver(item) : null;
    const ref = docId
      ? db.collection(collectionName).doc(docId)
      : db.collection(collectionName).doc();
    batch.set(ref, item);
    opCount++;
    if (opCount === 450) {
      batches.push(batch.commit());
      batch = db.batch();
      opCount = 0;
    }
  });
  if (opCount > 0) batches.push(batch.commit());
  await Promise.all(batches);

  console.log('  OK: inserted ' + items.length + ' documents');
}

(async () => {
  try {
    console.log('');
    console.log('================================================================');
    console.log('  EngMastery — Firestore Seed');
    console.log('  Project: ' + serviceAccount.project_id);
    console.log('================================================================');

    await seedCollection('lessons', data.lessons, (item) => item.subjectId + '_' + item.lessonId);
    await seedCollection('questions', data.questions, (item) => item.questionId);

    console.log('');
    console.log('================================================================');
    console.log('  DONE! Open the app and you should see ' + data.lessons.length + ' lessons.');
    console.log('================================================================');
    console.log('');
    process.exit(0);
  } catch (err) {
    console.error('');
    console.error('SEED FAILED:', err.message || err);
    if (err.code === 'permission-denied') {
      console.error('  -> Check Firestore Rules. They should allow writes for the service account.');
    }
    process.exit(1);
  }
})();
