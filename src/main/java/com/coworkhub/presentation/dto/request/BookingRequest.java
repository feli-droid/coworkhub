package com.coworkhub.presentation.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record BookingRequest(

        @NotNull(message = "La sala es obligatoria")
        Long salaId,

        @NotNull(message = "El miembro es obligatorio")
        Long miembroId,

        @NotNull(message = "La fecha y hora de inicio es obligatoria")
        LocalDateTime inicio,

        @NotNull(message = "La fecha y hora de fin es obligatoria")
        LocalDateTime fin,

        @NotNull(message = "El número de asistentes es obligatorio")
        @Min(value = 1, message = "Debe haber al menos 1 asistente")
        Integer asistentes,

        List<@Valid BookingServiceRequest> servicios
) {
}