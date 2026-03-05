-- Enable PostGIS (Supabase already has it but safe to run again)
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS rides (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id          UUID REFERENCES users(id) ON DELETE CASCADE,

    -- Route
    pickup_lat          DOUBLE PRECISION NOT NULL,
    pickup_lng          DOUBLE PRECISION NOT NULL,
    destination_lat     DOUBLE PRECISION NOT NULL,
    destination_lng     DOUBLE PRECISION NOT NULL,
    pickup_address      TEXT NOT NULL,
    destination_address TEXT NOT NULL,

    -- PostGIS geometry for route-proximity matching
    route_geometry      GEOGRAPHY(LINESTRING, 4326),
    encoded_polyline    TEXT,

    -- Settings
    scheduled_at        TIMESTAMP NOT NULL,
    vehicle_type        VARCHAR(20) NOT NULL
                            CHECK (vehicle_type IN ('CNG', 'Bike', 'Car', 'Rickshaw', 'EasyBike')),
    max_passengers      INT DEFAULT 2 CHECK (max_passengers BETWEEN 1 AND 4),
    community_only      BOOLEAN DEFAULT false,
    gender_preference   VARCHAR(10) DEFAULT 'any'
                            CHECK (gender_preference IN ('any', 'male', 'female')),
    notes               TEXT,

    -- Finance
    estimated_fare      INT NOT NULL,
    fare_per_person     INT,

    -- Lifecycle
    status              VARCHAR(20) DEFAULT 'OPEN'
                            CHECK (status IN ('OPEN', 'ACTIVE', 'LOCKED', 'COMPLETED', 'CANCELLED')),
    created_at          TIMESTAMP DEFAULT NOW(),
    locked_at           TIMESTAMP,
    completed_at        TIMESTAMP,
    cancelled_at        TIMESTAMP
);

-- Spatial index for fast ST_DWithin queries
CREATE INDEX IF NOT EXISTS rides_route_gix ON rides USING GIST (route_geometry);

-- ── Passengers (join requests) ────────────────────────────────────

CREATE TABLE IF NOT EXISTS ride_passengers (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ride_id      UUID REFERENCES rides(id) ON DELETE CASCADE,
    user_id      UUID REFERENCES users(id) ON DELETE CASCADE,
    pickup_lat   DOUBLE PRECISION,
    pickup_lng   DOUBLE PRECISION,
    status       VARCHAR(15) DEFAULT 'pending'
                     CHECK (status IN ('pending', 'approved', 'rejected', 'left')),
    requested_at TIMESTAMP DEFAULT NOW(),
    resolved_at  TIMESTAMP,
    UNIQUE(ride_id, user_id)
);

-- ── Ratings ───────────────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS ride_ratings (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ride_id        UUID REFERENCES rides(id),
    rater_id       UUID REFERENCES users(id),
    rated_user_id  UUID REFERENCES users(id),
    score          INT CHECK (score BETWEEN 1 AND 5),
    created_at     TIMESTAMP DEFAULT NOW(),
    UNIQUE(ride_id, rater_id, rated_user_id)
);
