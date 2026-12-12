ALTER TABLE students
    ADD COLUMN section_id BIGINT NULL;

ALTER TABLE students
    ADD CONSTRAINT fk_students_section
        FOREIGN KEY (section_id)
        REFERENCES sections(id)
        ON DELETE SET NULL;

CREATE TABLE question_bank_files (
    id BIGINT NOT NULL AUTO_INCREMENT,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(100) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_question_bank_files PRIMARY KEY (id),
    CONSTRAINT uk_question_bank_stored_filename UNIQUE (stored_filename),

    CONSTRAINT fk_question_bank_files_uploader
        FOREIGN KEY (uploaded_by)
        REFERENCES users(id)
);

CREATE TABLE question_bank_allocations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    file_id BIGINT NOT NULL,
    section_id BIGINT NOT NULL,
    allocated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_question_bank_allocations PRIMARY KEY (id),

    CONSTRAINT uk_question_bank_file_section
        UNIQUE (file_id, section_id),

    CONSTRAINT fk_question_bank_allocation_file
        FOREIGN KEY (file_id)
        REFERENCES question_bank_files(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_question_bank_allocation_section
        FOREIGN KEY (section_id)
        REFERENCES sections(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_question_bank_allocations_section
    ON question_bank_allocations(section_id);