const jwt = require("jsonwebtoken");
const admin = require("../../config/firebase");
const pool = require("../../config/db");
const jwtConfig = require("../../config/jwt");

async function findOrCreateUser(firebaseUser) {
  const { uid, phone_number, email } = firebaseUser;

  const result = await pool.query(
    "SELECT * FROM users WHERE firebase_uid = $1",
    [uid]
  );

  if (result.rows.length) return result.rows[0];

  const insert = await pool.query(
    `INSERT INTO users (firebase_uid, phone, email)
     VALUES ($1, $2, $3)
     RETURNING *`,
    [uid, phone_number, email]
  );

  return insert.rows[0];
}

exports.createSession = async (firebaseToken) => {
  const decoded = await admin.auth().verifyIdToken(firebaseToken);

  const user = await findOrCreateUser(decoded);

  const payload = {
    id: user.id,
    firebaseUid: user.firebase_uid,
  };

  const accessToken = jwt.sign(
    payload,
    jwtConfig.accessSecret,
    { expiresIn: jwtConfig.accessExpiry }
  );

  const refreshToken = jwt.sign(
    payload,
    jwtConfig.refreshSecret,
    { expiresIn: jwtConfig.refreshExpiry }
  );

  return { accessToken, refreshToken };
};

exports.refreshSession = async (refreshToken) => {
  const decoded = jwt.verify(refreshToken, jwtConfig.refreshSecret);

  const accessToken = jwt.sign(
    { id: decoded.id, firebaseUid: decoded.firebaseUid },
    jwtConfig.accessSecret,
    { expiresIn: jwtConfig.accessExpiry }
  );

  return { accessToken };
};
