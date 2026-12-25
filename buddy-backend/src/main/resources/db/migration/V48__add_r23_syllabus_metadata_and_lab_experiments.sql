ALTER TABLE subjects
    ADD COLUMN regulation VARCHAR(10) NULL,
    ADD COLUMN category VARCHAR(30) NULL,
    ADD COLUMN subject_type VARCHAR(20) NULL,
    ADD COLUMN elective_group VARCHAR(30) NULL,
    ADD COLUMN elective_alternative VARCHAR(30) NULL,
    ADD COLUMN verification_status VARCHAR(30) NULL,
    ADD COLUMN source_filename VARCHAR(255) NULL,
    ADD COLUMN course_structure_page INT NULL,
    ADD COLUMN detailed_syllabus_page INT NULL,
    ADD COLUMN source_subject_code VARCHAR(30) NULL,
    ADD COLUMN code_generated BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_subjects_regulation_type
    ON subjects (regulation, subject_type);

CREATE TABLE lab_experiments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    subject_id BIGINT NOT NULL,
    experiment_number SMALLINT NOT NULL,
    title TEXT NOT NULL,

    CONSTRAINT pk_lab_experiments
        PRIMARY KEY (id),

    CONSTRAINT uk_lab_experiments_subject_number
        UNIQUE (subject_id, experiment_number),

    CONSTRAINT fk_lab_experiments_subject
        FOREIGN KEY (subject_id)
        REFERENCES subjects(id)
        ON DELETE CASCADE
);
