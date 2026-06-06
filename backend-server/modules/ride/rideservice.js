const pool = require("../../config/db");

// ── Helpers ──────────────────────────────────────────────────────

/** Encode a two-point straight-line polyline (Google format) from two coordinates */
function toLineString(encoded) {
    // Decode Google encoded polyline into PostGIS LINESTRING SQL literal
    const coords = decodePolyline(encoded); // [[lat,lng], ...]
    if (coords.length < 2) throw httpErr("Polyline must have at least 2 points", 400);
    const points = coords.map(([lat, lng]) => `${lng} ${lat}`).join(", ");
    return `LINESTRING(${points})`;
}

/** Minimal Google polyline decoder (avoids external dependency) */
function decodePolyline(encoded) {
    const coords = [];
    let index = 0, lat = 0, lng = 0;
    while (index < encoded.length) {
        let b, shift = 0, result = 0;
        do { b = encoded.charCodeAt(index++) - 63; result |= (b & 0x1f) << shift; shift += 5; } while (b >= 0x20);
        lat += (result & 1) ? ~(result >> 1) : (result >> 1);
        shift = 0; result = 0;
        do { b = encoded.charCodeAt(index++) - 63; result |= (b & 0x1f) << shift; shift += 5; } while (b >= 0x20);
        lng += (result & 1) ? ~(result >> 1) : (result >> 1);
        coords.push([lat / 1e5, lng / 1e5]);
    }
    return coords;
}

/** Recalculate fare_per_person and update ride. Called after any passenger change. */
async function recalculateFare(rideId, client = pool) {
    await client.query(
        `UPDATE rides
         SET fare_per_person = ROUND(
             estimated_fare::NUMERIC /
             GREATEST(1, (
                 SELECT COUNT(*) + 1    -- +1 for the creator
                 FROM ride_passengers
                 WHERE ride_id = $1 AND status = 'approved'
             ))
         )
         WHERE id = $1`,
        [rideId]
    );
}

/** Throw a formatted HTTP error */
function httpErr(msg, status = 400) {
    return Object.assign(new Error(msg), { status });
}

// ── Create Ride ───────────────────────────────────────────────────

exports.createRide = async (creatorId, data) => {
    const {
        pickup_lat, pickup_lng,
        destination_lat, destination_lng,
        pickup_address, destination_address,
        encoded_polyline,
        scheduled_at, vehicle_type, max_passengers,
        community_only = false,
        gender_preference = "any",
        estimated_fare, notes
    } = data;

    if (!pickup_lat || !pickup_lng || !destination_lat || !destination_lng)
        throw httpErr("Pickup and destination coordinates are required");
    if (!pickup_address || !destination_address)
        throw httpErr("Pickup and destination addresses are required");
    if (!scheduled_at || new Date(scheduled_at) <= new Date())
        throw httpErr("scheduled_at must be in the future");
    if (!vehicle_type)
        throw httpErr("vehicle_type is required");
    if (!estimated_fare || estimated_fare <= 0)
        throw httpErr("estimated_fare must be a positive number");
    if (!encoded_polyline)
        throw httpErr("encoded_polyline is required");

    const userRow = await pool.query(
        `SELECT profile_complete, suspended_at FROM users WHERE id = $1`, [creatorId]
    );
    if (!userRow.rows[0]?.profile_complete)
        throw httpErr("Complete your profile before creating a ride", 403);
    if (userRow.rows[0].suspended_at)
        throw httpErr("Your account is suspended", 403);

    const lineString = toLineString(encoded_polyline);

    const result = await pool.query(
        `INSERT INTO rides (
            creator_id, pickup_lat, pickup_lng, destination_lat, destination_lng,
            pickup_address, destination_address,
            route_geometry, encoded_polyline,
            scheduled_at, vehicle_type, max_passengers,
            community_only, gender_preference,
            estimated_fare, fare_per_person, notes
         )
         VALUES (
            $1, $2, $3, $4, $5,
            $6, $7,
            ST_GeomFromText($8, 4326)::geography, $9,
            $10, $11, $12,
            $13, $14,
            $15, $15, $16
         )
         RETURNING *`,
        [
            creatorId, pickup_lat, pickup_lng, destination_lat, destination_lng,
            pickup_address, destination_address,
            lineString, encoded_polyline,
            scheduled_at, vehicle_type, max_passengers,
            community_only, gender_preference,
            estimated_fare, notes
        ]
    );
    return result.rows[0];
};

// ── Nearby Rides ──────────────────────────────────────────────────

