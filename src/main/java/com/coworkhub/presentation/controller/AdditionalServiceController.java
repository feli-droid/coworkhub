package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.presentation.dto.request.AdditionalServiceRequest;
import com.coworkhub.presentation.dto.response.AdditionalServiceResponse;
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

@Tag(name = "Servicios adicionales", description = "Catálogo de servicios adicionales (RF-01). Crear, actualizar y eliminar: solo ADMIN.")
@RestController
@RequestMapping("/api/servicios-adicionales")
public class AdditionalServiceController {

    private final AdditionalServiceService serviceService;

    public AdditionalServiceController(AdditionalServiceService serviceService) {
        this.serviceService = serviceService;
    }

    @Operation(summary = "Listar servicios adicionales")
    @GetMapping
    public List<AdditionalServiceResponse> findAll() {
        return serviceService.findAll();
    }

    @Operation(summary = "Consultar un servicio adicional")
    @GetMapping("/{id}")
    public AdditionalServiceResponse findById(@PathVariable Long id) {
        return serviceService.findById(id);
    }

    @Operation(summary = "Crear un servicio adicional", description = "RN-11: el nombre es único.")
    @PostMapping
    public ResponseEntity<AdditionalServiceResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"nombre": "Snacks", "precioUnitario": 6000}
                    """)))
            @Valid @RequestBody AdditionalServiceRequest request) {
        AdditionalServiceResponse created = serviceService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Actualizar un servicio adicional",
            description = "Cambiar el precio no altera las reservas existentes (guardan el precio aplicado).")
    @PutMapping("/{id}")
    public AdditionalServiceResponse update(@PathVariable Long id,
                                            @Valid @RequestBody AdditionalServiceRequest request) {
        return serviceService.update(id, request);
    }

    @Operation(summary = "Eliminar un servicio adicional", description = "RN-12: no se elimina si está en alguna reserva.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        serviceService.delete(id);
        return ResponseEntity.ok().build();
    }
}