const admin = require('firebase-admin');

let initialized = false;
let firebaseAuth = null;

function getServiceAccount() {
  if (!process.env.FIREBASE_SERVICE_ACCOUNT) {
    return null;
  }

  return JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
}

function initializeFirebase() {
  if (initialized) {
    return firebaseAuth;
  }

  const serviceAccount = getServiceAccount();

  if (!serviceAccount) {
    console.warn('FIREBASE_SERVICE_ACCOUNT is not configured. Firebase-authenticated routes will reject requests until it is set.');
    firebaseAuth = {
      verifyIdToken: async () => {
        throw new Error('Firebase service account is not configured');
      },
    };

    initialized = true;
    return firebaseAuth;
  }

  admin.initializeApp({
    credential: admin.credential.cert(serviceAccount),
  });

  initialized = true;
  firebaseAuth = admin.auth();
  return firebaseAuth;
}

firebaseAuth = initializeFirebase();

module.exports = {
  admin,
  firebaseAuth,
};
