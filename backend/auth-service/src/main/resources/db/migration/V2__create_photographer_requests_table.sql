
CREATE TABLE photographer_requests (
                                       id UUID PRIMARY KEY,
                                       full_name VARCHAR(100) NOT NULL,
                                       email VARCHAR(255) NOT NULL,
                                       phone VARCHAR(20),
                                       portfolio_url VARCHAR(500),
                                       experience_years INTEGER,
                                       application_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                       review_message VARCHAR(500),
                                       reviewed_by UUID REFERENCES users(id),
                                       reviewed_at TIMESTAMPTZ,
                                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                       CONSTRAINT chk_photographer_request_status
                                           CHECK (application_status IN ('PENDING', 'APPROVED', 'REJECTED')),

                                       CONSTRAINT chk_photographer_experience
                                           CHECK (experience_years IS NULL OR experience_years >= 0)
);

CREATE INDEX idx_photographer_requests_status
    ON photographer_requests(application_status);

CREATE INDEX idx_photographer_requests_email
    ON photographer_requests(email);

CREATE UNIQUE INDEX uk_photographer_requests_pending_email
    ON photographer_requests(LOWER(email))
    WHERE application_status = 'PENDING';
