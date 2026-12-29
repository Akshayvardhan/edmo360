CREATE TABLE roles (
    id          SMALLINT PRIMARY KEY,
    name        VARCHAR(40)  NOT NULL UNIQUE,
    description VARCHAR(200) NOT NULL
);

INSERT INTO roles (id, name, description) VALUES
    (1, 'MARKETING_MANAGER', 'Plans, approves and launches campaigns'),
    (2, 'ADMISSIONS_ADVISOR', 'Sees upcoming events. Has no access to the campaign planner');

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(160) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role_id       SMALLINT     NOT NULL REFERENCES roles (id),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL
);
CREATE UNIQUE INDEX ux_users_email ON users (LOWER(email));

CREATE TABLE campaigns (
    id               UUID PRIMARY KEY,
    title            VARCHAR(120) NOT NULL,
    status           VARCHAR(20)  NOT NULL CHECK (status IN ('PLANNING', 'IN_REVIEW', 'LAUNCHED')),
    created_by       UUID         NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    plan_approved_by UUID REFERENCES users (id),
    plan_approved_at TIMESTAMPTZ,
    version          BIGINT       NOT NULL,
    CHECK (status = 'PLANNING' OR plan_approved_at IS NOT NULL)
);
CREATE INDEX ix_campaigns_updated ON campaigns (updated_at DESC);
CREATE INDEX ix_campaigns_status ON campaigns (status);

CREATE TABLE campaign_briefs (
    campaign_id       UUID PRIMARY KEY REFERENCES campaigns (id),
    event_type        VARCHAR(20)    NOT NULL,
    program           VARCHAR(80)    NOT NULL,
    event_date        DATE           NOT NULL,
    event_time        TIME           NOT NULL,
    audience          VARCHAR(160)   NOT NULL,
    registration_goal INTEGER        NOT NULL CHECK (registration_goal > 0),
    paid_budget       NUMERIC(12, 2) NOT NULL CHECK (paid_budget > 0)
);

CREATE TABLE campaign_recommendations (
    id                    UUID PRIMARY KEY,
    campaign_id           UUID           NOT NULL REFERENCES campaigns (id),
    channel               VARCHAR(20)    NOT NULL,
    position              SMALLINT       NOT NULL,
    audience              VARCHAR(400)   NOT NULL,
    objective             VARCHAR(120)   NOT NULL,
    rationale             VARCHAR(600)   NOT NULL,
    cost_per_registration NUMERIC(10, 2) NOT NULL CHECK (cost_per_registration > 0),
    recommended_budget    NUMERIC(12, 2) NOT NULL CHECK (recommended_budget >= 0),
    budget                NUMERIC(12, 2) NOT NULL CHECK (budget >= 0),
    selected              BOOLEAN        NOT NULL,
    UNIQUE (campaign_id, channel)
);

CREATE TABLE campaign_assets (
    id             UUID PRIMARY KEY,
    campaign_id    UUID          NOT NULL REFERENCES campaigns (id),
    type           VARCHAR(20)   NOT NULL CHECK (type IN ('AD', 'LANDING_PAGE', 'REGISTRATION_FORM')),
    channel        VARCHAR(20),
    headline       VARCHAR(300)  NOT NULL,
    primary_text   VARCHAR(3000) NOT NULL,
    description    VARCHAR(600)  NOT NULL,
    call_to_action VARCHAR(100)  NOT NULL,
    audience       VARCHAR(400)  NOT NULL,
    objective      VARCHAR(120)  NOT NULL,
    status         VARCHAR(20)   NOT NULL CHECK (status IN ('PENDING', 'APPROVED')),
    generator      VARCHAR(20)   NOT NULL,
    variant        INTEGER       NOT NULL,
    revision       INTEGER       NOT NULL,
    approved_by    UUID REFERENCES users (id),
    approved_at    TIMESTAMPTZ,
    updated_at     TIMESTAMPTZ   NOT NULL,
    CHECK ((type = 'AD') = (channel IS NOT NULL)),
    CHECK ((status = 'APPROVED') = (approved_at IS NOT NULL))
);
-- One ad per channel, one landing page and one form per campaign.
CREATE UNIQUE INDEX ux_assets_slot ON campaign_assets (campaign_id, type, COALESCE(channel, ''));

CREATE TABLE landing_page_benefits (
    asset_id UUID         NOT NULL REFERENCES campaign_assets (id),
    position INTEGER      NOT NULL,
    benefit  VARCHAR(200) NOT NULL,
    PRIMARY KEY (asset_id, position)
);

CREATE TABLE registration_forms (
    asset_id UUID PRIMARY KEY REFERENCES campaign_assets (id)
);

CREATE TABLE registration_form_fields (
    form_id    UUID         NOT NULL REFERENCES registration_forms (asset_id),
    position   INTEGER      NOT NULL,
    field_key  VARCHAR(40)  NOT NULL,
    label      VARCHAR(300) NOT NULL,
    field_type VARCHAR(20)  NOT NULL,
    required   BOOLEAN      NOT NULL,
    PRIMARY KEY (form_id, position)
);

-- What went live, frozen at launch.
CREATE TABLE campaign_launches (
    campaign_id             UUID PRIMARY KEY REFERENCES campaigns (id),
    launched_by             UUID           NOT NULL REFERENCES users (id),
    launched_at             TIMESTAMPTZ    NOT NULL,
    total_budget            NUMERIC(12, 2) NOT NULL,
    estimated_registrations INTEGER        NOT NULL
);

CREATE TABLE campaign_launch_channels (
    campaign_id             UUID           NOT NULL REFERENCES campaign_launches (campaign_id),
    position                INTEGER        NOT NULL,
    channel                 VARCHAR(20)    NOT NULL,
    budget                  NUMERIC(12, 2) NOT NULL,
    estimated_registrations INTEGER        NOT NULL,
    PRIMARY KEY (campaign_id, position)
);

CREATE TABLE university_events (
    id         UUID PRIMARY KEY,
    title      VARCHAR(120) NOT NULL,
    event_type VARCHAR(20)  NOT NULL,
    program    VARCHAR(80)  NOT NULL,
    event_date DATE         NOT NULL,
    event_time TIME         NOT NULL,
    location   VARCHAR(120) NOT NULL
);
CREATE INDEX ix_university_events_date ON university_events (event_date);
