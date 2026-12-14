package com.coworkhub.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // activa @PreAuthorize
public class SecurityConfig {

    /** Catálogos: leer = autenticado; crear, editar y eliminar = solo ADMIN. */
    private static final String[] CATALOGS = {
            "/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
            "/api/servicios-adicionales/**", "/api/planes/**"
    };

    private static final String[] PUBLIC = {
            "/actuator/health", "/actuator/health/**",
            "/doc/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
            "/", "/index.html", "/*.html", "/css/**", "/js/**", "/img/**", "/favicon.ico",
            "/error"
    };

    private final SecurityErrorWriter errorWriter;

    public SecurityConfig(SecurityErrorWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC).permitAll()
                        .requestMatchers(HttpMethod.POST, CATALOGS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, CATALOGS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, CATALOGS).hasRole("ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(authenticationEntryPoint()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()));
        return http.build();
    }

    /** 401: sin credenciales o credenciales inválidas. */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, ex) -> errorWriter.write(response, HttpStatus.UNAUTHORIZED,
                "Debe autenticarse con credenciales válidas", "NO_AUTENTICADO");
    }

    /** 403: autenticado, pero sin permiso. */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> errorWriter.write(response, HttpStatus.FORBIDDEN,
                "No tiene permiso para realizar esta acción", "ACCESO_DENEGADO");
    }
}