exports.getNearbyRides = async (userId, query) => {
    const { lat, lng, radius_m = 1000 } = query;
    if (!lat || !lng) throw httpErr("lat and lng query params are required");

    const result = await pool.query(
        `SELECT r.*,
                u.full_name   AS creator_name,
                u.trust_score AS creator_trust,
                u.nid_status  AS creator_nid_status,
                u.profile_photo_url AS creator_photo,
                (SELECT COUNT(*) FROM ride_passengers
                 WHERE ride_id = r.id AND status = 'approved') AS approved_count
         FROM rides r
         JOIN users u ON u.id = r.creator_id
         WHERE r.status = 'OPEN'
           AND r.scheduled_at > NOW()
           AND r.creator_id != $1
           AND ST_DWithin(
               ST_MakePoint(r.pickup_lng, r.pickup_lat)::geography,
               ST_MakePoint($3, $2)::geography,
               $4
           )
         ORDER BY r.scheduled_at ASC`,
        [userId, lat, lng, radius_m]
    );
    return result.rows;
};

// ── My Rides ──────────────────────────────────────────────────────

exports.getMyRides = async (userId) => {
    const result = await pool.query(
        `SELECT r.*,
                (SELECT COUNT(*) FROM ride_passengers
                 WHERE ride_id = r.id AND status = 'approved') AS approved_count
         FROM rides r
         WHERE r.creator_id = $1
            OR r.id IN (
                SELECT ride_id FROM ride_passengers
                WHERE user_id = $1 AND status = 'approved'
            )
         ORDER BY r.scheduled_at DESC`,
        [userId]
    );
    return result.rows;
};

// ── Ride Detail ───────────────────────────────────────────────────

exports.getRideById = async (rideId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);

    const passengers = await pool.query(
        `SELECT rp.id, rp.status, rp.pickup_lat, rp.pickup_lng, rp.requested_at,
                u.id AS user_id, u.full_name, u.trust_score,
                u.nid_status, u.profile_photo_url
         FROM ride_passengers rp
         JOIN users u ON u.id = rp.user_id
         WHERE rp.ride_id = $1
         ORDER BY rp.requested_at ASC`,
        [rideId]
    );

    return { ...ride.rows[0], passengers: passengers.rows };
};

// ── Update Ride ───────────────────────────────────────────────────

exports.updateRide = async (creatorId, rideId, data) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (ride.rows[0].status !== "OPEN") throw httpErr("Can only edit an OPEN ride", 400);

    const { scheduled_at, max_passengers, gender_preference, community_only, notes, estimated_fare } = data;

    const result = await pool.query(
        `UPDATE rides
         SET scheduled_at      = COALESCE($1, scheduled_at),
             max_passengers    = COALESCE($2, max_passengers),
             gender_preference = COALESCE($3, gender_preference),
             community_only    = COALESCE($4, community_only),
             notes             = COALESCE($5, notes),
             estimated_fare    = COALESCE($6, estimated_fare)
         WHERE id = $7
         RETURNING *`,
        [scheduled_at, max_passengers, gender_preference, community_only, notes, estimated_fare, rideId]
    );
    if (estimated_fare) await recalculateFare(rideId);
    return result.rows[0];
};

// ── Cancel Ride ───────────────────────────────────────────────────

exports.cancelRide = async (creatorId, rideId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (["LOCKED", "COMPLETED", "CANCELLED"].includes(ride.rows[0].status))
        throw httpErr(`Cannot cancel a ${ride.rows[0].status} ride`, 400);

    const result = await pool.query(
        `UPDATE rides SET status = 'CANCELLED', cancelled_at = NOW()
         WHERE id = $1 RETURNING *`,
        [rideId]
    );

    // Auto-reject all pending requests
    await pool.query(
        `UPDATE ride_passengers SET status = 'rejected', resolved_at = NOW()
         WHERE ride_id = $1 AND status = 'pending'`,
        [rideId]
    );
    return result.rows[0];
};

// ── Delete Ride ───────────────────────────────────────────────────

exports.deleteRide = async (creatorId, rideId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (ride.rows[0].status !== "OPEN") throw httpErr("Ride must be OPEN to delete", 400);

    const result = await pool.query(
        `DELETE FROM rides WHERE id = $1 RETURNING *`,
        [rideId]
    );
    return result.rows[0];
};

// ── Lock (Start) Ride ─────────────────────────────────────────────

