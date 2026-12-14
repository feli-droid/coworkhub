package com.coworkhub.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** Catálogos: leer = autenticado; crear, editar y eliminar = solo ADMIN. */
    private static final String[] CATALOGS = {
            "/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
            "/api/servicios-adicionales/**", "/api/planes/**"
    };

    private static final String[] PUBLIC = {
            "/auth/login",
            "/actuator/health", "/actuator/health/**",
            "/doc/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
            "/", "/index.html", "/*.html", "/css/**", "/js/**", "/img/**", "/favicon.ico",
            "/error"
    };

    private final SecurityErrorWriter errorWriter;
    private final JwtService jwtService;

    public SecurityConfig(SecurityErrorWriter errorWriter, JwtService jwtService) {
        this.errorWriter = errorWriter;
        this.jwtService = jwtService;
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
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()));
        return http.build();
    }

    /** Lo usa POST /auth/login para verificar usuario y contraseña (BCrypt). */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /** 401: sin token, o con un token alterado o vencido. */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, ex) -> errorWriter.write(response, HttpStatus.UNAUTHORIZED,
                "Token ausente, inválido o vencido", "NO_AUTENTICADO");
    }

    /** 403: autenticado, pero sin permiso. */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> errorWriter.write(response, HttpStatus.FORBIDDEN,
                "No tiene permiso para realizar esta acción", "ACCESO_DENEGADO");
    }
}