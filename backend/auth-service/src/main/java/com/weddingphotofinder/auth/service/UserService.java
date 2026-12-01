
package com.weddingphotofinder.auth.service;

import com.weddingphotofinder.auth.entity.User;
import com.weddingphotofinder.auth.enums.UserRole;

public interface UserService {

    User createUser(
            String fullName,
            String email,
            String rawPassword,
            UserRole role
    );
}
