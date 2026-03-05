-- Phase 1 User Extension: community_tag, profile_complete, FCM token, role, suspensions
ALTER TABLE users
  ADD COLUMN IF NOT EXISTS community_tag     TEXT,
  ADD COLUMN IF NOT EXISTS profile_complete  BOOLEAN DEFAULT false,
  ADD COLUMN IF NOT EXISTS fcm_token         TEXT,
  ADD COLUMN IF NOT EXISTS role              VARCHAR(10) DEFAULT 'user',
  ADD COLUMN IF NOT EXISTS needs_review      BOOLEAN DEFAULT false,
  ADD COLUMN IF NOT EXISTS suspended_at      TIMESTAMP,
  ADD COLUMN IF NOT EXISTS suspension_reason TEXT;
