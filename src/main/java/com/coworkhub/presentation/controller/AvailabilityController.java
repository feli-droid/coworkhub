package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.presentation.dto.response.RoomResponse;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Salas libres (RF-03). */
@RestController
@RequestMapping("/api/disponibilidad")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    /**
     * GET /api/disponibilidad?sedeId=1&fecha=2026-12-13&horaInicio=09:00&horaFin=11:00
     *     [&capacidadMinima=5] [&equipamientoIds=1&equipamientoIds=4]
     */
    @GetMapping
    public List<RoomResponse> findAvailable(
            @RequestParam Long sedeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
            @RequestParam(required = false) @Min(value = 1, message = "La capacidad mínima debe ser al menos 1") Integer capacidadMinima,
            @RequestParam(required = false) List<Long> equipamientoIds) {

        return availabilityService.findAvailableRooms(sedeId, fecha, horaInicio, horaFin,
                capacidadMinima, equipamientoIds);
    }
}