/**
 * Seed script — inserts dummy users and rides for frontend testing.
 * Usage: node db/seed.js
 *
 * Safe to re-run: uses ON CONFLICT DO NOTHING for users.
 */
require("dotenv").config();
const { Pool } = require("pg");

const pool = new Pool({
    connectionString: process.env.DB_URL,
    ssl: { rejectUnauthorized: false },
});

// ── Encoded polylines (straight two-point lines between Dhaka area locations)
// Generated with the same encodeStraightLine() logic from the Android app
function encodePolyline(points) {
    function encodeVal(v) {
        let e = Math.round(v * 1e5);
        e <<= 1;
        if (e < 0) e = ~e;
        let result = "";
        while (e >= 0x20) {
            result += String.fromCharCode((0x20 | (e & 0x1f)) + 63);
            e >>= 5;
        }
        result += String.fromCharCode(e + 63);
        return result;
    }
    let prevLat = 0, prevLng = 0, out = "";
    for (const [lat, lng] of points) {
        const iLat = Math.round(lat * 1e5), iLng = Math.round(lng * 1e5);
        out += encodeVal((iLat - prevLat) / 1e5) + encodeVal((iLng - prevLng) / 1e5);
        prevLat = iLat; prevLng = iLng;
    }
    return out;
}

async function seed() {
    console.log("🌱 Seeding dummy data...\n");

    // ── 1. Dummy users ───────────────────────────────────────────────────────
    const userSql = `
    INSERT INTO users (firebase_uid, phone_number, full_name, gender, nid_status, trust_score)
    VALUES
      ('seed_uid_001', '+8801711000001', 'Rahim Hossain',   'male',   'verified', 4.8),
      ('seed_uid_002', '+8801711000002', 'Fatema Begum',    'female', 'verified', 4.5),
      ('seed_uid_003', '+8801711000003', 'Karim Uddin',     'male',   'verified', 4.2),
      ('seed_uid_004', '+8801711000004', 'Sumaiya Islam',   'female', 'pending',  5.0),
      ('seed_uid_005', '+8801711000005', 'Nabil Chowdhury', 'male',   'verified', 3.9),
      ('seed_uid_006', '+8801711000006', 'Riya Das',        'female', 'verified', 4.7)
    ON CONFLICT (firebase_uid) DO NOTHING
    RETURNING id, full_name;
  `;
    const { rows: users } = await pool.query(userSql);

    if (users.length === 0) {
        console.log("⚠️  Users already exist — fetching existing seed users...");
    } else {
        console.log(`✅ Inserted ${users.length} users:`);
        users.forEach(u => console.log(`   • ${u.full_name} (${u.id})`));
    }

    // Re-fetch all seed users so we have their IDs even on re-run
    const { rows: allUsers } = await pool.query(
        "SELECT id, full_name FROM users WHERE firebase_uid LIKE 'seed_uid_%' ORDER BY created_at"
    );
    if (allUsers.length < 3) {
        console.error("❌ Could not find enough seed users. Aborting.");
        process.exit(1);
    }
    const [u1, u2, u3, u4, u5, u6] = allUsers;

    // ── 2. Rides (all in/around Dhaka, scheduled in the future) ─────────────
    // scheduled_at set to tomorrow onwards so they pass the "must be future" check
    const tomorrow = new Date(Date.now() + 24 * 3600 * 1000).toISOString();
    const day2 = new Date(Date.now() + 48 * 3600 * 1000).toISOString();
    const day3 = new Date(Date.now() + 72 * 3600 * 1000).toISOString();
    const day4 = new Date(Date.now() + 96 * 3600 * 1000).toISOString();
    const day5 = new Date(Date.now() + 120 * 3600 * 1000).toISOString();

    const rides = [
        {
            creator_id: u1.id,
            pickup_lat: 23.8103, pickup_lng: 90.4125,
            destination_lat: 23.7272, destination_lng: 90.3998,
            pickup_address: "Uttara, Dhaka",
            destination_address: "Dhanmondi, Dhaka",
            vehicle_type: "CNG",
            max_passengers: 2,
            scheduled_at: tomorrow,
            estimated_fare: 200,
            fare_per_person: 100,
            gender_preference: "any",
            community_only: false,
            notes: "Leaving from Uttara Sector 7",
            polyline: encodePolyline([[23.8103, 90.4125], [23.7272, 90.3998]]),
        },
        {
            creator_id: u2.id,
            pickup_lat: 23.7461, pickup_lng: 90.3742,
            destination_lat: 23.7945, destination_lng: 90.4078,
            pickup_address: "Mirpur 10, Dhaka",
            destination_address: "Banani, Dhaka",
            vehicle_type: "Car",
            max_passengers: 3,
            scheduled_at: day2,
            estimated_fare: 300,
            fare_per_person: 100,
            gender_preference: "female",
            community_only: false,
            notes: "Female passengers only, AC car",
            polyline: encodePolyline([[23.7461, 90.3742], [23.7945, 90.4078]]),
        },
        {
            creator_id: u3.id,
            pickup_lat: 23.7645, pickup_lng: 90.3896,
            destination_lat: 23.8223, destination_lng: 90.3654,
            pickup_address: "Agargaon, Dhaka",
            destination_address: "Diabari, Uttara",
            vehicle_type: "CNG",
            max_passengers: 2,
            scheduled_at: tomorrow,
            estimated_fare: 180,
            fare_per_person: 90,
            gender_preference: "any",
            community_only: false,
            notes: null,
            polyline: encodePolyline([[23.7645, 90.3896], [23.8223, 90.3654]]),
        },
        {
            creator_id: u4.id,
            pickup_lat: 23.7279, pickup_lng: 90.4189,
            destination_lat: 23.7934, destination_lng: 90.4037,
            pickup_address: "Moghbazar, Dhaka",
            destination_address: "Gulshan 2, Dhaka",
            vehicle_type: "Bike",
            max_passengers: 1,
            scheduled_at: day3,
            estimated_fare: 120,
            fare_per_person: 120,
            gender_preference: "any",
            community_only: false,
            notes: "Please carry your helmet",
            polyline: encodePolyline([[23.7279, 90.4189], [23.7934, 90.4037]]),
        },
        {
            creator_id: u5.id,
            pickup_lat: 23.6850, pickup_lng: 90.3563,
            destination_lat: 23.7272, destination_lng: 90.3998,
            pickup_address: "Mohammadpur, Dhaka",
            destination_address: "Dhanmondi 27, Dhaka",
            vehicle_type: "Rickshaw",
            max_passengers: 2,
            scheduled_at: day2,
            estimated_fare: 80,
            fare_per_person: 40,
            gender_preference: "any",
            community_only: false,
            notes: "Early morning ride",
            polyline: encodePolyline([[23.6850, 90.3563], [23.7272, 90.3998]]),
        },
        {
            creator_id: u6.id,
            pickup_lat: 23.8769, pickup_lng: 90.3848,
            destination_lat: 23.8103, destination_lng: 90.4125,
            pickup_address: "Gazipur City, Dhaka",
            destination_address: "Uttara, Dhaka",
            vehicle_type: "Car",
            max_passengers: 4,
            scheduled_at: day4,
            estimated_fare: 500,
            fare_per_person: 125,
            gender_preference: "any",
            community_only: false,
            notes: "Going to Uttara for office, AC sedan",
            polyline: encodePolyline([[23.8769, 90.3848], [23.8103, 90.4125]]),
        },
        {
            creator_id: u1.id,
            pickup_lat: 23.7272, pickup_lng: 90.3998,
            destination_lat: 23.6850, destination_lng: 90.3563,
            pickup_address: "Dhanmondi, Dhaka",
            destination_address: "Mohammadpur, Dhaka",
            vehicle_type: "EasyBike",
            max_passengers: 3,
            scheduled_at: day5,
            estimated_fare: 150,
            fare_per_person: 50,
            gender_preference: "any",
            community_only: false,
            notes: null,
            polyline: encodePolyline([[23.7272, 90.3998], [23.6850, 90.3563]]),
        },
    ];

    console.log("\n🚗 Inserting rides...");
    let rideIds = [];

    for (const r of rides) {
        const geometryWkt = `LINESTRING(${r.pickup_lng} ${r.pickup_lat}, ${r.destination_lng} ${r.destination_lat})`;
        const { rows } = await pool.query(
            `INSERT INTO rides (
        creator_id, pickup_lat, pickup_lng, destination_lat, destination_lng,
        pickup_address, destination_address, route_geometry, encoded_polyline,
        scheduled_at, vehicle_type, max_passengers, community_only,
        gender_preference, notes, estimated_fare, fare_per_person, status
      ) VALUES (
        $1,$2,$3,$4,$5,$6,$7,
        ST_GeogFromText('${geometryWkt}'),
        $8,$9,$10,$11,$12,$13,$14,$15,$16,'OPEN'
      ) RETURNING id`,
            [
                r.creator_id, r.pickup_lat, r.pickup_lng, r.destination_lat, r.destination_lng,
                r.pickup_address, r.destination_address, r.polyline,
                r.scheduled_at, r.vehicle_type, r.max_passengers, r.community_only,
                r.gender_preference, r.notes, r.estimated_fare, r.fare_per_person,
            ]
        );
        rideIds.push(rows[0].id);
        console.log(`   ✅ ${r.vehicle_type}: ${r.pickup_address} → ${r.destination_address}`);
    }

    // ── 3. Add a couple of approved passengers to ride #1 ───────────────────
    if (u2 && u3) {
        await pool.query(
            `INSERT INTO ride_passengers (ride_id, user_id, pickup_lat, pickup_lng, status)
       VALUES ($1, $2, $3, $4, 'approved')
       ON CONFLICT (ride_id, user_id) DO NOTHING`,
            [rideIds[0], u2.id, 23.8103, 90.4125]
        );
        console.log(`\n👥 Added ${u2.full_name} as approved passenger on ride 1`);
    }

    console.log("\n🎉 Seed complete! Database ready for frontend testing.");
    await pool.end();
}

seed().catch(err => {
    console.error("Seed failed:", err.message);
    process.exit(1);
});
