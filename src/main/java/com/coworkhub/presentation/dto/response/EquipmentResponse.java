package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.Equipment;

public record EquipmentResponse(Long id, String nombre) {

    public static EquipmentResponse from(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName());
    }
}