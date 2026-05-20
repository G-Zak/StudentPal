const { firebaseAuth } = require('../config/firebase');

async function authMiddleware(req, res, next) {
  const authorizationHeader = req.headers.authorization || '';

  if (!authorizationHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Unauthorized' });
  }

  const token = authorizationHeader.split('Bearer ')[1];

  try {
    const decodedToken = await firebaseAuth.verifyIdToken(token);
    req.uid = decodedToken.uid;
    return next();
  } catch (error) {
    // Log the verification error to help debugging (do not leak in production)
    console.error('Firebase verifyIdToken failed:', error && error.message ? error.message : error);
    if (process.env.DEBUG_FIREBASE_AUTH === 'true') {
      return res.status(401).json({ error: 'Unauthorized', details: error && error.message ? error.message : String(error) });
    }
    return res.status(401).json({ error: 'Unauthorized' });
  }
}

module.exports = {
  authMiddleware,
};
