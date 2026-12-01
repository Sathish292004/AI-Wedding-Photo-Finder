
package com.weddingphotofinder.auth.service;

import com.weddingphotofinder.auth.dto.request.LoginRequest;
import com.weddingphotofinder.auth.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
