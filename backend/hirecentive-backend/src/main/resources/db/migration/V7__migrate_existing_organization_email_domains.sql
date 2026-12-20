INSERT INTO organization_email_domains (
    organization_id,
    domain,
    verification_status
)
SELECT
    id,
    LOWER(TRIM(email_domain)),
    'PENDING'
FROM organizations
WHERE email_domain IS NOT NULL
  AND TRIM(email_domain) <> ''
  AND email_domain NOT LIKE '%@%'
    ON CONFLICT (domain) DO NOTHING;