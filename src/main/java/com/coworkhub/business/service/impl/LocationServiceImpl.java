package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.LocationRequest;
import com.coworkhub.presentation.dto.response.LocationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)   // por defecto, todas las operaciones son de solo lectura
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public LocationServiceImpl(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<LocationResponse> findAll() {
        return locationRepository.findAll().stream()
                .map(LocationResponse::from)
                .toList();
    }

    @Override
    public LocationResponse findById(Long id) {
        return LocationResponse.from(getLocation(id));
    }

    @Override
    @Transactional   // escritura
    public LocationResponse create(LocationRequest request) {
        Location location = new Location();
        applyData(location, request);
        return LocationResponse.from(locationRepository.save(location));
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = getLocation(id);
        applyData(location, request);
        return LocationResponse.from(location);   // se guarda solo al terminar la transacción
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Location location = getLocation(id);
        // RN-12: no se elimina una sede que tenga salas
        if (roomRepository.existsByLocationId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar la sede porque tiene salas");
        }
        locationRepository.delete(location);
    }

    // ---------- métodos de apoyo ----------

    private Location getLocation(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Sede", id));
    }

    private void applyData(Location location, LocationRequest request) {
        location.setName(request.nombre().trim());
        location.setCity(request.ciudad().trim());
        location.setAddress(request.direccion().trim());
        location.setOpeningTime(request.horaApertura());
        location.setClosingTime(request.horaCierre());
    }
}