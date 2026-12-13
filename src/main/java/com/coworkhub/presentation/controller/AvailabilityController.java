package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.presentation.dto.response.RoomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Tag(name = "Disponibilidad", description = "Salas libres de una sede en una fecha y horario (RF-03).")
@RestController
@RequestMapping("/api/disponibilidad")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @Operation(summary = "Salas libres",
            description = "Salas activas sin reservas PENDING o CONFIRMED que se crucen con el horario.")
    @GetMapping
    public List<RoomResponse> findAvailable(
            @Parameter(example = "1") @RequestParam Long sedeId,
            @Parameter(example = "2026-12-15") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(example = "09:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @Parameter(example = "11:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
            @Parameter(description = "Capacidad mínima (opcional)")
            @RequestParam(required = false) @Min(value = 1, message = "La capacidad mínima debe ser al menos 1") Integer capacidadMinima,
            @Parameter(description = "Ids de equipamiento requeridos (opcional)")
            @RequestParam(required = false) List<Long> equipamientoIds) {

        return availabilityService.findAvailableRooms(sedeId, fecha, horaInicio, horaFin,
                capacidadMinima, equipamientoIds);
    }
}