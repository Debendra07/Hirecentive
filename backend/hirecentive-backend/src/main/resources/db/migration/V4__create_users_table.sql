
CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    organization_id BIGINT,

    full_name VARCHAR(150) NOT NULL,

    email VARCHAR(255) NOT NULL UNIQUE,

    password_hash VARCHAR(255) NOT NULL,

    role VARCHAR(30) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_users_organization
        FOREIGN KEY (organization_id)
            REFERENCES organizations(id),

    CONSTRAINT chk_users_role
        CHECK (
            role IN (
                     'SUPER_ADMIN',
                     'PLACEMENT_OFFICER',
                     'RECRUITER',
                     'STUDENT',
                     'INTERVIEWER'
                )
            ),

    CONSTRAINT chk_users_status
        CHECK (
            status IN (
                       'ACTIVE',
                       'INACTIVE',
                       'LOCKED'
                )
            ),

    CONSTRAINT chk_super_admin_organization
        CHECK (
            (role = 'SUPER_ADMIN' AND organization_id IS NULL)
                OR
            (role <> 'SUPER_ADMIN' AND organization_id IS NOT NULL)
            )
);

CREATE INDEX idx_users_organization_id
    ON users(organization_id);

CREATE INDEX idx_users_status
    ON users(status);
