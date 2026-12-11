package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.Location;

import java.time.LocalTime;

public record LocationResponse(
        Long id,
        String nombre,
        String ciudad,
        String direccion,
        LocalTime horaApertura,
        LocalTime horaCierre
) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getName(),
                location.getCity(),
                location.getAddress(),
                location.getOpeningTime(),
                location.getClosingTime()
        );
    }
}