exports.lockRide = async (creatorId, rideId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (ride.rows[0].status !== "OPEN") throw httpErr("Ride must be OPEN to lock", 400);

    const approved = await pool.query(
        `SELECT COUNT(*) FROM ride_passengers WHERE ride_id = $1 AND status = 'approved'`,
        [rideId]
    );

    // Reject all remaining pending requests
    await pool.query(
        `UPDATE ride_passengers SET status = 'rejected', resolved_at = NOW()
         WHERE ride_id = $1 AND status = 'pending'`,
        [rideId]
    );

    const result = await pool.query(
        `UPDATE rides SET status = 'LOCKED', locked_at = NOW()
         WHERE id = $1 RETURNING *`,
        [rideId]
    );
    return result.rows[0];
};

// ── Complete Ride ─────────────────────────────────────────────────

exports.completeRide = async (creatorId, rideId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (ride.rows[0].status !== "LOCKED") throw httpErr("Ride must be LOCKED to complete", 400);

    const result = await pool.query(
        `UPDATE rides SET status = 'COMPLETED', completed_at = NOW()
         WHERE id = $1 RETURNING *`,
        [rideId]
    );
    return result.rows[0];
};

// ── Join Request ──────────────────────────────────────────────────

exports.joinRide = async (userId, rideId, body) => {
    const { pickup_lat, pickup_lng } = body || {};

    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (ride.rows[0].status !== "OPEN") throw httpErr("Ride is not open for joining", 400);
    if (String(ride.rows[0].creator_id).toLowerCase() === String(userId).toLowerCase()) throw httpErr("You cannot join your own ride", 400);

    const approvedCount = await pool.query(
        `SELECT COUNT(*) FROM ride_passengers WHERE ride_id = $1 AND status = 'approved'`,
        [rideId]
    );
    if (parseInt(approvedCount.rows[0].count) >= ride.rows[0].max_passengers)
        throw httpErr("Ride is full", 400);

    if (ride.rows[0].gender_preference !== "any") {
        const user = await pool.query(`SELECT gender FROM users WHERE id = $1`, [userId]);
        const userGender = user.rows[0]?.gender;
        // Only block if the user has explicitly set a gender AND it doesn't match
        if (userGender && userGender !== ride.rows[0].gender_preference)
            throw httpErr(`This ride is ${ride.rows[0].gender_preference}-only`, 403);
    }

    if (ride.rows[0].community_only) {
        const [creator, joiner] = await Promise.all([
            pool.query(`SELECT community_tag FROM users WHERE id = $1`, [ride.rows[0].creator_id]),
            pool.query(`SELECT community_tag FROM users WHERE id = $1`, [userId])
        ]);
        if (!creator.rows[0]?.community_tag || !joiner.rows[0]?.community_tag || creator.rows[0].community_tag.toLowerCase() !== joiner.rows[0].community_tag.toLowerCase())
            throw httpErr("This ride is restricted to the creator's community", 403);
    }

    if (pickup_lat && pickup_lng && ride.rows[0].route_geometry) {
        const nearby = await pool.query(
            `SELECT ST_DWithin(
                r.route_geometry,
                ST_MakePoint($2, $1)::geography,
                500
             ) AS on_route
             FROM rides r WHERE r.id = $3`,
            [pickup_lat, pickup_lng, rideId]
        );
        if (!nearby.rows[0]?.on_route)
            throw httpErr("Your pickup location is not within 500m of this ride's route", 400);
    }

    const existing = await pool.query(
        `SELECT status FROM ride_passengers WHERE ride_id = $1 AND user_id = $2`,
        [rideId, userId]
    );
    if (existing.rows[0]) {
        if (existing.rows[0].status === "pending") throw httpErr("You already have a pending request", 409);
        if (existing.rows[0].status === "approved") throw httpErr("You are already on this ride", 409);
    }

    const result = await pool.query(
        `INSERT INTO ride_passengers (ride_id, user_id, pickup_lat, pickup_lng)
         VALUES ($1, $2, $3, $4)
         ON CONFLICT (ride_id, user_id)
         DO UPDATE SET status = 'pending', pickup_lat = $3, pickup_lng = $4, resolved_at = NULL
         RETURNING *`,
        [rideId, userId, pickup_lat, pickup_lng]
    );
    return result.rows[0];
};

// ── Leave Ride ────────────────────────────────────────────────────

exports.leaveRide = async (userId, rideId) => {
    const result = await pool.query(
        `UPDATE ride_passengers
         SET status = 'left', resolved_at = NOW()
         WHERE ride_id = $1 AND user_id = $2
           AND status IN ('pending', 'approved')
         RETURNING *`,
        [rideId, userId]
    );
    if (result.rowCount === 0) throw httpErr("No active join request found", 404);
    await recalculateFare(rideId);
    return result.rows[0];
};

// ── Get Join Requests (creator only) ─────────────────────────────

