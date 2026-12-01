
CREATE TABLE wedding_events (
                                id UUID PRIMARY KEY,
                                photographer_id UUID NOT NULL,
                                event_name VARCHAR(150) NOT NULL,
                                description TEXT,
                                event_date DATE NOT NULL,
                                venue VARCHAR(255) NOT NULL,
                                status VARCHAR(30) NOT NULL DEFAULT 'UPCOMING',
                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT chk_event_status
                                    CHECK (status IN ('UPCOMING', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_wedding_events_photographer_id
    ON wedding_events(photographer_id);

CREATE INDEX idx_wedding_events_event_date
    ON wedding_events(event_date);
