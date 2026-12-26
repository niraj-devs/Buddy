ALTER TABLE roadmap_skills
    ADD COLUMN stage VARCHAR(20) NOT NULL DEFAULT 'BEGINNER';

CREATE TABLE roadmap_projects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    roadmap_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    stage VARCHAR(20) NOT NULL,
    sequence_order INT NOT NULL,
    expected_outcome TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_roadmap_projects PRIMARY KEY (id),
    CONSTRAINT uk_roadmap_projects_roadmap_order
        UNIQUE (roadmap_id, sequence_order),
    CONSTRAINT fk_roadmap_projects_roadmap
        FOREIGN KEY (roadmap_id)
        REFERENCES roadmaps(id)
        ON DELETE CASCADE
);

CREATE TABLE roadmap_resources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    roadmap_skill_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    url VARCHAR(1000) NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    sequence_order INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_roadmap_resources PRIMARY KEY (id),
    CONSTRAINT uk_roadmap_resources_skill_order
        UNIQUE (roadmap_skill_id, sequence_order),
    CONSTRAINT fk_roadmap_resources_roadmap_skill
        FOREIGN KEY (roadmap_skill_id)
        REFERENCES roadmap_skills(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_roadmap_projects_roadmap_stage
    ON roadmap_projects (roadmap_id, stage);

CREATE INDEX idx_roadmap_resources_skill
    ON roadmap_resources (roadmap_skill_id);
