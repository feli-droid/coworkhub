package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.request.LoginRequest;
import com.coworkhub.presentation.dto.response.LoginResponse;
import com.coworkhub.presentation.dto.response.ProfileResponse;
import com.coworkhub.security.AuthUser;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    ProfileResponse profile(AuthUser user);
}