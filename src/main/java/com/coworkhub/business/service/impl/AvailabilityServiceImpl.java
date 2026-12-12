package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.response.RoomResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AvailabilityServiceImpl implements AvailabilityService {

    /** Estados que "ocupan" una sala (RN-01). Las CANCELLED y COMPLETED no bloquean. */
    private static final List<BookingStatus> BLOCKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityServiceImpl(LocationRepository locationRepository,
                                   RoomRepository roomRepository,
                                   BookingRepository bookingRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public List<RoomResponse> findAvailableRooms(Long sedeId, LocalDate fecha, LocalTime horaInicio,
                                                 LocalTime horaFin, Integer capacidadMinima,
                                                 List<Long> equipamientoIds) {
        Location location = locationRepository.findById(sedeId)
                .orElseThrow(() -> NotFoundException.of("Sede", sedeId));

        // El rango debe tener sentido
        if (!horaInicio.isBefore(horaFin)) {
            throw new BusinessRuleException("RN-02", "La hora de inicio debe ser anterior a la hora de fin");
        }
        // RN-03: dentro del horario de la sede
        if (horaInicio.isBefore(location.getOpeningTime()) || horaFin.isAfter(location.getClosingTime())) {
            throw new BusinessRuleException("RN-03", "El horario está fuera del horario de la sede ("
                    + location.getOpeningTime() + " a " + location.getClosingTime() + ")");
        }

        LocalDateTime start = LocalDateTime.of(fecha, horaInicio);
        LocalDateTime end = LocalDateTime.of(fecha, horaFin);

        // 1) Salas ocupadas en ese horario (UNA consulta)
        Set<Long> busyRoomIds = new HashSet<>(
                bookingRepository.findBusyRoomIds(sedeId, start, end, BLOCKING_STATUSES));

        // 2) Equipamiento pedido (si lo hay)
        Set<Long> requiredEquipment = (equipamientoIds == null) ? Set.of() : new HashSet<>(equipamientoIds);

        // 3) Salas activas de la sede (UNA consulta, con su equipamiento) y se filtran
        return roomRepository.findByLocationIdAndActiveTrueOrderById(sedeId).stream()
                .filter(room -> !busyRoomIds.contains(room.getId()))
                .filter(room -> capacidadMinima == null || room.getCapacity() >= capacidadMinima)
                .filter(room -> hasAllEquipment(room, requiredEquipment))
                .map(RoomResponse::from)
                .toList();
    }

    private boolean hasAllEquipment(Room room, Set<Long> required) {
        if (required.isEmpty()) {
            return true;
        }
        Set<Long> roomEquipment = room.getEquipment().stream()
                .map(Equipment::getId)
                .collect(Collectors.toSet());
        return roomEquipment.containsAll(required);
    }
}