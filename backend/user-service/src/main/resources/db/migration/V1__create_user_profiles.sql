
CREATE TABLE user_profiles (
                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                               auth_user_id UUID NOT NULL UNIQUE,

                               full_name VARCHAR(150) NOT NULL,
                               email VARCHAR(255) NOT NULL UNIQUE,
                               phone VARCHAR(20),

                               profile_image_url TEXT,

                               created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
