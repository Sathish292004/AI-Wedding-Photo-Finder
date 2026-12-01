
package com.weddingphotofinder.auth.service;

public interface AdminProvisioningService {

    void provisionAdmin(
            String fullName,
            String email,
            String rawPassword
    );
}
