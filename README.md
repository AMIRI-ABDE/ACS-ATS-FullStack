<div align="center">

# ACS · ATS

### From hiring requests to hiring decisions — one connected workspace.

**A full-stack Applicant Tracking System for bringing structure, visibility, and consistency to recruitment.**

[![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-19-DD0031?style=flat-square&logo=angular&logoColor=white)](https://angular.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Flyway](https://img.shields.io/badge/Flyway-Database_migrations-CC0200?style=flat-square&logo=flyway&logoColor=white)](https://documentation.red-gate.com/fd)

**[Explore features](#-what-it-does) · [Architecture](#-architecture) · [Run locally](#-getting-started) · [API overview](#-api-at-a-glance)**

</div>

---

## The idea

Recruitment is not a single form or a collection of CVs. It is a sequence of decisions involving **hiring managers, recruiters, and candidates** — with job requirements, applications, deadlines, and feedback scattered across different tools.

**ACS ATS** brings those steps into a shared workflow: teams create recruitment requests, HR publishes openings, candidates apply, and incoming CVs are processed and organized for review.

> **Design principle:** Automate repetitive processing; keep hiring decisions in human hands.

This repository contains a **modular Spring Boot monolith** and an **Angular single-page application**. The implementation is intended for local development and demonstration; see [Current scope & security](#-current-scope--security) before any deployment.

## ✨ What it does

| Capability | Implementation |
|:---|:---|
| **Recruitment requests** | Create and update requests with job descriptions, department, priority, and deadline; manage their status. |
| **Candidate-facing job portal** | Browse published vacancies and submit an application with a CV, without logging in. |
| **CV intake** | Upload CVs through the internal API, candidate portal, or optional incoming-email connector. |
| **Document processing** | Extract text from **PDF** and **DOCX**, then classify profiles by specialty, seniority signals, and skills using rule-based logic. |
| **Asynchronous processing** | Process uploaded CVs in the background, with configurable retries for queued work. |
| **Search and prioritization** | Filter CVs by department, specialty, status, or date; rank textual matches with **TF-IDF and cosine similarity**. |
| **Recruiter decisions** | Flag mismatches and record human selection decisions for individual applications. |
| **Operational visibility** | View recruitment KPIs, pending/overdue requests, candidate counts, and in-app notifications. |
| **Access control** | JWT authentication, password hashing, and role-based endpoint restrictions (`ADMIN`, `RH`, `MANAGER`). |
| **Communication templates** | Store and preview customizable email templates for common recruiting steps. |

<details>
<summary><strong>How a CV moves through the system</strong></summary>

1. A candidate applies to a published job, a recruiter uploads a file, or the optional IMAP connector receives an attachment.
2. The backend stores the original file locally and creates its database record.
3. A background worker extracts text and applies rule-based classification.
4. The CV becomes available for structured filtering and TF-IDF similarity ranking.
5. A recruiter reviews the result and records the **final human decision**.

**Note:** TF-IDF is a lexical baseline, not embedding-based semantic AI. Scanned PDFs without extractable text are not OCR-processed in this version.

</details>

## ⏱ One application, step by step

How the manual HR process compares with the same work on the platform, for one application:

| Step | Before (manual) | With ACS ATS (HR time) |
|:---|:---|:---|
| **1. Find the email and the CV** | 1 min 30 s | 0 (automatic) |
| **2. Read the CV** | 4 min | 0 (automatic extraction) |
| **3. Copy the data into a spreadsheet** | 2 min | 0 (automatic) |
| **4. Compare with the job and rank** | 2 min | about 1 min (review of the best-ranked profile) |
| **5. Record the decision** | 30 s | about 12 s |
| **6. Prepare and send the email** | 1 min | about 18 s |
| **Total** | **about 11 min** | **about 1 min 30 s** |

> **How this was measured:** the "before" times are an estimate made with the HR team, through a meeting and a questionnaire. The platform times were measured during user acceptance testing. This compares an estimate with a measurement; timing both processes on the same applications would be more reliable.

<details>
<summary><strong>What happens at each step</strong></summary>

1. **Intake:** the optional IMAP connector reads the mailbox. The address tag gives the department (`+cloud` → `CLOUD`), and a three-level classifier (message structure, file name, content) identifies the CVs. When in doubt, the attachment is kept as a CV.
2. **Reading:** the text is extracted from the PDF or DOCX file.
3. **Candidate profile:** specialty, skills, and years of experience are detected and saved, then HR is notified.
4. **Matching:** the job page ranks its applications by textual similarity. The candidate page compares specialty, seniority, and experience with the job requirements. No candidate is rejected automatically.
5. **Decision:** HR shortlists, retains, or rejects the candidate. The author and date are saved, and a reason is required for a rejection.
6. **Email:** the message is generated from the decision. HR reviews it, then copies it or opens it in their mail client to send it.

</details>

<details>
<summary><strong>What went wrong along the way</strong></summary>

| Problem | Cause | Fix |
|:---|:---|:---|
| Some CVs stayed stuck in `RECEIVED` | Processing started before the database transaction was committed | Processing now starts after the commit (`AFTER_COMMIT` event listener) |
| Some CVs failed at random | The latency simulation drew a delay of 800 to 4000 ms against a 2500 ms limit, so about 47% of attempts failed | The wait is capped at the limit, and the simulation is off by default |

A CV that times out is retried automatically. After three failed attempts it is marked `ERROR`: the file is kept, but it is no longer retried.

</details>

## 🏗 Architecture

```mermaid
flowchart TB
    subgraph Users[People & entry points]
        HR[HR team & hiring managers]
        Candidate[Candidates]
        Inbox[Optional IMAP inbox]
    end

    subgraph Frontend[Angular 19 · localhost:4200]
        UI[Dashboard · Requests · CVs · Public jobs]
    end

    subgraph Backend[Spring Boot 3.3.5 · localhost:8080]
        API[REST controllers /api]
        Security[Spring Security + JWT]
        Domain[Services · Domain logic · JPA]
        Worker[Async CV processing + retry scheduler]
        Mail[Incoming-mail connector]
    end

    subgraph Data[Persistence]
        DB[(PostgreSQL + Flyway)]
        Files[(Local CV file storage)]
    end

    HR --> UI
    Candidate --> UI
    UI -->|HTTP · Angular dev proxy| API
    API --> Security --> Domain
    Domain --> DB
    Domain --> Files
    Domain --> Worker
    Worker -->|PDFBox / Apache POI| Files
    Worker --> DB
    Inbox -.-> Mail --> Domain
```

**Architecture choices**

- **Backend:** REST controllers → application services → Spring Data JPA repositories and PostgreSQL.
- **Authentication:** Stateless JWT-based requests, with role checks at secured endpoints.
- **Database evolution:** Versioned SQL migrations managed by **Flyway**.
- **CV pipeline:** Spring-managed asynchronous tasks, local file storage, PDFBox / Apache POI extraction, keyword classification, and TF-IDF ranking.
- **Frontend:** Angular standalone components, lazy-loaded routes, an HTTP authentication interceptor, route guard, and Bootstrap-based UI.
- **Integration:** Angular's development proxy forwards `/api` requests to the backend on port `8080`.

## 🧰 Tech stack

| Layer | Technologies |
|---|---|
| Frontend | Angular 19, TypeScript, RxJS, Bootstrap 5, Bootstrap Icons |
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring Security, Spring Data JPA |
| Authentication | JWT (JJWT), BCrypt |
| Database | PostgreSQL, Hibernate, Flyway |
| Documents | Apache PDFBox, Apache POI (DOCX) |
| Email intake | Spring Integration Mail / IMAP (**optional**, disabled by default) |
| Testing | JUnit / Spring Boot Test, H2 for backend tests |
| Local tooling | Maven, Node.js / npm, Docker for PostgreSQL |

## 🚀 Getting started

These instructions target **Windows PowerShell**, matching the development setup used for this repository.

### 1. Prerequisites

Install **JDK 17+** (the project targets Java 17), **Maven 3.9+**, **Node.js 20.11+ or a compatible Node 22 release**, **npm**, **Git**, and **Docker Desktop** (or a local PostgreSQL server).

Verify the tools:

```powershell
java -version
mvn -version
node -v
npm -v
docker --version
```

### 2. Clone the monorepo

```powershell
git clone https://github.com/AMIRI-ABDE/ACS-ATS-FullStack.git
cd ACS-ATS-FullStack
```

### 3. Start PostgreSQL

Run once to create a local development database:

```powershell
docker run -d --name ats-postgres -e POSTGRES_DB=ats_db -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 -v ats_pgdata:/var/lib/postgresql/data postgres:16-alpine
```

For subsequent sessions, start the existing container instead:

```powershell
docker start ats-postgres
```

> Already running PostgreSQL? Reuse it. The development configuration expects a database named `ats_db` at `localhost:5432`; adjust [`backend/src/main/resources/application-dev.yml`](backend/src/main/resources/application-dev.yml) or the database credentials as needed.

### 4. Run the backend

Open a **new PowerShell terminal** from the repository root:

```powershell
cd backend
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "postgres"
$env:ATS_JWT_SECRET = "replace-this-with-a-long-random-secret-of-at-least-32-bytes"
mvn spring-boot:run
```

- Backend: **http://localhost:8080**
- Flyway applies the SQL migrations on startup.
- The active `dev` profile seeds development users and email templates when the corresponding tables are empty.
- CV files are stored under `backend/uploads/cv` by default (relative to the backend working directory).

> The values above are **local development examples**, not production credentials. Set a unique random JWT secret and use different database credentials outside a disposable local environment. The development seeder contains demonstration accounts; never expose them publicly.

### 5. Run the frontend

Open a **second PowerShell terminal** from the repository root:

```powershell
cd frontend
npm ci
npm start
```

Open **http://localhost:4200**.

The Angular development server automatically proxies `/api` calls to `http://localhost:8080` using [`frontend/proxy.conf.json`](frontend/proxy.conf.json), as configured in `angular.json`.

### 6. Explore the application

| URL | Purpose |
|---|---|
| `http://localhost:4200/login` | Sign in to the internal workspace |
| `http://localhost:4200/dashboard` | Recruitment overview and KPIs |
| `http://localhost:4200/requests` | Recruitment requests |
| `http://localhost:4200/cvs` | CV review and search |
| `http://localhost:4200/jobs` | Public job listings |
| `http://localhost:8080/api/public/jobs` | Public jobs API |

New installations have development accounts created by `DataSeeder.java` in the `dev` profile. See the seeder for local-only demo credentials, and replace or disable these accounts before deploying to a shared environment.

## 🗂 Repository layout

```text
ACS-ATS-FullStack/
├── backend/
│   ├── pom.xml                         # Maven / Spring Boot build
│   ├── docs/                           # Backend documentation
│   └── src/
│       ├── main/
│       │   ├── java/com/acs/ats/
│       │   │   ├── config/             # Security, async setup, dev seed
│       │   │   ├── controller/         # REST endpoints
│       │   │   ├── service/            # Recruitment, CVs, KPIs
│       │   │   ├── email/              # Optional inbound-email integration
│       │   │   ├── event/              # CV processing events
│       │   │   ├── storage/            # Local CV storage
│       │   │   ├── entity/             # JPA entities
│       │   │   ├── repository/         # Spring Data repositories
│       │   │   └── security/           # JWT processing
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       └── db/migration/       # Flyway migrations
│       └── test/                       # Backend tests
├── frontend/
│   ├── angular.json
│   ├── proxy.conf.json
│   └── src/app/
│       ├── core/                       # Auth, models, API services
│       ├── features/                   # Auth, CVs, jobs, requests, dashboard
│       └── shared/                     # Layout and reusable components
└── README.md
```

## 🔌 API at a glance

The examples below are **route summaries**, not a complete OpenAPI specification. Except for `/api/auth/**` and `/api/public/**`, requests generally require a JWT bearer token.

| Method | Route | Purpose |
|---|---|---|
| `POST` | `/api/auth/login` | Authenticate a user |
| `POST` | `/api/auth/register` | Register a user (**development-only until role assignment is secured**) |
| `GET` / `POST` | `/api/recruitment-requests` | List / create recruitment requests |
| `PATCH` | `/api/recruitment-requests/{id}/status` | Update recruitment request status |
| `PATCH` | `/api/recruitment-requests/{id}/publish` | Publish or unpublish an opening |
| `GET` | `/api/public/jobs` | List published openings |
| `POST` | `/api/public/jobs/{id}/apply` | Apply with a CV (`multipart/form-data`) |
| `GET` / `POST` | `/api/cvs` | Search / upload CVs |
| `GET` | `/api/cvs/search/similar?query=...` | TF-IDF ranked matching |
| `PATCH` | `/api/cvs/{id}/decide` | Record recruiter selection decision |
| `GET` | `/api/dashboard` | Read recruitment KPIs |
| `GET` | `/api/notifications` | Fetch notifications |
| `GET` | `/api/email-templates` | List email templates (HR/admin) |

**Optional email intake:** Configuration instructions are available in [`backend/docs/EMAIL_CONNECTOR.md`](backend/docs/EMAIL_CONNECTOR.md). The IMAP connector is disabled by default and is separate from the email-template preview functionality.

## 🧪 Build & test

**Backend** — from `backend/`:

```powershell
mvn test
mvn clean package
```

**Frontend** — from `frontend/`:

```powershell
npm ci
npm run build
```

> Automated backend tests exist in this repository. A frontend test script and a CI workflow are not configured in the current version; this README does not claim a verified passing build or coverage percentage.

## 🔐 Current scope & security

This is a **development-stage implementation**, not a production-hardened hiring platform.

- **Monolith, not microservices:** the Spring Boot application is a single deployable backend with separated internal modules.
- **Transparent matching:** classification uses keywords; similarity search uses TF-IDF and cosine similarity. Vector embeddings and pgvector are not implemented.
- **Document support:** text-based PDF and DOCX are supported. OCR for scanned PDFs is not included.
- **Email:** IMAP intake can be enabled; existing email-template endpoints render previews, not a full automated outbound-email service.
- **Recruitment pipeline:** the domain models reception, preselection, interviews, decision, and integration, but not every stage has a dedicated end-to-end UI workflow.
- **Important security limitation:** the current registration implementation accepts a role supplied by the client. Restrict role assignment and privileged account creation **before any public deployment**. Also remove development credentials, use externally managed secrets, and review authorization and candidate-data retention.

**Privacy:** Do not commit real candidate CVs, applicant personal data, email passwords, or deployment secrets. Use synthetic records when demonstrating the project.

## 🗺 Roadmap

- [ ] Secure registration and role provisioning; expand role-based access tests.
- [ ] Complete interview scheduling, decision history, and onboarding workflow.
- [ ] Add automated CI for backend tests and frontend builds.
- [ ] Introduce configurable production deployment and secrets management.
- [ ] Evaluate vector-based matching against the existing TF-IDF baseline.
- [ ] Add real application screenshots and a short walkthrough GIF.

## 👨‍💻 Maintainer & project context

Developed by **[Abdessamad Amiri](https://github.com/AMIRI-ABDE)** as a full-stack recruitment-management project built around a Spring Boot / Angular architecture.

This repository may contain organization-specific terminology from its original development context. Publication, reuse, and redistribution must respect the rights and confidentiality requirements of the relevant organization.

**License:** No open-source license is declared in this repository. Do not assume permission to reuse or redistribute the source code.

---

<div align="center">

**Better recruitment starts with a clearer process.**

<sub>Built with Java · Spring Boot · Angular · PostgreSQL</sub>

</div>
