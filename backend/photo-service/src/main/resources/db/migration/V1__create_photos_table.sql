CREATE TABLE photos (
                        id UUID PRIMARY KEY,

                        event_id UUID NOT NULL,
                        photographer_id UUID NOT NULL,

                        file_name VARCHAR(255) NOT NULL,
                        content_type VARCHAR(100) NOT NULL,
                        file_size BIGINT NOT NULL,

                        image_data BYTEA NOT NULL,
                        thumbnail_data BYTEA,

                        checksum VARCHAR(64) NOT NULL,

                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                        CONSTRAINT chk_photo_file_size
                            CHECK (file_size > 0),

                        CONSTRAINT uq_photo_event_checksum
                            UNIQUE (event_id, checksum)
);

CREATE INDEX idx_photos_event_id
    ON photos(event_id);

CREATE INDEX idx_photos_photographer_id
    ON photos(photographer_id);

CREATE INDEX idx_photos_created_at
    ON photos(created_at);