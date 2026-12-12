package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.enums.RoomType;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/** Datos de salida de una sala, con su sede y su equipamiento. */
public record RoomResponse(
        Long id,
        String nombre,
        RoomType tipo,
        Integer capacidad,
        BigDecimal tarifaHora,
        boolean activa,
        Long sedeId,
        String sedeNombre,
        List<EquipmentResponse> equipamiento
) {

    public static RoomResponse from(Room room) {
        List<EquipmentResponse> equipment = room.getEquipment().stream()
                .sorted(Comparator.comparing(e -> e.getId()))
                .map(EquipmentResponse::from)
                .toList();

        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getType(),
                room.getCapacity(),
                room.getHourlyRate(),
                room.isActive(),
                room.getLocation().getId(),
                room.getLocation().getName(),
                equipment
        );
    }
}