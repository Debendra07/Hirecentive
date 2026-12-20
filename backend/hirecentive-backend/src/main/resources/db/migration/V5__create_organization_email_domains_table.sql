CREATE TABLE organization_email_domains (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    organization_id BIGINT NOT NULL,

    domain VARCHAR(150) NOT NULL UNIQUE,

    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    verification_token_hash VARCHAR(255) NOT NULL,

    verification_attempts INTEGER NOT NULL DEFAULT 0,

    last_verification_attempt_at TIMESTAMPTZ,

    verified_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_organization_email_domains_organization
        FOREIGN KEY (organization_id)
            REFERENCES organizations(id),

    CONSTRAINT chk_organization_email_domains_status
        CHECK (
            verification_status IN (
                'PENDING',
                'VERIFIED',
                'FAILED',
                'REVOKED'
            )
        ),

    CONSTRAINT chk_organization_email_domains_attempts
        CHECK (verification_attempts >= 0)
);

CREATE INDEX idx_organization_email_domains_organization_id
    ON organization_email_domains(organization_id);

CREATE INDEX idx_organization_email_domains_status
    ON organization_email_domains(verification_status);