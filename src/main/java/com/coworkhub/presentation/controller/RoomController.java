package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.RoomService;
import com.coworkhub.presentation.dto.request.RoomRequest;
import com.coworkhub.presentation.dto.response.RoomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Salas", description = "Catálogo de salas con su equipamiento (RF-01). Crear, actualizar y eliminar: solo ADMIN.")
@RestController
@RequestMapping("/api/salas")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @Operation(summary = "Listar salas", description = "Con sedeId devuelve solo las salas de esa sede.")
    @GetMapping
    public List<RoomResponse> findAll(
            @Parameter(description = "Id de la sede (opcional)", example = "1")
            @RequestParam(required = false) Long sedeId) {
        return roomService.findAll(sedeId);
    }

    @Operation(summary = "Consultar una sala")
    @GetMapping("/{id}")
    public RoomResponse findById(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @Operation(summary = "Crear una sala", description = "RN-11: el nombre es único dentro de su sede.")
    @PostMapping
    public ResponseEntity<RoomResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"nombre": "Sala Magdalena", "tipo": "MEETING_ROOM", "capacidad": 6, "tarifaHora": 45000,
                     "activa": true, "sedeId": 1, "equipamientoIds": [1, 2]}
                    """)))
            @Valid @RequestBody RoomRequest request) {
        RoomResponse created = roomService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Actualizar una sala")
    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @Operation(summary = "Eliminar una sala", description = "RN-12: no se elimina una sala con reservas.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return ResponseEntity.ok().build();
    }
}