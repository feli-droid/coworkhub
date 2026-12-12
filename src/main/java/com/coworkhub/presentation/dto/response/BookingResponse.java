package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Datos de salida de una reserva, con el costo calculado. */
public record BookingResponse(
        Long id,
        Long salaId,
        String salaNombre,
        String sedeNombre,
        Long miembroId,
        String miembroNombre,
        LocalDateTime inicio,
        LocalDateTime fin,
        Integer asistentes,
        BookingStatus estado,
        BigDecimal costoSala,
        BigDecimal costoServicios,
        BigDecimal costoTotal,
        BigDecimal cargoCancelacion,
        List<BookingItemResponse> servicios
) {

    public static BookingResponse from(Booking booking) {
        List<BookingItemResponse> items = booking.getItems().stream()
                .sorted(Comparator.comparing(i -> i.getService().getId()))
                .map(BookingItemResponse::from)
                .toList();

        return new BookingResponse(
                booking.getId(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getRoom().getLocation().getName(),
                booking.getMember().getId(),
                booking.getMember().getFullName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getAttendees(),
                booking.getStatus(),
                booking.getRoomCost(),
                booking.getServicesCost(),
                booking.getTotalCost(),
                booking.getCancellationFee(),
                items
        );
    }
}