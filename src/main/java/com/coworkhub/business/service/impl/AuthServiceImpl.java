package com.coworkhub.business.service.impl;

import com.coworkhub.business.service.AuthService;
import com.coworkhub.presentation.dto.request.LoginRequest;
import com.coworkhub.presentation.dto.response.LoginResponse;
import com.coworkhub.presentation.dto.response.ProfileResponse;
import com.coworkhub.security.AuthUser;
import com.coworkhub.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // Si el usuario o la contraseña son incorrectos lanza BadCredentialsException -> 401
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.usuario().trim(), request.contrasena()));

        AuthUser user = (AuthUser) auth.getPrincipal();
        return new LoginResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getUsername(),
                user.getRole().name(),
                user.getMemberId());
    }

    @Override
    public ProfileResponse profile(AuthUser user) {
        return new ProfileResponse(user.getUsername(), user.getRole().name(), user.getMemberId());
    }
}