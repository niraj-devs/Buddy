ALTER TABLE subjects
    DROP CHECK chk_subjects_credits;

ALTER TABLE subjects
    ADD CONSTRAINT chk_subjects_credits
    CHECK (credits >= 0);
