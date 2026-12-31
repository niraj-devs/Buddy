<div align="center">

# Buddy
### Student Academic Management & Career Development Platform

A full-stack platform that brings academic organization, learning progress, career roadmaps, and opportunity discovery into one student workspace.

[![Live Demo](https://img.shields.io/badge/Live_Demo-Visit_Buddy-0F766E?style=for-the-badge)](https://buddy-frontend-xmod.onrender.com/)
[![Backend](https://img.shields.io/badge/Backend-Spring_Boot-2E7D32?style=for-the-badge&logo=springboot&logoColor=white)](https://buddy-backend-0mxd.onrender.com/actuator/health)
[![React](https://img.shields.io/badge/Frontend-React-149ECA?style=for-the-badge&logo=react&logoColor=white)](https://react.dev/)
[![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Docker](https://img.shields.io/badge/Containerized-Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

**[Open the application](https://buddy-frontend-xmod.onrender.com/) Â· [View source code](https://github.com/niraj-devs/Buddy)**

</div>

---

## Contents

- [Overview](#overview)
- [What Buddy provides](#what-buddy-provides)
- [Feature walkthrough](#feature-walkthrough)
- [Technology stack](#technology-stack)
- [Architecture](#architecture)
- [Backend design](#backend-design)
- [Frontend design](#frontend-design)
- [Data model and academic hierarchy](#data-model-and-academic-hierarchy)
- [Opportunity discovery and recommendations](#opportunity-discovery-and-recommendations)
- [Security](#security)
- [Docker and local deployment](#docker-and-local-deployment)
- [Run locally without Docker](#run-locally-without-docker)
- [Configuration](#configuration)
- [API overview](#api-overview)
- [Testing and quality checks](#testing-and-quality-checks)
- [Deployment and operations](#deployment-and-operations)
- [Troubleshooting](#troubleshooting)
- [Repository organization](#repository-organization)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [Author](#author)

## Overview

Buddy is a student-focused academic and career development platform. It combines structured academic content and progress tracking with career-oriented skill roadmaps, project management, revision planning, and internship/job discovery.

Instead of treating coursework, skill development, and career opportunities as disconnected activities, Buddy connects them through a student workspace. Students can navigate their academic structure, track topic progress, work through prerequisite-based skill roadmaps, organize goals and revisions, and explore opportunities. Administrative workflows support the management of academic content, roadmaps, skills, and opportunities.

> **Live application:** [buddy-frontend-xmod.onrender.com](https://buddy-frontend-xmod.onrender.com/)

## What Buddy provides

- **Academic organization:** structured college, branch, semester, subject, unit, and topic content.
- **Progress tracking:** topic-level progress, completion status, prerequisite-aware topic unlocking, and progress summaries.
- **Career development:** career paths, roadmaps, skills, prerequisites, learning resources, projects, and skill evidence.
- **Opportunity discovery:** internship and job listings integrated from external providers, with source attribution and original application destinations.
- **Personal planning:** goals, milestones, tasks, and revision activities.
- **Administrative workspace:** management of academic data, question-bank resources, roadmaps, skills, student records, and opportunities.

## Feature walkthrough

### Academic workspace

Buddy models academic content as a hierarchy:

```text
College
â””â”€â”€ Branch
    â””â”€â”€ Semester
        â”œâ”€â”€ Section
        â””â”€â”€ Subject
            â””â”€â”€ Unit
                â””â”€â”€ Topic
                    â”œâ”€â”€ Prerequisites
                    â”œâ”€â”€ Learning resources
                    â”œâ”€â”€ Questions / previous-year-question details
                    â””â”€â”€ Student progress
```

Students can browse the academic structure, access topic resources and question-bank files allocated to them, and record progress. Topic prerequisites are represented in the domain model and exposed through academic/progress APIs.

The repository also contains R23 syllabus import workflows, including preview and import operations, and lab-experiment data support.

### Career roadmaps and skill development

The development module organizes career paths into roadmaps and roadmap skills. It supports:

- Career-path and roadmap browsing.
- Ordered roadmap skills and prerequisite relationships.
- Student skill progress and unlock-status retrieval.
- Skill evidence submission and administrative review.
- Projects associated with a student's development activity.
- Roadmap resources and progress views.

Prerequisites are used to determine whether a skill is unlocked. The backend includes dedicated services for skill unlocking, progress calculation, completion synchronization, and evidence review.

### Planning and revision

The planning module includes:

- Goals and milestones.
- Tasks associated with milestones, as well as student task retrieval.
- Revision creation and student revision views.
- Today/upcoming revision lists and complete/miss actions.
- Planning progress calculations.

### Opportunity discovery

Buddy includes an opportunity module for browsing and evaluating internship/job opportunities. The backend contains provider clients and adapters for **Arbeitnow**, **Himalayas**, and **Remotive**, together with synchronization and persistence services.

Opportunity records support source/source-ID metadata. The implementation includes source-aware synchronization and expiry handling, and preserves provider application destinations for users. Administrative endpoints expose provider synchronization operations.

The recommendation flow combines eligibility evaluation with required-skill matching and produces a recommendation score. Opportunity endpoints also expose eligibility and skill-match information.

### Administration

Administrative APIs cover academic hierarchy and content, question-bank file allocation, R23 import, career paths and roadmaps, skills and evidence review, opportunity management and provider synchronization, and student administration.

## Technology stack

| Area | Technologies |
|---|---|
| Frontend | React 19, React DOM, React Router 7, JavaScript, Vite 8, CSS |
| Backend | Java 25, Spring Boot 4.1.1, Spring MVC, Spring Security, Spring Data JPA, Hibernate |
| API design | REST, DTOs, Jakarta Bean Validation |
| Authentication | JWT (JJWT), stateless Spring Security filter chain, refresh-token services, token revocation support |
| Database | MySQL-compatible relational database; MySQL 8.0 in the included local Compose configuration; TiDB used for hosted deployment |
| Schema management | Flyway SQL migrations |
| Object/file storage | Storage abstraction with local and Supabase S3-compatible implementations in the backend code |
| Build tools | Maven Wrapper, npm |
| Containers / web server | Docker, Docker Compose, Nginx |
| Monitoring | Spring Boot Actuator |
| Testing | Spring Boot test support, JUnit-based tests, H2 test dependency |
| External opportunity sources | Arbeitnow, Himalayas, Remotive provider integrations |
| Hosting | Render (frontend and backend) |

## Architecture

Buddy is separated into a React client and a Spring Boot REST API. The backend uses feature-oriented packages and a Controllerâ€“Serviceâ€“Repository structure. The frontend communicates with the backend through API service modules. In the local Docker Compose topology, Nginx serves the built React application and proxies `/api` requests to the backend service; the backend connects to the MySQL service.

```mermaid
flowchart TB
    Student[Student / Administrator]
    Browser[React application<br/>React Router]
    Nginx[Nginx web server]
    API[Spring Boot REST API]
    Security[Spring Security + JWT filter]
    Services[Feature services]
    Repositories[Spring Data JPA repositories]
    DB[(MySQL / TiDB)]
    Flyway[Flyway migrations]
    Providers[Arbeitnow / Himalayas / Remotive]
    Storage[Configured file storage]

    Student --> Browser
    Browser --> Nginx
    Nginx -->|/api requests| API
    API --> Security
    Security --> Services
    Services --> Repositories
    Repositories --> DB
    Flyway --> DB
    Services <--> Providers
    Services <--> Storage
```

### Local container topology

```mermaid
flowchart LR
    Web[Browser :80] --> Frontend[Frontend container<br/>Nginx :80]
    Frontend -->|/api proxy| Backend[Backend container<br/>Spring Boot :8080]
    Backend --> Database[(MySQL 8.0<br/>buddy_db)]
    Database -. health check .-> Backend
```

The Compose file defines a persistent named volume for MySQL data and makes the backend wait for the database health check before starting. The frontend image uses a multi-stage build: Node builds the Vite application and Nginx serves the generated static assets.

## Backend design

The backend package namespace is `com.buddy`. Feature packages include:

| Package | Responsibility |
|---|---|
| `academic` | Academic hierarchy, topic progress, question-bank content, syllabus import, and file storage |
| `auth` | Registration, login, refresh/logout, JWT services, refresh tokens, and revoked access tokens |
| `dashboard` | Student dashboard data |
| `development` | Career paths, roadmaps, skills, prerequisites, projects, and skill evidence |
| `opportunity` | Opportunity search, eligibility, skill matching, recommendations, provider adapters, and synchronization |
| `planning` | Goals, milestones, tasks, revisions, and planning progress |
| `student` | Student profile and student administration |
| `config` | Security and application configuration |
| `common` | Shared exception handling |

The typical request path is:

```text
HTTP request
   â†“
Controller  â€” maps the endpoint and request/response DTOs
   â†“
Service     â€” applies business rules and transaction boundaries
   â†“
Repository  â€” performs persistence operations
   â†“
Relational database
```

DTOs separate API payloads from persistence entities. Bean Validation is used for request validation, while shared exception handling centralizes API error responses. JPA/Hibernate handles persistence and Flyway owns schema evolution.

## Frontend design

The frontend is a React single-page application built with Vite and React Router. The source contains student-facing workspaces and administration screens, with service modules responsible for API communication.

Major UI areas represented in the source include:

- Landing and product information pages.
- Login, registration, protected routes, and student profile setup.
- Student dashboard and workspace navigation.
- Academic management and progress views.
- Career roadmaps and skills management.
- Projects, goals, milestones, tasks, and revision management.
- Opportunity browsing and opportunity details.
- Administrative dashboards and management screens for academic content, development, and opportunities.

Frontend API service modules include academic, authentication, dashboard, career-roadmap, skill, project, opportunity, goal, milestone, revision, and task services. The shared API/authentication utilities centralize request handling and token-related behavior.

## Data model and academic hierarchy

The backend uses relational entities and repositories grouped by feature. The academic domain includes colleges, branches, semesters, sections, subjects, units, topics, prerequisites, resources, questions, previous-year-question details, lab experiments, student topic progress, and student question attempts.

The development domain includes career paths, roadmaps, roadmap stages, skills, roadmap-skill associations, skill prerequisites, student skills, skill evidence, projects, roadmap projects, roadmap resources, and topic-to-skill mappings.

The planning domain includes goals, milestones, tasks, and revisions. The opportunity domain stores opportunity records and associated skills, including external-source metadata.

Flyway migrations are stored under the backend classpath migration directory (`db/migration`). The supplied source contains migrations through `V52`, including migrations for the core academic model, development and planning modules, question-bank resources, R23 syllabus metadata, roadmap content, and opportunity source fields. Hibernate is configured with `ddl-auto: validate`; it validates the schema rather than creating/updating it automatically.

## Opportunity discovery and recommendations

The opportunity integration is organized around provider-specific API clients and adapters, followed by synchronization and persistence services.

| Provider | Backend integration |
|---|---|
| Arbeitnow | API client, adapter, synchronization and persistence |
| Himalayas | API client, adapter, synchronization and persistence |
| Remotive | API client, adapter, synchronization and configuration tests |

The opportunity API includes endpoints for listing opportunities, recommendations, details, eligibility, and skill matching. Administrative synchronization routes are available for the providers. External records carry source identifiers so synchronized listings can be distinguished from manually managed records.

The recommendation service combines two dimensions:

1. **Eligibility:** evaluates opportunity eligibility for the student.
2. **Skill match:** compares student skills with the opportunity's required skills.

The service calculates and orders recommendation results using those signals. The exact weights and thresholds are implementation details and may change; consult `OpportunityRecommendationService` before relying on particular scoring values.

## Security

The backend uses Spring Security with a stateless security filter chain and a JWT authentication filter. Form login and HTTP Basic are disabled. The inspected configuration permits registration, login, refresh, and the health endpoint without authentication; `/api/admin/**` requires the `ADMIN` role, while other API requests require authentication.

The JWT service creates signed access tokens containing the user subject, email, roles, issue time, and expiration. The configured access-token TTL is 900 seconds (15 minutes). Refresh-token services and revoked-access-token persistence support session renewal and revocation workflows.

**Security notes:**

- Supply secrets through environment configuration; never commit real credentials.
- Use a strong `JWT_SECRET` of at least 32 UTF-8 bytes, as enforced by the JWT service.
- Keep production database credentials and storage credentials outside source control.
- Review CORS origins and deployment environment settings before exposing a deployment.

## Docker and local deployment

The repository includes a root `compose.yaml`, a frontend Dockerfile using a Node build stage and Nginx runtime, an Nginx configuration that serves the SPA and proxies `/api` to `backend:8080`, and a backend build context referenced by Compose.

### Prerequisites

- Docker Desktop with Docker Compose v2.
- The repository's expected environment files, created locally and excluded from version control.

The Compose configuration references these files:

- `buddy-backend/.env.mysql` â€” MySQL container environment, including `MYSQL_ROOT_PASSWORD`.
- `buddy-backend/.env.backend` â€” backend environment, including `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET`.

Create the files locally with values appropriate for your machine. Do not paste production credentials into documentation or commit these files. The backend environment must use the Compose database hostname `db` and database name `buddy_db` (Compose sets `SPRING_DATASOURCE_URL` to `jdbc:mysql://db:3306/buddy_db`).

### Start the stack

Run these commands from the repository root, where `compose.yaml` is located:

```powershell
# Build images and start services in the background
docker compose up --build -d

# Inspect service status
docker compose ps

# Follow all service logs
docker compose logs -f

# Follow backend logs only
docker compose logs -f backend
```

Open the local application at `http://localhost/`. The frontend is published on host port `80`; the backend is exposed internally to the Compose network on port `8080`.

### Stop and clean up

```powershell
# Stop and remove containers and the Compose network
docker compose down

# Stop containers and also delete the named database volume (destructive)
docker compose down --volumes
```

> `docker compose down --volumes` deletes the local MySQL data volume. Use it only when you intentionally want to reset the local database.

### Useful Docker diagnostics

```powershell
docker compose ps
docker compose logs --tail=200 backend
docker compose logs --tail=200 db
docker compose exec db mysql -uroot -p buddy_db
docker image ls
```

## Run locally without Docker

### Prerequisites

- Java 25 (the backend Maven configuration sets `java.version` to `25`).
- Node.js 24 or a compatible supported Node release; the frontend Docker build uses `node:24-alpine`.
- npm.
- MySQL 8.0 or a compatible MySQL-protocol database.

### 1. Prepare the database

Create a database named `buddy_db` and a database user with the permissions required by the application and Flyway. Start the database before launching the backend.

### 2. Configure backend environment

The backend configuration imports an optional `.env` file in Spring properties format and expects:

```dotenv
DB_USERNAME=your_database_username
DB_PASSWORD=your_database_password
JWT_SECRET=replace_with_a_random_secret_at_least_32_bytes_long
```

The default datasource URL in `application.yml` is `jdbc:mysql://localhost:3306/buddy_db`. Override it with `SPRING_DATASOURCE_URL` if your local database uses another host or port.

### 3. Start the backend

From the backend Maven project directory (the directory containing `pom.xml`):

```powershell
# Run tests
.\mvnw.cmd test

# Package the application
.\mvnw.cmd clean package

# Run the application
.\mvnw.cmd spring-boot:run
```

The configured backend port is `8080`. Flyway runs migrations from `classpath:db/migration`; Hibernate validates the resulting schema.

### 4. Start the frontend

From the frontend directory (the directory containing `package.json`):

```powershell
npm ci
npm run dev
```

Use the URL printed by Vite in the terminal. For a production build and lint check:

```powershell
npm run build
npm run lint
```

The frontend's API base/proxy behavior is defined by its API utility and Vite/Nginx configuration. For a local split frontend/backend setup, confirm the active Vite proxy and API environment configuration before testing authenticated flows.

## Configuration

The following values are explicitly referenced by the inspected backend configuration and Compose file. Additional provider or storage settings may be required depending on which optional integrations are enabled.

| Variable | Purpose | Required for |
|---|---|---|
| `DB_USERNAME` | Database username | Backend |
| `DB_PASSWORD` | Database password | Backend |
| `JWT_SECRET` | JWT signing secret (minimum 32 UTF-8 bytes) | Backend |
| `SPRING_DATASOURCE_URL` | JDBC URL; Compose sets it to `jdbc:mysql://db:3306/buddy_db` | Backend / Compose |
| `SERVER_PORT` | Backend HTTP port; Compose sets `8080` | Backend / Compose |
| `MYSQL_ROOT_PASSWORD` | MySQL root password | Local Compose database |
| `MYSQL_DATABASE` | Database name; Compose sets `buddy_db` | Local Compose database |

Do not add real values to this table. Configure credentials in local environment files or your hosting provider's secret manager.

## API overview

The following route groups are derived from controller mappings in the supplied backend source. Most routes require an authenticated user; `/api/admin/**` requires the `ADMIN` role.

| Route prefix | Purpose | Representative operations |
|---|---|---|
| `/api/auth` | Authentication | Register, login, refresh, logout |
| `/api/academic` | Student academic browsing | Colleges, branches, semesters, subjects, units, topics, prerequisites, resources |
| `/api/progress` | Student academic progress | Start/update/complete topics, progress summaries, unlocked topics |
| `/api/dashboard` | Student dashboard | Current student's dashboard |
| `/api/students` | Student profile | Create, read, and update current profile |
| `/api/development` | Career development | Career paths, roadmaps, skills, progress, unlock status, resources, evidence |
| `/api/projects` | Student projects | Create, list, retrieve, update, delete projects |
| `/api/opportunities` | Opportunity discovery | List, recommendations, details, eligibility, skill match |
| `/api/goals` | Goal management | Create, list, retrieve, update, delete goals |
| `/api/goals/{goalId}/milestones` | Milestones | Create and list goal milestones |
| `/api/milestones` | Milestone management | Retrieve, update, delete milestones |
| `/api/tasks` | Task management | Create, list, retrieve, update, delete tasks |
| `/api/revisions` | Revision planning | Create, list, today/upcoming, complete, miss |
| `/api/admin/academic` | Academic administration | Manage academic hierarchy, resources, questions, PYQ details |
| `/api/admin/academic/r23` | R23 syllabus import | Preview and import uploaded syllabus content |
| `/api/admin/roadmaps` | Roadmap administration | Manage career paths, roadmaps, skills, ordering, prerequisites |
| `/api/admin/skills` | Skill administration | Manage skills |
| `/api/admin/development/evidence` | Evidence review | List and review submitted skill evidence |
| `/api/admin/opportunities` | Opportunity administration | Create opportunities and manage required skills |
| `/api/admin/opportunities/sync` | External synchronization | Trigger Himalayas, Arbeitnow, and Remotive synchronization |
| `/api/admin/students` | Student administration | List and remove student records |

For exact request/response schemas, query parameters, and validation rules, inspect the relevant controller and DTO classes. This README intentionally summarizes route groups instead of duplicating every endpoint signature.

## Testing and quality checks

Backend tests are located in the backend test source tree and include coverage for authentication/JWT, security configuration, academic services, skill unlocking, opportunity providers and recommendations, planning services, and student services.

Run backend tests from the directory containing `pom.xml`:

```powershell
.\mvnw.cmd test
```

Frontend checks from the directory containing `package.json`:

```powershell
npm run lint
npm run build
```

The supplied archive contains a Maven test report dated **December 27, 2026**, reporting **241 tests, 0 failures, 0 errors, and 0 skipped** for that recorded run. Treat this as a historical result, not a guarantee for the current checkout; rerun the test suite after making changes.

## Deployment and operations

The hosted application is linked as follows:

| Component | URL |
|---|---|
| Frontend | [https://buddy-frontend-xmod.onrender.com/](https://buddy-frontend-xmod.onrender.com/) |
| Backend health endpoint | [https://buddy-backend-0mxd.onrender.com/actuator/health](https://buddy-backend-0mxd.onrender.com/actuator/health) |
| GitHub repository | [https://github.com/niraj-devs/Buddy](https://github.com/niraj-devs/Buddy) |

The backend exposes Spring Boot Actuator health and info endpoints in its configuration. The health endpoint is permitted by the security configuration. Production deployment requires the database URL and credentials, JWT secret, CORS allowed origins, and any enabled storage/provider credentials to be configured in the hosting environment.

## Troubleshooting

| Symptom | Checks |
|---|---|
| Backend cannot connect to the database | Confirm the database is running, JDBC URL/hostname is correct, credentials are valid, and the database is named `buddy_db`. In Compose, the database hostname is `db`, not `localhost`. |
| Flyway migration fails | Inspect backend logs and the migration version/history table. Do not manually change schema objects without checking the migration sequence. |
| Hibernate schema validation fails | Confirm all Flyway migrations have run and the connected database schema matches the entity mappings. |
| `401 Unauthorized` | Check login state, access-token validity, refresh flow, and the `Authorization` header. |
| `403 Forbidden` on an admin route | Confirm the authenticated account has the `ADMIN` role. |
| Frontend API requests fail in deployment | Check backend availability, frontend API base URL, configured CORS origins, and browser network logs. |
| Docker frontend cannot reach backend | Confirm Compose service name `backend`, port `8080`, and Nginx `/api` proxy configuration. |
| Port 80 is already in use | Stop the process using port 80 or change the host-side Compose port mapping. |

## Repository organization

The supplied source archive did not preserve all original relative directory paths, so the tree below documents the verified logical module organization rather than claiming an exact filesystem listing. Use the actual checkout for exact paths.

```text
Buddy/
â”œâ”€â”€ buddy-backend/
â”‚   â”œâ”€â”€ pom.xml
â”‚   â””â”€â”€ src/
â”‚       â”œâ”€â”€ main/
â”‚       â”‚   â”œâ”€â”€ java/com/buddy/
â”‚       â”‚   â”‚   â”œâ”€â”€ academic/       # Academic content, progress, question bank, R23 import
â”‚       â”‚   â”‚   â”œâ”€â”€ auth/           # Authentication, JWT, refresh/revocation
â”‚       â”‚   â”‚   â”œâ”€â”€ config/         # Security and application configuration
â”‚       â”‚   â”‚   â”œâ”€â”€ dashboard/      # Student dashboard
â”‚       â”‚   â”‚   â”œâ”€â”€ development/    # Career paths, roadmaps, skills, projects, evidence
â”‚       â”‚   â”‚   â”œâ”€â”€ opportunity/    # Listings, matching, recommendations, provider sync
â”‚       â”‚   â”‚   â”œâ”€â”€ planning/       # Goals, milestones, tasks, revisions
â”‚       â”‚   â”‚   â””â”€â”€ student/        # Student profile and administration
â”‚       â”‚   â””â”€â”€ resources/db/migration/  # Flyway SQL migrations
â”‚       â””â”€â”€ test/                  # Backend automated tests
â”œâ”€â”€ buddy-frontend/
â”‚   â”œâ”€â”€ src/
â”‚   â”‚   â”œâ”€â”€ components/            # Reusable UI components
â”‚   â”‚   â”œâ”€â”€ pages/                 # Application screens and workspaces
â”‚   â”‚   â””â”€â”€ services/              # API service modules
â”‚   â”œâ”€â”€ Dockerfile
â”‚   â”œâ”€â”€ nginx.conf
â”‚   â””â”€â”€ package.json
â”œâ”€â”€ compose.yaml
â””â”€â”€ README.md
```

## Roadmap

Potential areas for continued improvement (not a statement that these are already implemented):

- Add a documented CI pipeline for backend tests, frontend lint/build, and container image validation.
- Expand end-to-end tests across student and administrator workflows.
- Add deployment runbooks and operational dashboards for provider synchronization and API health.
- Publish maintained API reference documentation and environment templates with placeholder values.
- Add current product screenshots and short workflow demonstrations.

## Contributing

Contributions and feedback are welcome. Before opening a pull request:

1. Keep changes focused and consistent with the existing feature-oriented backend structure.
2. Add or update tests for changed business rules and API behavior.
3. Run `./mvnw test` (or `mvnw.cmd test` on Windows) for backend changes.
4. Run `npm run lint` and `npm run build` for frontend changes.
5. Never commit secrets, local environment files, generated build output, or personal data.
6. Describe the motivation, implementation, and verification steps in the pull request.

## Author

**Niraj Kumar Rana**
Computer Science and Engineering

- GitHub: [@niraj-devs](https://github.com/niraj-devs)
- LinkedIn: [niraj-devs](https://www.linkedin.com/in/niraj-devs)
- Live project: [Buddy](https://buddy-frontend-xmod.onrender.com/)

---

<div align="center">

**Buddy â€” Organize academics. Build skills. Discover opportunities.**

</div>
