-- Add columns for source tracking
ALTER TABLE opportunities
ADD COLUMN source VARCHAR(50) NULL,
ADD COLUMN source_id VARCHAR(100) NULL,
ADD COLUMN last_refreshed_at TIMESTAMP NULL;

-- Add unique constraint to prevent duplicate external opportunities
ALTER TABLE opportunities
ADD CONSTRAINT uk_opportunity_source_source_id UNIQUE (source, source_id);