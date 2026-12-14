package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.presentation.dto.request.BookingRequest;
import com.coworkhub.presentation.dto.request.BookingServiceRequest;
import com.coworkhub.presentation.dto.response.BookingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Reservas", description = "Creación, consulta y ciclo de vida de las reservas (RF-04 a RF-09).")
@RestController
@RequestMapping("/api/reservas")
public class BookingController {

    private static final String STAFF = "hasAnyRole('ADMIN','RECEPTIONIST')";

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Operation(summary = "Crear una reserva",
            description = "Aplica RN-01 a RN-07 y devuelve el costo calculado. MEMBER solo a su nombre.")
    @PreAuthorize(STAFF + " or @ownership.isMember(#request.miembroId())")
    @PostMapping
    public ResponseEntity<BookingResponse> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"salaId": 2, "miembroId": 3, "inicio": "2026-12-15T10:00:00", "fin": "2026-12-15T12:00:00",
                     "asistentes": 3, "servicios": [{"servicioId": 1, "cantidad": 3}, {"servicioId": 3, "cantidad": 1}]}
                    """)))
            @Valid @RequestBody BookingRequest request) {
        BookingResponse created = bookingService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Consultar una reserva", description = "MEMBER solo si la reserva es suya.")
    @PreAuthorize(STAFF + " or @ownership.ownsBooking(#id)")
    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    @Operation(summary = "Listar reservas",
            description = "Con un filtro: miembroId, salaId (+fecha) o estado. MEMBER solo con su propio miembroId.")
    @PreAuthorize(STAFF + " or @ownership.isMember(#miembroId)")
    @GetMapping
    public List<BookingResponse> findAll(
            @Parameter(example = "1") @RequestParam(required = false) Long miembroId,
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) BookingStatus estado) {
        return bookingService.findAll(miembroId, salaId, fecha, estado);
    }

    @Operation(summary = "Agregar un servicio", description = "RN-10: solo mientras la reserva está PENDING.")
    @PreAuthorize(STAFF + " or @ownership.ownsBooking(#id)")
    @PostMapping("/{id}/servicios")
    public BookingResponse addService(
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(examples = @ExampleObject(value = """
                    {"servicioId": 2, "cantidad": 3}
                    """)))
            @Valid @RequestBody BookingServiceRequest request) {
        return bookingService.addService(id, request);
    }

    @Operation(summary = "Quitar un servicio", description = "RN-10: solo mientras la reserva está PENDING.")
    @PreAuthorize(STAFF + " or @ownership.ownsBooking(#id)")
    @DeleteMapping("/{id}/servicios/{servicioId}")
    public ResponseEntity<Void> removeService(@PathVariable Long id, @PathVariable Long servicioId) {
        bookingService.removeService(id, servicioId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Confirmar una reserva", description = "PENDING → CONFIRMED (RN-09).")
    @PreAuthorize(STAFF)
    @PostMapping("/{id}/confirmar")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @Operation(summary = "Cancelar una reserva",
            description = "RN-08: ≥ 24 h sin cargo; entre 24 h y 2 h, 50 % del costo de la sala; < 2 h o ya empezó: 409.")
    @PreAuthorize(STAFF + " or @ownership.ownsBooking(#id)")
    @PostMapping("/{id}/cancelar")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @Operation(summary = "Completar una reserva", description = "CONFIRMED → COMPLETED (RN-09).")
    @PreAuthorize(STAFF)
    @PostMapping("/{id}/completar")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }
}