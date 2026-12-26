-- 1. Assign Beginner / Intermediate / Advanced stages proportionally.
UPDATE roadmap_skills rs
JOIN (
    SELECT roadmap_id, MAX(sequence_order) AS max_order
    FROM roadmap_skills
    GROUP BY roadmap_id
) totals ON totals.roadmap_id = rs.roadmap_id
SET rs.stage = CASE
    WHEN rs.sequence_order <= CEIL(totals.max_order / 3.0)
        THEN 'BEGINNER'
    WHEN rs.sequence_order <= CEIL(2 * totals.max_order / 3.0)
        THEN 'INTERMEDIATE'
    ELSE 'ADVANCED'
END;

-- 2. Seed practical projects for every career path.
INSERT INTO roadmap_projects
    (roadmap_id, title, description, stage, sequence_order, expected_outcome)
SELECT r.id, p.title, p.description, p.stage, p.sequence_order, p.expected_outcome
FROM (
    SELECT 'Java Backend Developer' AS career_path, 'Build a Student REST API' AS title,
           'Create CRUD APIs using Java, Spring Boot, and MySQL.' AS description,
           'BEGINNER' AS stage, 1 AS sequence_order,
           'A working REST API with database persistence.' AS expected_outcome
    UNION ALL SELECT 'Java Backend Developer', 'Build a Secure Production API',
           'Implement JWT authentication, validation, testing, Docker, and deployment.',
           'ADVANCED', 2, 'A tested and containerized backend service.'
    UNION ALL SELECT 'Java Full Stack Developer', 'Build a Full Stack Task Manager',
           'Create a React frontend connected to Spring Boot APIs.',
           'BEGINNER', 1, 'A working full-stack CRUD application.'
    UNION ALL SELECT 'Java Full Stack Developer', 'Build a Full Stack Campus Platform',
           'Implement authentication, role-based access, testing, and deployment.',
           'ADVANCED', 2, 'A deployed full-stack application.'
    UNION ALL SELECT 'Frontend Developer', 'Build a Responsive Portfolio',
           'Create an accessible responsive portfolio using HTML, CSS, and JavaScript.',
           'BEGINNER', 1, 'A responsive personal portfolio.'
    UNION ALL SELECT 'Frontend Developer', 'Build a Production React Dashboard',
           'Create a tested dashboard with routing, API integration, and state management.',
           'ADVANCED', 2, 'A deployed React dashboard.'
    UNION ALL SELECT 'Python Developer', 'Build a Python CLI Application',
           'Create a command-line application with file handling and validation.',
           'BEGINNER', 1, 'A reusable Python application.'
    UNION ALL SELECT 'Python Developer', 'Build a Tested FastAPI Service',
           'Create database-backed APIs with authentication, tests, and Docker.',
           'ADVANCED', 2, 'A documented and containerized API.'
    UNION ALL SELECT 'Generative AI Engineer', 'Build a Document Q&A Assistant',
           'Create a basic question-answering application using an LLM.',
           'BEGINNER', 1, 'An application that answers questions about documents.'
    UNION ALL SELECT 'Generative AI Engineer', 'Build a RAG Knowledge Assistant',
           'Implement embeddings, vector search, retrieval, evaluation, and an API.',
           'ADVANCED', 2, 'An evaluated retrieval-augmented generation application.'
    UNION ALL SELECT 'Data Analyst', 'Analyze a Public Dataset',
           'Clean and explore a dataset using Python, Pandas, and SQL.',
           'BEGINNER', 1, 'A reproducible exploratory data analysis.'
    UNION ALL SELECT 'Data Analyst', 'Build a Business Intelligence Dashboard',
           'Create an interactive dashboard with KPIs and business insights.',
           'ADVANCED', 2, 'A dashboard with documented business recommendations.'
    UNION ALL SELECT 'DevOps Engineer', 'Containerize a Web Application',
           'Build Docker images and automate testing with GitHub Actions.',
           'BEGINNER', 1, 'A containerized application with automated CI.'
    UNION ALL SELECT 'DevOps Engineer', 'Build a Kubernetes Deployment Pipeline',
           'Deploy an application using Kubernetes, Terraform, and monitoring.',
           'ADVANCED', 2, 'An automated infrastructure and deployment workflow.'
    UNION ALL SELECT 'Cloud Engineer', 'Deploy an Application on AWS',
           'Deploy an application using compute, storage, networking, and IAM.',
           'BEGINNER', 1, 'A publicly accessible cloud application.'
    UNION ALL SELECT 'Cloud Engineer', 'Build Secure Cloud Infrastructure',
           'Provision infrastructure with Terraform, monitoring, and security controls.',
           'ADVANCED', 2, 'Documented and reproducible cloud infrastructure.'
    UNION ALL SELECT 'Android Developer', 'Build a Kotlin Notes App',
           'Create a notes application using Kotlin and Jetpack Compose.',
           'BEGINNER', 1, 'An Android application with local storage.'
    UNION ALL SELECT 'Android Developer', 'Build a Production Android App',
           'Integrate APIs, navigation, coroutines, testing, and release preparation.',
           'ADVANCED', 2, 'A tested Android application ready for release.'
    UNION ALL SELECT 'Cybersecurity Engineer', 'Build a Web Security Lab',
           'Study common web vulnerabilities in a controlled local lab.',
           'BEGINNER', 1, 'A documented security assessment of a test application.'
    UNION ALL SELECT 'Cybersecurity Engineer', 'Create an Incident Response Lab',
           'Practice log analysis, detection, incident handling, and reporting.',
           'ADVANCED', 2, 'An incident response report and detection workflow.'
) p
JOIN career_paths cp ON cp.name = p.career_path
JOIN roadmaps r ON r.career_path_id = cp.id AND r.is_active = 1
WHERE NOT EXISTS (
    SELECT 1 FROM roadmap_projects existing
    WHERE existing.roadmap_id = r.id
      AND existing.sequence_order = p.sequence_order
);

