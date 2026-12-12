package com.coworkhub.presentation.dto.request;

import com.coworkhub.persistence.enums.RoomType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record RoomRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotNull(message = "El tipo es obligatorio (MEETING_ROOM, PRIVATE_OFFICE o DESK)")
        RoomType tipo,

        @NotNull(message = "La capacidad es obligatoria")
        @Min(value = 1, message = "La capacidad debe ser al menos 1")
        Integer capacidad,

        @NotNull(message = "La tarifa por hora es obligatoria")
        @DecimalMin(value = "0.0", message = "La tarifa por hora no puede ser negativa")
        @Digits(integer = 8, fraction = 2, message = "La tarifa por hora tiene un formato inválido")
        BigDecimal tarifaHora,

        Boolean activa,

        @NotNull(message = "La sede es obligatoria")
        Long sedeId,

        List<@NotNull(message = "El id de equipamiento no puede ser nulo") Long> equipamientoIds
) {
}