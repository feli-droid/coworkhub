package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.RoomRequest;
import com.coworkhub.presentation.dto.response.RoomResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;

    public RoomServiceImpl(RoomRepository roomRepository,
                           LocationRepository locationRepository,
                           EquipmentRepository equipmentRepository,
                           BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public List<RoomResponse> findAll(Long sedeId) {
        List<Room> rooms = (sedeId == null)
                ? roomRepository.findAllWithDetails()
                : roomRepository.findByLocationIdOrderById(sedeId);
        return rooms.stream().map(RoomResponse::from).toList();
    }

    @Override
    public RoomResponse findById(Long id) {
        Room room = roomRepository.findWithDetailsById(id)
                .orElseThrow(() -> NotFoundException.of("Sala", id));
        return RoomResponse.from(room);
    }

    @Override
    @Transactional
    public RoomResponse create(RoomRequest request) {
        Location location = getLocation(request.sedeId());
        String name = request.nombre().trim();

        // RN-11: nombre de sala único dentro de su sede
        if (roomRepository.existsByLocationIdAndNameIgnoreCase(location.getId(), name)) {
            throw new BusinessRuleException("RN-11",
                    "Ya existe una sala llamada '" + name + "' en la sede " + location.getName());
        }

        Room room = new Room();
        applyData(room, name, location, request);
        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = roomRepository.findWithDetailsById(id)
                .orElseThrow(() -> NotFoundException.of("Sala", id));
        Location location = getLocation(request.sedeId());
        String name = request.nombre().trim();

        // RN-11: nombre único dentro de su sede (sin contar esta misma sala)
        if (roomRepository.existsByLocationIdAndNameIgnoreCaseAndIdNot(location.getId(), name, id)) {
            throw new BusinessRuleException("RN-11",
                    "Ya existe una sala llamada '" + name + "' en la sede " + location.getName());
        }

        applyData(room, name, location, request);
        return RoomResponse.from(room);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Sala", id));
        // RN-12: no se elimina una sala con reservas (Escenario 11)
        if (bookingRepository.existsByRoomId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar la sala porque tiene reservas");
        }
        roomRepository.delete(room);
    }

    // ---------- métodos de apoyo ----------

    private Location getLocation(Long sedeId) {
        return locationRepository.findById(sedeId)
                .orElseThrow(() -> NotFoundException.of("Sede", sedeId));
    }

    /** Busca los equipamientos por id y verifica que existan todos. */
    private Set<Equipment> getEquipment(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> uniqueIds = new HashSet<>(ids);
        List<Equipment> found = equipmentRepository.findAllById(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            throw new NotFoundException("Uno o más equipamientos no existen: " + uniqueIds);
        }
        return new HashSet<>(found);
    }

    private void applyData(Room room, String name, Location location, RoomRequest request) {
        room.setName(name);
        room.setType(request.tipo());
        room.setCapacity(request.capacidad());
        room.setHourlyRate(request.tarifaHora());
        room.setActive(request.activa() == null || request.activa());
        room.setLocation(location);
        room.getEquipment().clear();
        room.getEquipment().addAll(getEquipment(request.equipamientoIds()));
    }
}