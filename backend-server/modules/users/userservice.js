const { query: pool } = require("../../config/db");

// ── Profile ───────────────────

exports.getById = async (id) => {
  const result = await pool.query(
    `SELECT id, phone_number, full_name, gender, date_of_birth,
            community_tag, profile_photo_url, profile_complete,
            nid_status, trust_score, role, suspended_at
     FROM users WHERE id = $1`,
    [id]
  );
  return result.rows[0];
};

// Public profile — safe subset visible to other riders.───────────────────

exports.getPublicById = async (id) => {
  const result = await pool.query(
    `SELECT id, full_name, gender, community_tag,
            profile_photo_url, nid_status, trust_score
     FROM users WHERE id = $1`,
    [id]
  );
  return result.rows[0];
};

// Update editable profile fields.───────────────────
// Also recomputes profile_complete: needs full_name + gender + date_of_birth.───────────────────

exports.updateProfile = async (id, data) => {
  const { full_name, gender, date_of_birth, community_tag, profile_photo_url } = data;

  const result = await pool.query(
    `UPDATE users
     SET full_name          = COALESCE($1, full_name),
         gender             = COALESCE($2, gender),
         date_of_birth      = COALESCE($3, date_of_birth),
         community_tag      = COALESCE($4, community_tag),
         profile_photo_url  = COALESCE($5, profile_photo_url),
         profile_complete   = (
           COALESCE($1, full_name) IS NOT NULL AND
           COALESCE($2, gender)    IS NOT NULL AND
           COALESCE($3, date_of_birth) IS NOT NULL
         ),
         updated_at         = NOW()
     WHERE id = $6
     RETURNING id, phone_number, full_name, gender, date_of_birth,
               community_tag, profile_photo_url, profile_complete,
               nid_status, trust_score`,
    [full_name, gender, date_of_birth, community_tag, profile_photo_url, id]
  );
  return result.rows[0];
};

// ── NID & Selfie ─────────────────────────────────────────────────

exports.updateNidStatus = async (id, data) => {
  const { nid_number, nid_front_url, nid_back_url, nid_status } = data;
  const result = await pool.query(
    `UPDATE users
     SET nid_number    = $1,
         nid_front_url = $2,
         nid_back_url  = $3,
         nid_status    = $4,
         updated_at    = NOW()
     WHERE id = $5
     RETURNING id, full_name, nid_number, nid_status`,
    [nid_number, nid_front_url, nid_back_url, nid_status, id]
  );
  return result.rows[0];
};

exports.updateSelfie = async (id, selfie_url) => {
  const result = await pool.query(
    `UPDATE users
     SET selfie_url = $1, updated_at = NOW()
     WHERE id = $2
     RETURNING id, full_name, selfie_url`,
    [selfie_url, id]
  );
  return result.rows[0];
};

// ── FCM Token ────────────────────────────────────────────────────

// Stores the device's FCM token for push notifications.
// Overwrites previous — one active token per user.───────────────────

exports.saveFcmToken = async (id, fcm_token) => {
  await pool.query(
    `UPDATE users SET fcm_token = $1, updated_at = NOW() WHERE id = $2`,
    [fcm_token, id]
  );
};


// ── Emergency Contacts ───────────────────────────────────────────

exports.getEmergencyContacts = async (userId) => {
  const result = await pool.query(
    `SELECT id, name, phone, relationship, created_at
     FROM emergency_contacts WHERE user_id = $1
     ORDER BY created_at ASC`,
    [userId]
  );
  return result.rows;
};

exports.addEmergencyContact = async (userId, { name, phone, relationship }) => {
  // Limit: max 3 emergency contacts per user
  const count = await pool.query(
    `SELECT COUNT(*) FROM emergency_contacts WHERE user_id = $1`,
    [userId]
  );
  if (parseInt(count.rows[0].count) >= 3) {
    throw Object.assign(new Error("Maximum 3 emergency contacts allowed"), { status: 400 });
  }

  const result = await pool.query(
    `INSERT INTO emergency_contacts (user_id, name, phone, relationship)
     VALUES ($1, $2, $3, $4)
     RETURNING id, name, phone, relationship, created_at`,
    [userId, name, phone, relationship]
  );
  return result.rows[0];
};

exports.deleteEmergencyContact = async (userId, contactId) => {
  const result = await pool.query(
    `DELETE FROM emergency_contacts WHERE id = $1 AND user_id = $2
     RETURNING id`,
    [contactId, userId]
  );
  if (result.rowCount === 0) {
    throw Object.assign(new Error("Contact not found"), { status: 404 });
  }
};

