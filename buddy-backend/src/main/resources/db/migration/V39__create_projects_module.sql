CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    repository_url VARCHAR(1000),
    live_demo_url VARCHAR(1000),
    start_date DATE,
    end_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_projects PRIMARY KEY (id),

    CONSTRAINT chk_projects_status
        CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ON_HOLD')),

    CONSTRAINT chk_projects_dates
        CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),

    CONSTRAINT fk_projects_student
        FOREIGN KEY (student_id)
        REFERENCES students(id)
        ON DELETE CASCADE
);

ALTER TABLE skill_evidence
    ADD COLUMN project_id BIGINT NULL;

ALTER TABLE skill_evidence
    ADD CONSTRAINT fk_skill_evidence_project
        FOREIGN KEY (project_id)
        REFERENCES projects(id)
        ON DELETE CASCADE;

CREATE UNIQUE INDEX uk_skill_evidence_project_skill
    ON skill_evidence(project_id, skill_id);