-- 3. Seed official learning resources for roadmap skills.
INSERT INTO roadmap_resources
    (roadmap_skill_id, title, url, resource_type, sequence_order)
SELECT rs.id, CONCAT(m.skill_name, ' - Official Learning Resource'),
       m.url, 'DOCUMENTATION', 1
FROM roadmap_skills rs
JOIN skills s ON s.id = rs.skill_id
JOIN (
    SELECT 'Java' AS skill_name, 'https://dev.java/learn/' AS url
    UNION ALL SELECT 'Object-Oriented Programming', 'https://dev.java/learn/'
    UNION ALL SELECT 'Data Structures and Algorithms', 'https://algs4.cs.princeton.edu/home/'
    UNION ALL SELECT 'SQL', 'https://www.postgresql.org/docs/current/tutorial.html'
    UNION ALL SELECT 'Git', 'https://git-scm.com/doc'
    UNION ALL SELECT 'Maven', 'https://maven.apache.org/guides/'
    UNION ALL SELECT 'JDBC', 'https://docs.oracle.com/javase/tutorial/jdbc/'
    UNION ALL SELECT 'Spring Core', 'https://docs.spring.io/spring-framework/reference/core.html'
    UNION ALL SELECT 'Spring Boot', 'https://docs.spring.io/spring-boot/reference/'
    UNION ALL SELECT 'REST API Development', 'https://developer.mozilla.org/en-US/docs/Web/HTTP'
    UNION ALL SELECT 'Spring Data JPA', 'https://docs.spring.io/spring-data/jpa/reference/'
    UNION ALL SELECT 'Spring Security', 'https://docs.spring.io/spring-security/reference/'
    UNION ALL SELECT 'Testing', 'https://junit.org/junit5/docs/current/user-guide/'
    UNION ALL SELECT 'Docker', 'https://docs.docker.com/get-started/'
    UNION ALL SELECT 'System Design', 'https://github.com/donnemartin/system-design-primer'
    UNION ALL SELECT 'HTML', 'https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content'
    UNION ALL SELECT 'CSS', 'https://developer.mozilla.org/en-US/docs/Web/CSS'
    UNION ALL SELECT 'JavaScript', 'https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide'
    UNION ALL SELECT 'TypeScript', 'https://www.typescriptlang.org/docs/'
    UNION ALL SELECT 'React', 'https://react.dev/learn'
    UNION ALL SELECT 'React Router', 'https://reactrouter.com/start/framework/installation'
    UNION ALL SELECT 'CI/CD', 'https://docs.github.com/en/actions'
    UNION ALL SELECT 'Responsive Web Design', 'https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/CSS_layout/Responsive_Design'
    UNION ALL SELECT 'State Management', 'https://redux-toolkit.js.org/introduction/getting-started'
    UNION ALL SELECT 'API Integration', 'https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API'
    UNION ALL SELECT 'Web Accessibility', 'https://www.w3.org/WAI/fundamentals/accessibility-intro/'
    UNION ALL SELECT 'Frontend Testing', 'https://vitest.dev/guide/'
    UNION ALL SELECT 'Web Performance', 'https://web.dev/learn/performance'
    UNION ALL SELECT 'Build Tools', 'https://vite.dev/guide/'
    UNION ALL SELECT 'Deployment', 'https://render.com/docs'
    UNION ALL SELECT 'Python', 'https://docs.python.org/3/tutorial/'
    UNION ALL SELECT 'Programming Fundamentals', 'https://docs.python.org/3/tutorial/'
    UNION ALL SELECT 'Linux', 'https://linuxjourney.com/'
    UNION ALL SELECT 'FastAPI', 'https://fastapi.tiangolo.com/tutorial/'
    UNION ALL SELECT 'Database Design', 'https://www.postgresql.org/docs/current/ddl.html'
    UNION ALL SELECT 'Linear Algebra', 'https://www.khanacademy.org/math/linear-algebra'
    UNION ALL SELECT 'Statistics', 'https://www.openintro.org/book/os/'
    UNION ALL SELECT 'NumPy', 'https://numpy.org/doc/stable/user/absolute_beginners.html'
    UNION ALL SELECT 'Pandas', 'https://pandas.pydata.org/docs/getting_started/index.html'
    UNION ALL SELECT 'Machine Learning', 'https://scikit-learn.org/stable/user_guide.html'
    UNION ALL SELECT 'Deep Learning', 'https://pytorch.org/tutorials/'
    UNION ALL SELECT 'Neural Networks', 'https://pytorch.org/tutorials/'
    UNION ALL SELECT 'Natural Language Processing', 'https://huggingface.co/learn/nlp-course/'
    UNION ALL SELECT 'Transformers', 'https://huggingface.co/docs/transformers/index'
    UNION ALL SELECT 'Large Language Models', 'https://huggingface.co/learn/llm-course/'
    UNION ALL SELECT 'Prompt Engineering', 'https://platform.openai.com/docs/guides/prompt-engineering'
    UNION ALL SELECT 'Embeddings', 'https://platform.openai.com/docs/guides/embeddings'
    UNION ALL SELECT 'Vector Databases', 'https://github.com/pgvector/pgvector'
    UNION ALL SELECT 'Retrieval-Augmented Generation', 'https://python.langchain.com/docs/tutorials/rag/'
    UNION ALL SELECT 'LangChain', 'https://python.langchain.com/docs/introduction/'
    UNION ALL SELECT 'AI Evaluation', 'https://docs.confident-ai.com/'
    UNION ALL SELECT 'Excel', 'https://support.microsoft.com/en-us/excel'
    UNION ALL SELECT 'Data Cleaning', 'https://pandas.pydata.org/docs/user_guide/missing_data.html'
    UNION ALL SELECT 'Exploratory Data Analysis', 'https://pandas.pydata.org/docs/getting_started/intro_tutorials/'
    UNION ALL SELECT 'Data Visualization', 'https://matplotlib.org/stable/tutorials/'
    UNION ALL SELECT 'Power BI', 'https://learn.microsoft.com/en-us/power-bi/'
    UNION ALL SELECT 'Tableau', 'https://help.tableau.com/'
    UNION ALL SELECT 'Dashboard Design', 'https://learn.microsoft.com/en-us/power-bi/create-reports/'
    UNION ALL SELECT 'Business Analytics', 'https://learn.microsoft.com/en-us/training/'
    UNION ALL SELECT 'Data Storytelling', 'https://www.storytellingwithdata.com/'
    UNION ALL SELECT 'Bash Scripting', 'https://www.gnu.org/software/bash/manual/'
    UNION ALL SELECT 'Computer Networking', 'https://skillsforall.com/'
    UNION ALL SELECT 'GitHub Actions', 'https://docs.github.com/en/actions'
    UNION ALL SELECT 'Kubernetes', 'https://kubernetes.io/docs/tutorials/'
    UNION ALL SELECT 'Terraform', 'https://developer.hashicorp.com/terraform/tutorials'
    UNION ALL SELECT 'Ansible', 'https://docs.ansible.com/ansible/latest/getting_started/'
    UNION ALL SELECT 'Cloud Computing', 'https://aws.amazon.com/getting-started/'
    UNION ALL SELECT 'Monitoring and Logging', 'https://prometheus.io/docs/introduction/overview/'
    UNION ALL SELECT 'DevSecOps', 'https://owasp.org/www-project-devsecops-guideline/'
    UNION ALL SELECT 'AWS Fundamentals', 'https://docs.aws.amazon.com/whitepapers/latest/aws-overview/introduction.html'
    UNION ALL SELECT 'AWS IAM', 'https://docs.aws.amazon.com/IAM/latest/UserGuide/introduction.html'
    UNION ALL SELECT 'AWS EC2', 'https://docs.aws.amazon.com/ec2/'
    UNION ALL SELECT 'AWS S3', 'https://docs.aws.amazon.com/s3/'
    UNION ALL SELECT 'AWS VPC', 'https://docs.aws.amazon.com/vpc/'
    UNION ALL SELECT 'Cloud Databases', 'https://docs.aws.amazon.com/rds/'
    UNION ALL SELECT 'Cloud Security', 'https://docs.aws.amazon.com/security/'
    UNION ALL SELECT 'Kotlin', 'https://kotlinlang.org/docs/home.html'
    UNION ALL SELECT 'Android Studio', 'https://developer.android.com/studio/intro'
    UNION ALL SELECT 'Android Fundamentals', 'https://developer.android.com/courses'
    UNION ALL SELECT 'Jetpack Compose', 'https://developer.android.com/develop/ui/compose'
    UNION ALL SELECT 'Android Navigation', 'https://developer.android.com/guide/navigation'
    UNION ALL SELECT 'Android Lifecycle', 'https://developer.android.com/topic/libraries/architecture/lifecycle'
    UNION ALL SELECT 'Room Database', 'https://developer.android.com/training/data-storage/room'
    UNION ALL SELECT 'Retrofit', 'https://square.github.io/retrofit/'
    UNION ALL SELECT 'Kotlin Coroutines', 'https://kotlinlang.org/docs/coroutines-overview.html'
    UNION ALL SELECT 'Android Testing', 'https://developer.android.com/training/testing'
    UNION ALL SELECT 'App Release', 'https://developer.android.com/studio/publish'
    UNION ALL SELECT 'Security Fundamentals', 'https://owasp.org/www-project-top-ten/'
    UNION ALL SELECT 'Cryptography', 'https://cryptography.io/en/latest/'
    UNION ALL SELECT 'Web Security', 'https://portswigger.net/web-security'
    UNION ALL SELECT 'OWASP Top 10', 'https://owasp.org/www-project-top-ten/'
    UNION ALL SELECT 'Vulnerability Assessment', 'https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-115.pdf'
    UNION ALL SELECT 'Penetration Testing Fundamentals', 'https://portswigger.net/web-security'
    UNION ALL SELECT 'SIEM', 'https://learn.microsoft.com/en-us/azure/sentinel/'
    UNION ALL SELECT 'Incident Response', 'https://csrc.nist.gov/pubs/sp/800/61/r2/final'
    UNION ALL SELECT 'Security Monitoring', 'https://learn.microsoft.com/en-us/azure/sentinel/'
    UNION ALL SELECT 'Ethical Hacking Labs', 'https://portswigger.net/web-security'
) m ON m.skill_name = s.name
WHERE NOT EXISTS (
    SELECT 1 FROM roadmap_resources existing
    WHERE existing.roadmap_skill_id = rs.id
      AND existing.sequence_order = 1
);