exports.getJoinRequests = async (creatorId, rideId) => {
    const ride = await pool.query(`SELECT creator_id FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);

    const result = await pool.query(
        `SELECT rp.id, rp.status, rp.pickup_lat, rp.pickup_lng, rp.requested_at,
                u.id AS user_id, u.full_name, u.trust_score,
                u.nid_status, u.profile_photo_url, u.gender, u.community_tag
         FROM ride_passengers rp
         JOIN users u ON u.id = rp.user_id
         WHERE rp.ride_id = $1
         ORDER BY rp.requested_at ASC`,
        [rideId]
    );
    return result.rows;
};

// ── Approve Join Request ──────────────────────────────────────────

exports.approveJoinRequest = async (creatorId, rideId, reqId) => {
    const ride = await pool.query(`SELECT * FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);
    if (ride.rows[0].status !== "OPEN") throw httpErr("Ride is no longer open", 400);

    const approvedCount = await pool.query(
        `SELECT COUNT(*) FROM ride_passengers WHERE ride_id = $1 AND status = 'approved'`,
        [rideId]
    );
    if (parseInt(approvedCount.rows[0].count) >= ride.rows[0].max_passengers)
        throw httpErr("Ride is full — cannot approve more passengers", 400);

    const result = await pool.query(
        `UPDATE ride_passengers
         SET status = 'approved', resolved_at = NOW()
         WHERE id = $1 AND ride_id = $2 AND status = 'pending'
         RETURNING *`,
        [reqId, rideId]
    );
    if (result.rowCount === 0) throw httpErr("Join request not found or already resolved", 404);

    await recalculateFare(rideId);
    return result.rows[0];
};

// ── Reject Join Request ───────────────────────────────────────────

exports.rejectJoinRequest = async (creatorId, rideId, reqId) => {
    const ride = await pool.query(`SELECT creator_id FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (String(ride.rows[0].creator_id).toLowerCase() !== String(creatorId).toLowerCase()) throw httpErr("Not your ride", 403);

    const result = await pool.query(
        `UPDATE ride_passengers
         SET status = 'rejected', resolved_at = NOW()
         WHERE id = $1 AND ride_id = $2 AND status = 'pending'
         RETURNING *`,
        [reqId, rideId]
    );
    if (result.rowCount === 0) throw httpErr("Join request not found or already resolved", 404);
    return result.rows[0];
};

// ── Rate Ride ─────────────────────────────────────────────────────

exports.rateRide = async (raterId, rideId, body) => {
    const { ratings } = body;
    if (!Array.isArray(ratings) || ratings.length === 0)
        throw httpErr("ratings must be a non-empty array");
    const ride = await pool.query(`SELECT status FROM rides WHERE id = $1`, [rideId]);
    if (!ride.rows[0]) throw httpErr("Ride not found", 404);
    if (ride.rows[0].status !== "COMPLETED") throw httpErr("Can only rate a COMPLETED ride", 400);

    const participated = await pool.query(
        `SELECT 1 FROM ride_passengers WHERE ride_id = $1 AND user_id = $2 AND status = 'approved'
         UNION
         SELECT 1 FROM rides WHERE id = $1 AND creator_id = $2`,
        [rideId, raterId]
    );
    if (participated.rows.length === 0) throw httpErr("You did not participate in this ride", 403);

    const results = [];
    for (const { rated_user_id, score } of ratings) {
        if (!rated_user_id || !score) continue;
        if (rated_user_id === raterId) continue;

        try {
            const r = await pool.query(
                `INSERT INTO ride_ratings (ride_id, rater_id, rated_user_id, score)
                 VALUES ($1, $2, $3, $4)
                 ON CONFLICT (ride_id, rater_id, rated_user_id) DO NOTHING
                 RETURNING *`,
                [rideId, raterId, rated_user_id, score]
            );
            results.push(r.rows[0]);

            // Recompute trust score for rated user (average of last 20)
            await pool.query(
                `UPDATE users
                 SET trust_score = (
                     SELECT ROUND(AVG(score) * 20)
                     FROM (
                         SELECT score FROM ride_ratings
                         WHERE rated_user_id = $1
                         ORDER BY created_at DESC
                         LIMIT 20
                     ) sub
                 ),
                 needs_review = (
                     SELECT ROUND(AVG(score) * 20) < 20
                     FROM (
                         SELECT score FROM ride_ratings
                         WHERE rated_user_id = $1
                         ORDER BY created_at DESC
                         LIMIT 20
                     ) sub
                 )
                 WHERE id = $1`,
                [rated_user_id]
            );
        } catch (_) {
            // Skip on conflict (duplicate rating)
        }
    }

    return { rated: results.length };
};
