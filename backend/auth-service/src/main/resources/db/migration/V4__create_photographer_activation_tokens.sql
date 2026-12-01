CREATE TABLE photographer_activation_tokens (
                                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                                user_id UUID NOT NULL UNIQUE,

                                                token_hash VARCHAR(64) NOT NULL UNIQUE,

                                                expires_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                                used_at TIMESTAMP WITH TIME ZONE,

                                                created_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                                    DEFAULT CURRENT_TIMESTAMP,

                                                CONSTRAINT fk_photographer_activation_user
                                                    FOREIGN KEY (user_id)
                                                        REFERENCES users(id)
                                                        ON DELETE CASCADE
);

CREATE INDEX idx_photographer_activation_token_hash
    ON photographer_activation_tokens(token_hash);