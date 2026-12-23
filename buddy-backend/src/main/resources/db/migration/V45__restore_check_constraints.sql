-- V45: Restore CHECK constraints skipped when TiDB enforcement was disabled.
-- All existing records were validated before this migration.
-- TiDB global variable tidb_enable_check_constraint must remain ON.






ALTER TABLE topic_resources
    ADD CONSTRAINT chk_topic_resources_type
    CHECK (resource_type IN ('VIDEO', 'ARTICLE', 'DOCUMENT', 'NOTES', 'OTHER'));

ALTER TABLE questions
    ADD CONSTRAINT chk_questions_type
    CHECK (question_type IN ('MCQ', 'SHORT_ANSWER', 'LONG_ANSWER', 'CODING', 'DESCRIPTIVE'));

ALTER TABLE questions
    ADD CONSTRAINT chk_questions_difficulty
    CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD'));

ALTER TABLE questions
    ADD CONSTRAINT chk_questions_source
    CHECK (source_type IN ('QUESTION_BANK', 'PYQ'));

ALTER TABLE questions
    ADD CONSTRAINT chk_questions_marks
    CHECK (marks > 0);

ALTER TABLE pyq_details
    ADD CONSTRAINT chk_pyq_exam_year
    CHECK (exam_year >= 1900);

ALTER TABLE students
    ADD CONSTRAINT chk_students_cgpa
    CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 10));

ALTER TABLE students
    ADD CONSTRAINT chk_students_graduation_year
    CHECK (graduation_year >= 2000);

ALTER TABLE student_topic_progress
    ADD CONSTRAINT chk_student_topic_progress_status
    CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED'));

ALTER TABLE student_topic_progress
    ADD CONSTRAINT chk_student_topic_progress_percentage
    CHECK (progress_percentage BETWEEN 0 AND 100);

ALTER TABLE student_question_attempts
    ADD CONSTRAINT chk_student_question_attempts_number
    CHECK (attempt_number >= 1);

ALTER TABLE student_question_attempts
    ADD CONSTRAINT chk_student_question_attempts_time
    CHECK (time_taken_seconds IS NULL OR time_taken_seconds >= 0);

ALTER TABLE student_question_attempts
    ADD CONSTRAINT chk_student_question_attempts_marks
    CHECK (marks_obtained IS NULL OR marks_obtained >= 0);

ALTER TABLE roadmaps
    ADD CONSTRAINT chk_roadmaps_version
    CHECK (version >= 1);

ALTER TABLE skills
    ADD CONSTRAINT chk_skills_category
    CHECK (category IN ('LANGUAGE', 'FRAMEWORK', 'LIBRARY', 'DATABASE', 'TOOL', 'CONCEPT', 'PLATFORM'));

ALTER TABLE roadmap_skills
    ADD CONSTRAINT chk_roadmap_skills_sequence
    CHECK (sequence_order >= 1);

ALTER TABLE student_skills
    ADD CONSTRAINT chk_student_skills_status
    CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED'));

ALTER TABLE student_skills
    ADD CONSTRAINT chk_student_skills_percentage
    CHECK (progress_percentage BETWEEN 0 AND 100);

ALTER TABLE student_skills
    ADD CONSTRAINT chk_student_skills_proficiency
    CHECK (proficiency_level IS NULL OR proficiency_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED'));

ALTER TABLE student_skills
    ADD CONSTRAINT chk_student_skills_source
    CHECK (source IN ('SELF_REPORTED', 'ACADEMIC', 'PROJECT', 'ASSESSMENT', 'VERIFIED_EVIDENCE'));

ALTER TABLE topic_skill_mappings
    ADD CONSTRAINT chk_topic_skill_mappings_weight
    CHECK (weight_percentage > 0 AND weight_percentage <= 100);

ALTER TABLE skill_evidence
    ADD CONSTRAINT chk_skill_evidence_type
    CHECK (evidence_type IN ('ACADEMIC', 'PROJECT', 'ASSESSMENT', 'GITHUB', 'CERTIFICATION', 'MANUAL'));

ALTER TABLE skill_evidence
    ADD CONSTRAINT chk_skill_evidence_verification
    CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'));

ALTER TABLE opportunities
    ADD CONSTRAINT chk_opportunities_type
    CHECK (opportunity_type IN ('INTERNSHIP', 'JOB', 'HACKATHON', 'SCHOLARSHIP', 'COMPETITION', 'OTHER'));

ALTER TABLE opportunities
    ADD CONSTRAINT chk_opportunities_work_mode
    CHECK (work_mode IS NULL OR work_mode IN ('ONSITE', 'REMOTE', 'HYBRID'));

ALTER TABLE opportunities
    ADD CONSTRAINT chk_opportunities_cgpa
    CHECK (min_cgpa IS NULL OR (min_cgpa >= 0 AND min_cgpa <= 10));

ALTER TABLE opportunities
    ADD CONSTRAINT chk_opportunities_grad_year
    CHECK (target_grad_year IS NULL OR target_grad_year >= 2000);

ALTER TABLE applications
    ADD CONSTRAINT chk_applications_status
    CHECK (status IN ('APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW', 'SELECTED', 'REJECTED', 'WITHDRAWN'));

ALTER TABLE goals
    ADD CONSTRAINT chk_goals_type
    CHECK (goal_type IN ('ACADEMIC', 'CAREER', 'SKILL', 'PROJECT', 'PERSONAL', 'OTHER'));

ALTER TABLE goals
    ADD CONSTRAINT chk_goals_status
    CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'));

ALTER TABLE milestones
    ADD CONSTRAINT chk_milestones_sequence
    CHECK (sequence_number >= 1);

-- V44's corrected milestone rule, including CANCELLED.
ALTER TABLE milestones
    ADD CONSTRAINT chk_milestones_status
    CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'));

ALTER TABLE tasks
    ADD CONSTRAINT chk_tasks_priority
    CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH'));

ALTER TABLE tasks
    ADD CONSTRAINT chk_tasks_status
    CHECK (status IN ('TODO', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'));

ALTER TABLE revisions
    ADD CONSTRAINT chk_revisions_number
    CHECK (revision_number >= 1);

ALTER TABLE revisions
    ADD CONSTRAINT chk_revisions_status
    CHECK (status IN ('SCHEDULED', 'COMPLETED', 'MISSED'));


ALTER TABLE projects
    ADD CONSTRAINT chk_projects_status
    CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ON_HOLD'));

ALTER TABLE projects
    ADD CONSTRAINT chk_projects_dates
    CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date);
