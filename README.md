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

## ⏱ Step-by-step walkthrough

This section follows two real situations, a hiring request and a CV, and shows where the time is saved at each step.

### 1. A hiring request

| | Before (manual) | With ACS ATS |
|:---|:---|:---|
| **Describe the need** | HR notes the details from an email or a call: about 3 min | The department fills in the request form: about 3 min |
| **Publish the job** | HR types everything again in the job post and the LinkedIn text: about 7 min | HR checks the request and publishes it: about 1 min |
| **Total** | **about 10 min** | **about 4 min** |

**Before.** A department emailed or called HR. HR wrote down the important points, then typed them again to create the job post and the LinkedIn announcement. The announcement was free text, written differently each time.

**With the platform.**

1. **The department fills in one structured form.** It is based on the standard form provided by HR: job title, contract type, specialty, seniority, minimum years of experience, technical and soft skills, number of positions, department, priority, and deadline.
2. **HR is notified** in the application as soon as the request arrives.
3. **HR checks the request and publishes it.** The public job page is created from the same data, so nothing is typed twice.
4. **The same data is reused for matching.** The job title, technical skills, and specialty are used to rank the candidates later.

### 2. The journey of a CV

| Step | Before (manual) | With ACS ATS (HR time) |
|:---|:---|:---|
| **1. Find the email and the CV** | 1 min 30 s | 0 (automatic) |
| **2. Read the CV** | 4 min | 0 (automatic extraction) |
| **3. Copy the data into a spreadsheet** | 2 min | 0 (automatic) |
| **4. Compare with the job and rank** | 2 min | about 1 min (review of the best-ranked profile) |
| **5. Record the decision** | 30 s | about 12 s |
| **6. Prepare and send the email** | 1 min | about 18 s |
| **Total** | **about 11 min** | **about 1 min 30 s** |

> **How this was measured:** the "before" times are an estimate made with the HR team, through a meeting and a questionnaire. The platform times for a CV were measured during user acceptance testing. This compares an estimate with a measurement; timing both processes on the same applications would be more reliable.

#### Step 1: the CV arrives

A CV can come from the public job portal, an upload by HR, or the optional email connector. The source is saved and shown on the CV page, so HR always knows how the candidate applied.

For emails, each department has its own sub-address: a message sent to the `+cloud` address goes to the `CLOUD` department. Each attachment then goes through three checks, from the simplest to the most detailed:

| Check | What it looks at | Example |
|:---|:---|:---|
| **1. Structure** | File type and size | A signature logo or a file under 10 KB is ignored |
| **2. File name** | Words such as "cv" or "resume", compared with "letter", "motivation", or "diploma" | `diploma.pdf` is recognized as a certificate |
| **3. Content** | CV headings (experience, education, skills) and date ranges, compared with letter phrases and first-person writing | A text full of dated periods scores as a CV |

**An unclear document is never discarded.** It is kept as a CV so that HR can check it, because losing an application would be the worst mistake.

#### Steps 2 and 3: the CV is read and saved

The original file is stored and its record is saved in the database. A background worker then extracts the text from the PDF or DOCX file and detects the specialty, the skills, and the years of experience. The seniority level is calculated from the years of experience. Everything is saved on the candidate profile, and HR gets a notification when the CV is ready. Nobody has to copy anything.

#### Step 4: candidates are compared with the job

When HR opens a job, the platform ranks the CVs linked to it, from the best match to the weakest. The score comes from **TF-IDF and cosine similarity**: it measures how many important words the CV shares with the job, and rare words count more than common ones.

The candidate page also puts the profile next to the job requirements: specialty, seniority, and years of experience, so a gap is easy to see. The ranking only helps HR decide. **It never rejects anyone.**

#### Step 5: HR decides

HR shortlists, retains, or rejects the candidate in one click. A rejection also needs a written reason.

#### Step 6: the candidate gets an answer

The email is generated from the decision (shortlisted, retained, or rejected), with the candidate's name and the job title already filled in. HR checks it, edits it if needed, then copies it or opens it in their mail client to send it.

### 3. Personal data

The workflow is designed around GDPR principles:

- **No automatic rejection:** every decision is made by a person.
- **Traceability:** the author, the date, and the reason are saved with the decision, and the source is saved with the CV.
- **Justified rejections:** a reason is required to reject a candidate.
- **Reversible decisions:** HR can change a decision later.

### 4. What went wrong along the way

**Some CVs stayed stuck in `RECEIVED`.** The worker sometimes started before the database had finished saving the CV, so it could not find it and stopped. The bug was intermittent, and more likely under load. Processing is now triggered by an event that is sent only after the save is committed (`AFTER_COMMIT`).

**Some CVs failed at random.** An external AI service was planned for a later version, so its response time was simulated to test the automatic retry. The simulated delay was between 0.8 and 4 seconds, with a limit of 2.5 seconds, so about 47% of the attempts failed. Each failure also kept a worker busy for the full delay. The wait now stops at the limit, and the simulation is off by default.

A CV that times out is retried automatically. After three failed attempts it is marked `ERROR`: the file is kept, but it is no longer retried.

### 5. Known limits

- A CV received by email is linked to a **department**, not to a specific job. It can be found with the CV search, but it does not appear in a job's ranking.
- TF-IDF compares words, not meaning: two different words for the same skill do not match.
- A scanned PDF without text cannot be read automatically.

## 🏗 Architecture

<img src="docs/architecture.png" alt="ACS ATS architecture: candidates apply through the Angular job portal or by email, where attachments go through a 3-step check. The Spring Boot application stores the CV, processes it in the background, notifies HR, and ranks it. HR then accepts or rejects the candidate. Data is kept in PostgreSQL and local file storage.">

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
