ALTER TABLE organization_email_domains
    ALTER COLUMN verification_token_hash DROP NOT NULL;