-- Migration: Upgrade password_resets for Gmail 6-digit OTP + Single-Use Reset Grant flow
-- Preserves all existing tables and user/scan/report data.

ALTER TABLE password_resets
  MODIFY COLUMN token VARCHAR(64) NULL,
  ADD COLUMN IF NOT EXISTS otp_hash VARCHAR(64) NULL AFTER token,
  ADD COLUMN IF NOT EXISTS code_hash VARCHAR(64) NULL AFTER otp_hash,
  ADD COLUMN IF NOT EXISTS otp_expires_at DATETIME NULL AFTER expires_at,
  ADD COLUMN IF NOT EXISTS resend_available_at DATETIME NULL AFTER otp_expires_at,
  ADD COLUMN IF NOT EXISTS verified_at DATETIME NULL AFTER resend_available_at,
  ADD COLUMN IF NOT EXISTS reset_grant_hash VARCHAR(64) NULL AFTER verified_at,
  ADD COLUMN IF NOT EXISTS reset_grant_expires_at DATETIME NULL AFTER reset_grant_hash,
  ADD COLUMN IF NOT EXISTS attempts INT NOT NULL DEFAULT 0 AFTER used;

CREATE INDEX idx_pr_email_used ON password_resets (email, used);
CREATE INDEX idx_pr_grant_hash ON password_resets (reset_grant_hash);
