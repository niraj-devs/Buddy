ALTER TABLE skill_evidence
    ADD COLUMN reviewed_by_user_id BIGINT NULL,
    ADD COLUMN reviewed_at TIMESTAMP NULL,
    ADD COLUMN review_note TEXT NULL;

ALTER TABLE skill_evidence
    ADD CONSTRAINT fk_skill_evidence_reviewer
        FOREIGN KEY (reviewed_by_user_id)
        REFERENCES users(id)
        ON DELETE SET NULL;