const pool = require("../../config/db");

exports.getById = async (id) => {
  const result = await pool.query(
    `SELECT id, phone_number, full_name, gender, date_of_birth,
            profile_photo_url, nid_status, trust_score
     FROM users WHERE id = $1`,
    [id]
  );
  return result.rows[0];
};

exports.updateProfile = async (id, data) => {
  const { full_name, gender, date_of_birth, profile_photo_url } = data;

  const result = await pool.query(
    `UPDATE users
     SET full_name = $1,
         gender = $2,
         date_of_birth = $3,
         profile_photo_url = $4
     WHERE id = $5
     RETURNING *`,
    [full_name, gender, date_of_birth, profile_photo_url, id]
  );

  return result.rows[0];
};

exports.updateNidStatus = async (id, data) => {
  const { nid_number, nid_front_url, nid_back_url, nid_status } = data;

  const result = await pool.query(
    `UPDATE users
     SET nid_number = $1,
         nid_front_url = $2,
         nid_back_url = $3,
         nid_status = $4
     WHERE id = $5
     RETURNING id, full_name, nid_number, nid_status`,
    [nid_number, nid_front_url, nid_back_url, nid_status, id]
  );

  return result.rows[0];
};

exports.updateSelfie = async (id, selfie_url) => {
  const result = await pool.query(
    `UPDATE users
     SET selfie_url = $1
     WHERE id = $2
     RETURNING id, full_name, selfie_url`,
    [selfie_url, id]
  );

  return result.rows[0];
};
