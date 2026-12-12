-- V41: Add industry-oriented CSE curriculum and Double Count mappings.
-- These are proposed curriculum additions, not verified university regulations.

-- 1. Create subjects in the existing CSE branch.
INSERT INTO subjects (semester_id, name, code, credits)
SELECT sem.id, seed.name, seed.code, seed.credits
FROM (
    SELECT 2 AS semester_number, 'Object-Oriented Programming with Java' AS name, 'CSE201' AS code, 4.0 AS credits
    UNION ALL SELECT 3, 'Data Structures and Algorithms', 'CSE301', 4.0
    UNION ALL SELECT 3, 'Database Management Systems', 'CSE302', 4.0
    UNION ALL SELECT 4, 'Advanced Java Programming', 'CSE401', 4.0
    UNION ALL SELECT 4, 'Web Technologies', 'CSE402', 3.0
    UNION ALL SELECT 5, 'Enterprise Java Development', 'CSE501', 4.0
    UNION ALL SELECT 5, 'Software Engineering and Testing', 'CSE502', 3.0
    UNION ALL SELECT 6, 'DevOps and Cloud Fundamentals', 'CSE601', 3.0
    UNION ALL SELECT 6, 'System Design', 'CSE602', 3.0
) seed
JOIN branches b ON b.code = 'CSE'
JOIN colleges c ON c.id = b.college_id
JOIN semesters sem
    ON sem.branch_id = b.id
   AND sem.semester_number = seed.semester_number
WHERE c.name = 'Sri Venkateswara College of Engineering and Technology'
  AND NOT EXISTS (
      SELECT 1 FROM subjects existing
      WHERE existing.semester_id = sem.id
        AND existing.code = seed.code
  );

-- 2. Create four units for each new subject.
INSERT INTO units (subject_id, unit_number, title)
SELECT sub.id, seed.unit_number, seed.title
FROM (
    SELECT 'CSE201' AS code, 1 AS unit_number, 'Java Programming Foundations' AS title
    UNION ALL SELECT 'CSE201', 2, 'Classes, Objects and Encapsulation'
    UNION ALL SELECT 'CSE201', 3, 'Inheritance and Polymorphism'
    UNION ALL SELECT 'CSE201', 4, 'Abstraction and Interfaces'

    UNION ALL SELECT 'CSE301', 1, 'Linear Data Structures'
    UNION ALL SELECT 'CSE301', 2, 'Stacks and Queues'
    UNION ALL SELECT 'CSE301', 3, 'Trees and Graphs'
    UNION ALL SELECT 'CSE301', 4, 'Algorithm Design and Analysis'

    UNION ALL SELECT 'CSE302', 1, 'Database Fundamentals'
    UNION ALL SELECT 'CSE302', 2, 'Relational Model and Normalization'
    UNION ALL SELECT 'CSE302', 3, 'SQL Fundamentals'
    UNION ALL SELECT 'CSE302', 4, 'Advanced SQL and Transactions'

    UNION ALL SELECT 'CSE401', 1, 'Java Collections and Generics'
    UNION ALL SELECT 'CSE401', 2, 'Exception Handling and Streams'
    UNION ALL SELECT 'CSE401', 3, 'JDBC Architecture'
    UNION ALL SELECT 'CSE401', 4, 'Database Operations with JDBC'

    UNION ALL SELECT 'CSE402', 1, 'Web and HTTP Fundamentals'
    UNION ALL SELECT 'CSE402', 2, 'JSON and REST Principles'
    UNION ALL SELECT 'CSE402', 3, 'REST Endpoint Design'
    UNION ALL SELECT 'CSE402', 4, 'API Validation and Documentation'

    UNION ALL SELECT 'CSE501', 1, 'Spring Core and Dependency Injection'
    UNION ALL SELECT 'CSE501', 2, 'Spring Boot Fundamentals'
    UNION ALL SELECT 'CSE501', 3, 'Spring Data JPA'
    UNION ALL SELECT 'CSE501', 4, 'Spring Security'

    UNION ALL SELECT 'CSE502', 1, 'Software Engineering Principles'
    UNION ALL SELECT 'CSE502', 2, 'Unit Testing'
    UNION ALL SELECT 'CSE502', 3, 'Integration Testing'
    UNION ALL SELECT 'CSE502', 4, 'Test Automation and Quality'

    UNION ALL SELECT 'CSE601', 1, 'Git Version Control'
    UNION ALL SELECT 'CSE601', 2, 'Collaborative Git Workflows'
    UNION ALL SELECT 'CSE601', 3, 'Maven Build Management'
    UNION ALL SELECT 'CSE601', 4, 'Docker and Containerization'

    UNION ALL SELECT 'CSE602', 1, 'System Design Fundamentals'
    UNION ALL SELECT 'CSE602', 2, 'Backend Architecture'
    UNION ALL SELECT 'CSE602', 3, 'Scalability and Caching'
    UNION ALL SELECT 'CSE602', 4, 'Reliability and Observability'
) seed
JOIN subjects sub ON sub.code = seed.code
JOIN semesters sem ON sem.id = sub.semester_id
JOIN branches b ON b.id = sem.branch_id
JOIN colleges c ON c.id = b.college_id
WHERE c.name = 'Sri Venkateswara College of Engineering and Technology'
  AND b.code = 'CSE'
  AND NOT EXISTS (
      SELECT 1 FROM units existing
      WHERE existing.subject_id = sub.id
        AND existing.unit_number = seed.unit_number
  );

