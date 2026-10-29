-- =============================================================
-- Atlas ATS — V1 : Schéma initial
-- Couvre : EF-1.1→1.7, EF-2.1→2.4, EF-3.1→3.4, EF-4.2→4.9
-- =============================================================

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    department      VARCHAR(100) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);

CREATE TABLE candidates (
    id                  BIGSERIAL PRIMARY KEY,
    first_name          VARCHAR(100),
    last_name           VARCHAR(100),
    email               VARCHAR(255) UNIQUE,
    phone               VARCHAR(30),
    specialty           VARCHAR(30),
    seniority_level     VARCHAR(20),
    years_of_experience INTEGER,
    skills              TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP
);

CREATE INDEX idx_candidate_email     ON candidates(email);
CREATE INDEX idx_candidate_specialty ON candidates(specialty);
CREATE INDEX idx_candidate_seniority ON candidates(seniority_level);

CREATE TABLE job_descriptions (
    id                   BIGSERIAL PRIMARY KEY,
    title                VARCHAR(255)  NOT NULL,
    contract_type        VARCHAR(20)   NOT NULL,
    specialty            VARCHAR(30)   NOT NULL,
    seniority_level      VARCHAR(20)   NOT NULL,
    min_years_experience INTEGER       NOT NULL,
    technical_skills     TEXT,
    soft_skills          TEXT,
    number_of_positions  INTEGER       NOT NULL,
    description          TEXT,
    created_at           TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP
);

CREATE TABLE recruitment_requests (
    id                   BIGSERIAL PRIMARY KEY,
    requested_by_user_id BIGINT       NOT NULL REFERENCES users(id),
    job_description_id   BIGINT       NOT NULL REFERENCES job_descriptions(id),
    status               VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    deadline             DATE         NOT NULL,
    priority             VARCHAR(10)  NOT NULL,
    department           VARCHAR(100) NOT NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP
);

CREATE INDEX idx_rr_status     ON recruitment_requests(status);
CREATE INDEX idx_rr_department ON recruitment_requests(department);
CREATE INDEX idx_rr_deadline   ON recruitment_requests(deadline);

CREATE TABLE curriculum_vitae (
    id                       BIGSERIAL PRIMARY KEY,
    candidate_id             BIGINT       REFERENCES candidates(id),
    original_file_name       VARCHAR(500) NOT NULL,
    stored_file_path         VARCHAR(500) NOT NULL UNIQUE,
    reception_date           TIMESTAMP    NOT NULL,
    processing_status        VARCHAR(30)  NOT NULL DEFAULT 'RECEIVED',
    selection_status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    selection_motive         TEXT,
    decided_by_user_id       BIGINT       REFERENCES users(id),
    selection_decided_at     TIMESTAMP,
    extracted_data           TEXT,
    department               VARCHAR(100),
    recruitment_request_id   BIGINT       REFERENCES recruitment_requests(id),
    retry_count              INTEGER      NOT NULL DEFAULT 0,
    created_at               TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP
);

CREATE INDEX idx_cv_status     ON curriculum_vitae(processing_status);
CREATE INDEX idx_cv_selection  ON curriculum_vitae(selection_status);
CREATE INDEX idx_cv_reception  ON curriculum_vitae(reception_date);
CREATE INDEX idx_cv_department ON curriculum_vitae(department);

CREATE TABLE pipeline_stages (
    id                       BIGSERIAL PRIMARY KEY,
    candidate_id             BIGINT      NOT NULL REFERENCES candidates(id),
    recruitment_request_id   BIGINT      NOT NULL REFERENCES recruitment_requests(id),
    phase                    VARCHAR(20) NOT NULL,
    entered_at               TIMESTAMP   NOT NULL,
    notes                    TEXT,
    decided_by_user_id       BIGINT      REFERENCES users(id),
    created_at               TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP
);

CREATE INDEX idx_ps_candidate ON pipeline_stages(candidate_id);
CREATE INDEX idx_ps_request   ON pipeline_stages(recruitment_request_id);

CREATE TABLE notifications (
    id                  BIGSERIAL PRIMARY KEY,
    recipient_id        BIGINT      NOT NULL REFERENCES users(id),
    type                VARCHAR(30) NOT NULL,
    message             TEXT        NOT NULL,
    is_read             BOOLEAN     NOT NULL DEFAULT FALSE,
    related_entity_id   BIGINT,
    related_entity_type VARCHAR(50),
    created_at          TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP
);

CREATE INDEX idx_notif_recipient ON notifications(recipient_id);
CREATE INDEX idx_notif_read      ON notifications(is_read);

CREATE TABLE email_templates (
    id                    BIGSERIAL PRIMARY KEY,
    type                  VARCHAR(40) NOT NULL UNIQUE,
    subject               VARCHAR(500) NOT NULL,
    body                  TEXT         NOT NULL,
    personalization_field TEXT,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMP
);
