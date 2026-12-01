
package com.weddingphotofinder.user.security;

import java.util.UUID;

public record UserPrincipal(
        UUID userId,
        String email,
        String role
) {
}
