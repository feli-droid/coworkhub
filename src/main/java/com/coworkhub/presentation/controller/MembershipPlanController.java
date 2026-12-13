package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.presentation.dto.request.MembershipPlanRequest;
import com.coworkhub.presentation.dto.response.MembershipPlanResponse;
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

@Tag(name = "Planes", description = "Catálogo de planes de membresía (RF-01). Crear, actualizar y eliminar: solo ADMIN.")
@RestController
@RequestMapping("/api/planes")
public class MembershipPlanController {

    private final MembershipPlanService planService;

    public MembershipPlanController(MembershipPlanService planService) {
        this.planService = planService;
    }

    @Operation(summary = "Listar planes")
    @GetMapping
    public List<MembershipPlanResponse> findAll() {
        return planService.findAll();
    }

    @Operation(summary = "Consultar un plan")
    @GetMapping("/{id}")
    public MembershipPlanResponse findById(@PathVariable Long id) {
        return planService.findById(id);
    }

    @Operation(summary = "Crear un plan", description = "RN-11: el nombre es único. descuentoExcedente es un porcentaje (0 a 100).")
    @PostMapping
    public ResponseEntity<MembershipPlanResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"nombre": "Estudiante", "horasIncluidasMes": 5, "descuentoExcedente": 10, "maxReservasActivas": 1}
                    """)))
            @Valid @RequestBody MembershipPlanRequest request) {
        MembershipPlanResponse created = planService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Actualizar un plan")
    @PutMapping("/{id}")
    public MembershipPlanResponse update(@PathVariable Long id, @Valid @RequestBody MembershipPlanRequest request) {
        return planService.update(id, request);
    }

    @Operation(summary = "Eliminar un plan", description = "RN-12: no se elimina un plan con miembros.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return ResponseEntity.ok().build();
    }
}