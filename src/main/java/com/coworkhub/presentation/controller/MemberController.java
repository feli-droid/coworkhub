package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.presentation.dto.request.MemberCreateRequest;
import com.coworkhub.presentation.dto.request.MemberUpdateRequest;
import com.coworkhub.presentation.dto.response.ConsumptionResponse;
import com.coworkhub.presentation.dto.response.MemberResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

@Tag(name = "Miembros", description = "Gestión de miembros y su consumo (RF-02, RF-10). ADMIN y RECEPTIONIST; MEMBER solo los suyos.")
@RestController
@RequestMapping("/api/miembros")
public class MemberController {

    private static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private final MemberService memberService;
    private final ConsumptionService consumptionService;

    public MemberController(MemberService memberService, ConsumptionService consumptionService) {
        this.memberService = memberService;
        this.consumptionService = consumptionService;
    }

    @Operation(summary = "Listar miembros", description = "Filtros opcionales por nombre (contiene) y estado.")
    @PreAuthorize(STAFF)
    @GetMapping
    public List<MemberResponse> findAll(
            @Parameter(description = "Parte del nombre", example = "ana") @RequestParam(required = false) String nombre,
            @Parameter(description = "ACTIVE o SUSPENDED") @RequestParam(required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @Operation(summary = "Consultar un miembro", description = "MEMBER solo puede consultar el suyo.")
    @PreAuthorize(STAFF + " or @ownership.isMember(#id)")
    @GetMapping("/{id}")
    public MemberResponse findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @Operation(summary = "Registrar un miembro y su usuario",
            description = "Crea el miembro y su cuenta con rol MEMBER a la vez. RN-11: documento, email y usuario únicos.")
    @PreAuthorize(STAFF)
    @PostMapping
    public ResponseEntity<MemberResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"documento": "1067890123", "nombreCompleto": "Pedro Ramírez", "email": "pedro.ramirez@correo.com",
                     "planId": 1, "usuario": "pedro", "contrasena": "pedro123"}
                    """)))
            @Valid @RequestBody MemberCreateRequest request) {
        MemberResponse created = memberService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Actualizar nombre, email y plan")
    @PreAuthorize(STAFF)
    @PutMapping("/{id}")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberUpdateRequest request) {
        return memberService.update(id, request);
    }

    @Operation(summary = "Suspender un miembro", description = "Un miembro suspendido no puede reservar (RN-05).")
    @PreAuthorize(STAFF)
    @PatchMapping("/{id}/suspender")
    public MemberResponse suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @Operation(summary = "Reactivar un miembro")
    @PreAuthorize(STAFF)
    @PatchMapping("/{id}/activar")
    public MemberResponse activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @Operation(summary = "Eliminar un miembro", description = "RN-12: no se elimina un miembro con reservas.")
    @PreAuthorize(STAFF)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        memberService.delete(id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Consumo del mes", description = "Horas incluidas, usadas, restantes y excedentes (RF-10). MEMBER solo el suyo.")
    @PreAuthorize(STAFF + " or @ownership.isMember(#id)")
    @GetMapping("/{id}/consumo")
    public ConsumptionResponse consumption(
            @PathVariable Long id,
            @Parameter(description = "Mes en formato yyyy-MM (opcional, por defecto el actual)", example = "2026-12")
            @RequestParam(required = false)
            @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "El mes debe tener el formato yyyy-MM")
            String mes) {
        YearMonth month = (mes == null) ? null : YearMonth.parse(mes);
        return consumptionService.getConsumption(id, month);
    }
}