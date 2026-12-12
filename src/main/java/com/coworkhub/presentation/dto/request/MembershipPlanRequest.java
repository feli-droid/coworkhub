package com.coworkhub.presentation.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record MembershipPlanRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotNull(message = "Las horas incluidas por mes son obligatorias")
        @Min(value = 0, message = "Las horas incluidas no pueden ser negativas")
        Integer horasIncluidasMes,

        @NotNull(message = "El descuento por excedente es obligatorio")
        @DecimalMin(value = "0.0", message = "El descuento no puede ser negativo")
        @DecimalMax(value = "100.0", message = "El descuento no puede superar el 100 %")
        BigDecimal descuentoExcedente,

        @NotNull(message = "El máximo de reservas activas es obligatorio")
        @Min(value = 1, message = "El máximo de reservas activas debe ser al menos 1")
        Integer maxReservasActivas
) {
}