-- 3. Create syllabus topics.
INSERT INTO topics (unit_id, title, description, sequence_number)
SELECT u.id, seed.title, seed.description, seed.sequence_number
FROM (
    SELECT 'CSE201' AS code, 1 AS unit_number, 1 AS sequence_number,
           'Java Platform: JDK, JRE and JVM' AS title,
           'Understand the Java platform, development kit, runtime environment and virtual machine.' AS description
    UNION ALL SELECT 'CSE201', 1, 2, 'Java Syntax, Variables and Data Types',
           'Learn Java syntax, primitive types, variables, operators and control flow.'
    UNION ALL SELECT 'CSE201', 2, 1, 'Classes, Objects and Constructors',
           'Understand class definitions, object creation, fields, methods and constructors.'
    UNION ALL SELECT 'CSE201', 2, 2, 'Encapsulation and Access Modifiers',
           'Apply data hiding, access control and encapsulation.'
    UNION ALL SELECT 'CSE201', 3, 1, 'Inheritance in Java',
           'Understand inheritance, method overriding and reuse.'
    UNION ALL SELECT 'CSE201', 3, 2, 'Polymorphism and Dynamic Binding',
           'Apply compile-time and runtime polymorphism.'
    UNION ALL SELECT 'CSE201', 4, 1, 'Abstraction and Abstract Classes',
           'Use abstraction to define common behavior and contracts.'
    UNION ALL SELECT 'CSE201', 4, 2, 'Interfaces and Java Packages',
           'Design interfaces and organize reusable Java code.'

    UNION ALL SELECT 'CSE301', 1, 1, 'Arrays and Array Operations',
           'Implement traversal, insertion, deletion and searching in arrays.'
    UNION ALL SELECT 'CSE301', 1, 2, 'Linked Lists',
           'Understand singly linked, doubly linked and circular linked lists.'
    UNION ALL SELECT 'CSE301', 2, 1, 'Stacks and Applications',
           'Implement stacks and understand expression evaluation and backtracking.'
    UNION ALL SELECT 'CSE301', 2, 2, 'Queues and Deques',
           'Implement queues, circular queues and double-ended queues.'
    UNION ALL SELECT 'CSE301', 3, 1, 'Trees and Binary Search Trees',
           'Understand tree traversal, insertion, deletion and search.'
    UNION ALL SELECT 'CSE301', 3, 2, 'Graphs and Graph Traversal',
           'Represent graphs and apply BFS and DFS.'
    UNION ALL SELECT 'CSE301', 4, 1, 'Sorting and Searching Algorithms',
           'Implement common sorting and searching algorithms.'
    UNION ALL SELECT 'CSE301', 4, 2, 'Algorithm Complexity Analysis',
           'Analyze time complexity, space complexity and Big-O notation.'

    UNION ALL SELECT 'CSE302', 1, 1, 'DBMS Architecture and Fundamentals',
           'Understand database systems, database users and DBMS architecture.'
    UNION ALL SELECT 'CSE302', 1, 2, 'Relational Model, Keys and Constraints',
           'Understand relations, primary keys, foreign keys and integrity constraints.'
    UNION ALL SELECT 'CSE302', 2, 1, 'ER Modeling and Relational Design',
           'Create entity relationship models and map them to relational schemas.'
    UNION ALL SELECT 'CSE302', 2, 2, 'Database Normalization',
           'Apply functional dependencies and normalization up to higher normal forms.'
    UNION ALL SELECT 'CSE302', 3, 1, 'SQL DDL and DML Statements',
           'Create and modify database structures and manipulate records using SQL.'
    UNION ALL SELECT 'CSE302', 3, 2, 'SQL Filtering and Aggregate Functions',
           'Use WHERE, GROUP BY, HAVING and aggregate functions.'
    UNION ALL SELECT 'CSE302', 4, 1, 'SQL Joins and Subqueries',
           'Combine related tables using joins and nested queries.'
    UNION ALL SELECT 'CSE302', 4, 2, 'Transactions and ACID Properties',
           'Understand transaction control, commit, rollback and ACID properties.'

    UNION ALL SELECT 'CSE401', 1, 1, 'Java Collections Framework',
           'Use List, Set, Map and common collection implementations.'
    UNION ALL SELECT 'CSE401', 1, 2, 'Generics and Type Safety',
           'Build reusable type-safe classes and methods using generics.'
    UNION ALL SELECT 'CSE401', 2, 1, 'Exception Handling',
           'Use checked exceptions, unchecked exceptions and custom exceptions.'
    UNION ALL SELECT 'CSE401', 2, 2, 'Java Streams and Functional Operations',
           'Process collections using streams, filtering and mapping.'
    UNION ALL SELECT 'CSE401', 3, 1, 'JDBC Architecture and Connections',
           'Understand JDBC drivers, connections and database connectivity.'
    UNION ALL SELECT 'CSE401', 3, 2, 'Prepared Statements and CRUD',
           'Execute parameterized SQL safely using prepared statements.'
    UNION ALL SELECT 'CSE401', 4, 1, 'JDBC Transactions',
           'Manage database transactions and connection lifecycle.'
    UNION ALL SELECT 'CSE401', 4, 2, 'DAO Pattern and Database Access',
           'Separate persistence logic using the Data Access Object pattern.'

    UNION ALL SELECT 'CSE402', 1, 1, 'HTTP Protocol and Request Lifecycle',
           'Understand HTTP requests, responses, headers and status codes.'
    UNION ALL SELECT 'CSE402', 1, 2, 'HTTP Methods and Status Codes',
           'Choose appropriate HTTP methods and response status codes.'
    UNION ALL SELECT 'CSE402', 2, 1, 'JSON Data Format',
           'Represent and exchange structured data using JSON.'
    UNION ALL SELECT 'CSE402', 2, 2, 'REST Architectural Principles',
           'Understand resources, statelessness and REST constraints.'
    UNION ALL SELECT 'CSE402', 3, 1, 'REST Resource and Endpoint Design',
           'Design resource-oriented API paths and operations.'
    UNION ALL SELECT 'CSE402', 3, 2, 'Request and Response Handling',
           'Design request bodies, response structures and API contracts.'
    UNION ALL SELECT 'CSE402', 4, 1, 'API Validation and Error Handling',
           'Validate input and return consistent API errors.'
    UNION ALL SELECT 'CSE402', 4, 2, 'API Documentation Fundamentals',
           'Document endpoints, parameters and response contracts.'

    UNION ALL SELECT 'CSE501', 1, 1, 'Inversion of Control and Dependency Injection',
           'Understand IoC and constructor-based dependency injection in Spring.'
    UNION ALL SELECT 'CSE501', 1, 2, 'Spring Beans and Configuration',
           'Create, configure and manage Spring beans.'
    UNION ALL SELECT 'CSE501', 2, 1, 'Spring Boot Starters and Auto-Configuration',
           'Understand starters, auto-configuration and application setup.'
    UNION ALL SELECT 'CSE501', 2, 2, 'Spring Boot REST Controllers',
           'Build REST controllers and configure application properties.'
    UNION ALL SELECT 'CSE501', 3, 1, 'JPA Entities and ORM Mapping',
           'Map Java entities to relational database tables.'
    UNION ALL SELECT 'CSE501', 3, 2, 'Spring Data JPA Repositories',
           'Use repository abstractions and derived query methods.'
    UNION ALL SELECT 'CSE501', 4, 1, 'Authentication and Authorization',
           'Understand identity verification and access control.'
    UNION ALL SELECT 'CSE501', 4, 2, 'Spring Security Configuration',
           'Configure security filters and secure application endpoints.'

    UNION ALL SELECT 'CSE502', 1, 1, 'Software Development Life Cycle',
           'Understand software development phases and iterative delivery.'
    UNION ALL SELECT 'CSE502', 1, 2, 'Design Principles and Maintainability',
           'Apply separation of concerns and maintainable design principles.'
    UNION ALL SELECT 'CSE502', 2, 1, 'Unit Testing Fundamentals',
           'Test individual methods and components in isolation.'
    UNION ALL SELECT 'CSE502', 2, 2, 'JUnit and Mockito',
           'Write unit tests and isolate dependencies with mocks.'
    UNION ALL SELECT 'CSE502', 3, 1, 'Integration Testing',
           'Test interactions between application components.'
    UNION ALL SELECT 'CSE502', 3, 2, 'API and Repository Testing',
           'Test REST endpoints and persistence behavior.'
    UNION ALL SELECT 'CSE502', 4, 1, 'Test Coverage and Quality',
           'Evaluate test coverage and identify quality gaps.'
    UNION ALL SELECT 'CSE502', 4, 2, 'Continuous Testing Practices',
           'Integrate automated tests into development workflows.'

    UNION ALL SELECT 'CSE601', 1, 1, 'Git Fundamentals and Commits',
           'Track source code changes using repositories and commits.'
    UNION ALL SELECT 'CSE601', 1, 2, 'Git Branching and Merging',
           'Create branches, merge changes and resolve conflicts.'
    UNION ALL SELECT 'CSE601', 2, 1, 'Remote Repositories and Collaboration',
           'Use remotes, pull requests and collaborative workflows.'
    UNION ALL SELECT 'CSE601', 2, 2, 'Git Collaboration Strategies',
           'Understand feature branches and code review workflows.'
    UNION ALL SELECT 'CSE601', 3, 1, 'Maven Dependencies and POM',
           'Manage Java dependencies and project configuration.'
    UNION ALL SELECT 'CSE601', 3, 2, 'Maven Build Lifecycle',
           'Understand Maven phases, plugins and build goals.'
    UNION ALL SELECT 'CSE601', 4, 1, 'Docker Images and Containers',
           'Build images and run applications in containers.'
    UNION ALL SELECT 'CSE601', 4, 2, 'Docker Compose and CI/CD Basics',
           'Run multi-container applications and understand automated delivery.'

    UNION ALL SELECT 'CSE602', 1, 1, 'System Design Requirements',
           'Translate functional and non-functional requirements into design goals.'
    UNION ALL SELECT 'CSE602', 1, 2, 'API and Component Design',
           'Define service boundaries and component responsibilities.'
    UNION ALL SELECT 'CSE602', 2, 1, 'Layered and Distributed Architecture',
           'Understand layered systems and distributed application components.'
    UNION ALL SELECT 'CSE602', 2, 2, 'Database Design and Data Access Patterns',
           'Choose data access patterns and understand persistence trade-offs.'
    UNION ALL SELECT 'CSE602', 3, 1, 'Scalability and Load Management',
           'Understand horizontal scaling and load distribution.'
    UNION ALL SELECT 'CSE602', 3, 2, 'Caching Strategies',
           'Use caching concepts to improve application performance.'
    UNION ALL SELECT 'CSE602', 4, 1, 'Reliability and Fault Tolerance',
           'Understand failure handling, redundancy and resilience.'
    UNION ALL SELECT 'CSE602', 4, 2, 'Logging and Observability',
           'Use logs, metrics and traces to understand system behavior.'
) seed
JOIN subjects sub ON sub.code = seed.code
JOIN units u
    ON u.subject_id = sub.id
   AND u.unit_number = seed.unit_number
