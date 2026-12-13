package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.LocationService;
import com.coworkhub.presentation.dto.request.LocationRequest;
import com.coworkhub.presentation.dto.response.LocationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Sedes", description = "Catálogo de sedes (RF-01). Crear, actualizar y eliminar: solo ADMIN.")
@RestController
@RequestMapping("/api/sedes")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @Operation(summary = "Listar sedes")
    @GetMapping
    public List<LocationResponse> findAll() {
        return locationService.findAll();
    }

    @Operation(summary = "Consultar una sede")
    @GetMapping("/{id}")
    public LocationResponse findById(@PathVariable Long id) {
        return locationService.findById(id);
    }

    @Operation(summary = "Crear una sede", description = "La hora de apertura debe ser anterior a la de cierre.")
    @PostMapping
    public ResponseEntity<LocationResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"nombre": "Sede Sur", "ciudad": "Bogotá", "direccion": "Avenida Boyacá # 30-20",
                     "horaApertura": "08:00", "horaCierre": "20:00"}
                    """)))
            @Valid @RequestBody LocationRequest request) {
        LocationResponse created = locationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Actualizar una sede")
    @PutMapping("/{id}")
    public LocationResponse update(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        return locationService.update(id, request);
    }

    @Operation(summary = "Eliminar una sede", description = "RN-12: no se elimina una sede que tenga salas.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        locationService.delete(id);
        return ResponseEntity.ok().build();
    }
}