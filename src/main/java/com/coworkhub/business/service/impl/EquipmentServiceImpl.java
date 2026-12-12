package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.EquipmentRequest;
import com.coworkhub.presentation.dto.response.EquipmentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final RoomRepository roomRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository, RoomRepository roomRepository) {
        this.equipmentRepository = equipmentRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAll().stream()
                .map(EquipmentResponse::from)
                .toList();
    }

    @Override
    public EquipmentResponse findById(Long id) {
        return EquipmentResponse.from(getEquipment(id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String name = request.nombre().trim();
        if (equipmentRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("RN-11", "Ya existe un equipamiento con el nombre '" + name + "'");
        }
        Equipment equipment = new Equipment();
        equipment.setName(name);
        return EquipmentResponse.from(equipmentRepository.save(equipment));
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = getEquipment(id);
        String name = request.nombre().trim();
        // RN-11: nombre único (sin contar este mismo registro)
        if (equipmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un equipamiento con el nombre '" + name + "'");
        }
        equipment.setName(name);
        return EquipmentResponse.from(equipment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = getEquipment(id);
        if (roomRepository.existsByEquipmentId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar el equipamiento porque está asignado a una o más salas");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Equipamiento", id));
    }
}