JOIN semesters sem ON sem.id = sub.semester_id
JOIN branches b ON b.id = sem.branch_id
JOIN colleges c ON c.id = b.college_id
WHERE c.name = 'Sri Venkateswara College of Engineering and Technology'
  AND b.code = 'CSE'
  AND NOT EXISTS (
      SELECT 1 FROM topics existing
      WHERE existing.unit_id = u.id
        AND existing.sequence_number = seed.sequence_number
  );

-- 4. Connect relevant academic topics to roadmap skills.
-- Weights for each skill total 100%.
INSERT INTO topic_skill_mappings (topic_id, skill_id, weight_percentage)
SELECT t.id, sk.id, seed.weight_percentage
FROM (
    SELECT 'CSE201' AS code, 'Java Platform: JDK, JRE and JVM' AS topic_title, 'Java' AS skill_name, 25.00 AS weight_percentage
    UNION ALL SELECT 'CSE201', 'Java Syntax, Variables and Data Types', 'Java', 25.00
    UNION ALL SELECT 'CSE201', 'Classes, Objects and Constructors', 'Java', 25.00
    UNION ALL SELECT 'CSE401', 'Java Collections Framework', 'Java', 25.00

    UNION ALL SELECT 'CSE201', 'Encapsulation and Access Modifiers', 'Object-Oriented Programming', 25.00
    UNION ALL SELECT 'CSE201', 'Inheritance in Java', 'Object-Oriented Programming', 25.00
    UNION ALL SELECT 'CSE201', 'Polymorphism and Dynamic Binding', 'Object-Oriented Programming', 25.00
    UNION ALL SELECT 'CSE201', 'Abstraction and Abstract Classes', 'Object-Oriented Programming', 25.00

    UNION ALL SELECT 'CSE301', 'Arrays and Array Operations', 'Data Structures and Algorithms', 20.00
    UNION ALL SELECT 'CSE301', 'Linked Lists', 'Data Structures and Algorithms', 20.00
    UNION ALL SELECT 'CSE301', 'Stacks and Applications', 'Data Structures and Algorithms', 15.00
    UNION ALL SELECT 'CSE301', 'Queues and Deques', 'Data Structures and Algorithms', 15.00
    UNION ALL SELECT 'CSE301', 'Trees and Binary Search Trees', 'Data Structures and Algorithms', 15.00
    UNION ALL SELECT 'CSE301', 'Sorting and Searching Algorithms', 'Data Structures and Algorithms', 15.00

    UNION ALL SELECT 'CSE302', 'SQL DDL and DML Statements', 'SQL', 25.00
    UNION ALL SELECT 'CSE302', 'SQL Filtering and Aggregate Functions', 'SQL', 25.00
    UNION ALL SELECT 'CSE302', 'SQL Joins and Subqueries', 'SQL', 25.00
    UNION ALL SELECT 'CSE302', 'Transactions and ACID Properties', 'SQL', 25.00

    UNION ALL SELECT 'CSE601', 'Git Fundamentals and Commits', 'Git', 50.00
    UNION ALL SELECT 'CSE601', 'Git Branching and Merging', 'Git', 50.00

    UNION ALL SELECT 'CSE601', 'Maven Dependencies and POM', 'Maven', 50.00
    UNION ALL SELECT 'CSE601', 'Maven Build Lifecycle', 'Maven', 50.00

    UNION ALL SELECT 'CSE401', 'JDBC Architecture and Connections', 'JDBC', 50.00
    UNION ALL SELECT 'CSE401', 'Prepared Statements and CRUD', 'JDBC', 50.00

    UNION ALL SELECT 'CSE501', 'Inversion of Control and Dependency Injection', 'Spring Core', 50.00
    UNION ALL SELECT 'CSE501', 'Spring Beans and Configuration', 'Spring Core', 50.00

    UNION ALL SELECT 'CSE501', 'Spring Boot Starters and Auto-Configuration', 'Spring Boot', 50.00
    UNION ALL SELECT 'CSE501', 'Spring Boot REST Controllers', 'Spring Boot', 50.00

    UNION ALL SELECT 'CSE402', 'REST Architectural Principles', 'REST API Development', 50.00
    UNION ALL SELECT 'CSE402', 'REST Resource and Endpoint Design', 'REST API Development', 50.00

    UNION ALL SELECT 'CSE501', 'JPA Entities and ORM Mapping', 'Spring Data JPA', 50.00
    UNION ALL SELECT 'CSE501', 'Spring Data JPA Repositories', 'Spring Data JPA', 50.00

    UNION ALL SELECT 'CSE501', 'Authentication and Authorization', 'Spring Security', 50.00
    UNION ALL SELECT 'CSE501', 'Spring Security Configuration', 'Spring Security', 50.00

    UNION ALL SELECT 'CSE502', 'Unit Testing Fundamentals', 'Testing', 50.00
    UNION ALL SELECT 'CSE502', 'Integration Testing', 'Testing', 50.00

    UNION ALL SELECT 'CSE601', 'Docker Images and Containers', 'Docker', 50.00
    UNION ALL SELECT 'CSE601', 'Docker Compose and CI/CD Basics', 'Docker', 50.00

    UNION ALL SELECT 'CSE602', 'Scalability and Load Management', 'System Design', 50.00
    UNION ALL SELECT 'CSE602', 'Reliability and Fault Tolerance', 'System Design', 50.00
) seed
JOIN subjects sub ON sub.code = seed.code
JOIN units u ON u.subject_id = sub.id
JOIN topics t
    ON t.unit_id = u.id
   AND t.title = seed.topic_title
JOIN skills sk ON sk.name = seed.skill_name
JOIN semesters sem ON sem.id = sub.semester_id
JOIN branches b ON b.id = sem.branch_id
JOIN colleges c ON c.id = b.college_id
WHERE c.name = 'Sri Venkateswara College of Engineering and Technology'
  AND b.code = 'CSE'
  AND NOT EXISTS (
      SELECT 1 FROM topic_skill_mappings existing
      WHERE existing.topic_id = t.id
        AND existing.skill_id = sk.id
  );