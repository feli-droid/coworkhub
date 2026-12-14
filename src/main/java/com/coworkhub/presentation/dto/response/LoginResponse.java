package com.coworkhub.presentation.dto.response;

public record LoginResponse(
        String token,
        String tipo,
        long expiraEnSegundos,
        String usuario,
        String rol,
        Long miembroId
) {
}