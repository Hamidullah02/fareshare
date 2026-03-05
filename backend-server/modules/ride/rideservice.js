const pool = require("../../config/db");

exports.createRide = async (userId, rideData) => {
    const { start_location, end_location, start_time, end_time, seats, price, description } = rideData;
    const query = `
        INSERT INTO rides (user_id, start_location, end_location, start_time, end_time, seats, price, description)
        VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
        RETURNING *;
    `;
    const values = [userId, start_location, end_location, start_time, end_time, seats, price, description];
    const result = await pool.query(query, values);
    return result.rows[0];
};

exports.getNearbyRides = async (userId, query) => {
    const { lat, lng, radius } = query;
    const query = `
        SELECT * FROM rides
        WHERE ST_DWithin(start_location, ST_MakePoint($1, $2), $3)
        AND user_id != $4
        AND status = 'available'
        ORDER BY ST_Distance(start_location, ST_MakePoint($1, $2));
    `;
    const values = [lat, lng, radius, userId];
    const result = await pool.query(query, values);
    return result.rows;
};


exports.getMyRides = async (userId) => {
    const query = `SELECT * FROM rides WHERE user_id=$1`;
    const values = [userId];
    const result = await pool.query(query, values);
    return result.rows;
}


exports.getRideById = async (userId, rideId) => {
    const query = `SELECT * FROM rides WHERE user_id=$1 AND id=$2`;
    const values = [userId, rideId];
    const result = await pool.query(query, values);
    return result.rows[0];
}


exports.updateRide = async (userId, rideId, rideData) => {
    const { start_location, end_location, start_time, end_time, seats, price, description } = rideData;
    const query = `UPDATE rides where user_id=$1 and id=$2 
                    SET start_location=$3,
                    end_location=$4,
                    start_time=$5,
                    end_time=$6,
                    seats=$7,
                    price=$8,
                    description=$9
    RETURNING *;
    `;
    const values = [start_location, end_location, start_time, end_time, seats, price, description];
    const result = await pool.query(query, values);
    return result.rows[0];
}

exports.deleteRide = async()

