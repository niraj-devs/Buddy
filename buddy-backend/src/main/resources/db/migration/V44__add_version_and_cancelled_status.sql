-- V41: Add version columns for optimistic locking and fix constraints
-- Issue #23: Optimistic locking version columns
-- Issue #1/#6: CANCELLED status for milestones (DB CHECK constraint missing it)

-- Add version column to goals
ALTER TABLE goals
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;

-- Add version column to milestones
ALTER TABLE milestones
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;

-- Add version column to tasks
ALTER TABLE tasks
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;

-- Fix milestone status CHECK constraint to include CANCELLED
-- MySQL: drop and recreate CHECK constraint
ALTER TABLE milestones
    DROP CHECK chk_milestones_status;

ALTER TABLE milestones
    ADD CONSTRAINT chk_milestones_status
    CHECK (
        status IN (
            'NOT_STARTED',
            'IN_PROGRESS',
            'COMPLETED',
            'CANCELLED'
        )
    );

-- Fix tasks milestone_id to allow NULL for personal tasks (Issue #38 feature)
ALTER TABLE tasks
    MODIFY COLUMN milestone_id BIGINT NULL;

-- Add updated_at column to revisions (matches @PreUpdate lifecycle)
ALTER TABLE revisions
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- Add version column to revisions
ALTER TABLE revisions
    ADD COLUMN version BIGINT NOT NULL DEFAULT 1;
