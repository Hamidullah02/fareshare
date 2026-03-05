const admin = require("../../config/firebase");
const jwt = require("jsonwebtoken");
const { query: pool } = require("../../config/db");
const jwtConfig = require("../../config/jwt");

// helper to find or create user
async function findOrCreateUser(firebaseUser) {
  const { uid, phone_number } = firebaseUser;

  const existing = await pool.query(
    "SELECT * FROM users WHERE firebase_uid = $1",
    [uid]
  );

  if (existing.rows.length) return existing.rows[0];

  const created = await pool.query(
    `INSERT INTO users (firebase_uid, phone_number)
     VALUES ($1, $2) RETURNING *`,
    [uid, phone_number]
  );

  return created.rows[0];
}

// generate JWT tokens
function generateTokens(user) {
  const payload = { id: user.id, firebaseUid: user.firebase_uid };

  const accessToken = jwt.sign(payload, jwtConfig.accessSecret, {
    expiresIn: jwtConfig.accessExpiry,
  });

  const refreshToken = jwt.sign(payload, jwtConfig.refreshSecret, {
    expiresIn: jwtConfig.refreshExpiry,
  });

  return { accessToken, refreshToken };
}

// create session (login)
exports.createSession = async (firebaseToken, ip = null, userAgent = null) => {
  // verify Firebase token
  const decoded = await admin.auth().verifyIdToken(firebaseToken);

  const user = await findOrCreateUser(decoded);

  if (user.is_blocked) {
    throw new Error("User is blocked");
  }

  // generate tokens
  const tokens = generateTokens(user);

  // save refresh token in DB
  const expiryDate = new Date();
  expiryDate.setDate(expiryDate.getDate() + 30); // 30 days

  await pool.query(
    `INSERT INTO sessions (user_id, refresh_token, ip_address, user_agent, expires_at)
     VALUES ($1, $2, $3, $4, $5)`,
    [user.id, tokens.refreshToken, ip, userAgent, expiryDate]
  );

  return { user, ...tokens };
};

// refresh access token
exports.refreshAccessToken = async (refreshToken) => {
  try {
    const payload = jwt.verify(refreshToken, jwtConfig.refreshSecret);

    // check token in DB, make sure it's not revoked and not expired
    const session = await pool.query(
      "SELECT * FROM sessions WHERE user_id = $1 AND refresh_token = $2 AND is_revoked = false AND expires_at > NOW()",
      [payload.id, refreshToken]
    );

    if (!session.rows.length) throw new Error("Invalid or expired session");

    const user = await pool.query(
      "SELECT * FROM users WHERE id = $1",
      [payload.id]
    );

    const accessToken = jwt.sign(
      { id: user.rows[0].id, firebaseUid: user.rows[0].firebase_uid },
      jwtConfig.accessSecret,
      { expiresIn: jwtConfig.accessExpiry }
    );

    return { accessToken };
  } catch (err) {
    throw new Error("Invalid or expired refresh token");
  }
};

// logout (soft revoke)
exports.logout = async (refreshToken) => {
  await pool.query(
    "UPDATE sessions SET is_revoked = true WHERE refresh_token = $1", 
    [refreshToken]
  );
};

