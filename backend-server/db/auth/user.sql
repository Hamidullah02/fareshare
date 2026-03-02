CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    firebase_uid TEXT UNIQUE NOT NULL,
    phone_number TEXT UNIQUE NOT NULL,
    full_name TEXT,
    gender VARCHAR(10) CHECK (gender IN ('male','female','other')),
    date_of_birth DATE,
    profile_photo_url TEXT,
    nid_number TEXT,
    nid_front_url TEXT,
    nid_back_url TEXT,
    selfie_url TEXT,
    nid_status VARCHAR(15) DEFAULT 'pending' CHECK (nid_status IN ('pending','verified','rejected')),
    trust_score FLOAT DEFAULT 5.0,
    total_ratings INT DEFAULT 0,
    rating_sum INT DEFAULT 0,
    is_blocked BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);
