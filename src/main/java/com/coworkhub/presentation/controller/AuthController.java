package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AuthService;
import com.coworkhub.presentation.dto.request.LoginRequest;
import com.coworkhub.presentation.dto.response.LoginResponse;
import com.coworkhub.presentation.dto.response.ProfileResponse;
import com.coworkhub.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticación", description = "Inicio de sesión con JWT y perfil del usuario (RF-11, RF-14).")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Iniciar sesión", description = "Devuelve un JWT que vence en 60 minutos. Público.")
    @SecurityRequirements   // no requiere token
    @PostMapping("/login")
    public LoginResponse login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = {
                    @ExampleObject(name = "ADMIN", value = "{\"usuario\": \"admin\", \"contrasena\": \"admin123\"}"),
                    @ExampleObject(name = "RECEPTIONIST", value = "{\"usuario\": \"recepcion\", \"contrasena\": \"recepcion123\"}"),
                    @ExampleObject(name = "MEMBER", value = "{\"usuario\": \"ana\", \"contrasena\": \"ana123\"}")
            }))
            @Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Perfil del usuario", description = "Usuario, rol y miembroId del token.")
    @GetMapping("/perfil")
    public ProfileResponse profile(@AuthenticationPrincipal AuthUser user) {
        return authService.profile(user);
    }
}