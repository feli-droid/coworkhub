package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.BookingItem;

import java.math.BigDecimal;

public record BookingItemResponse(
        Long servicioId,
        String nombre,
        Integer cantidad,
        BigDecimal precioUnitarioAplicado,
        BigDecimal subtotal
) {

    public static BookingItemResponse from(BookingItem item) {
        BigDecimal subtotal = item.getAppliedUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new BookingItemResponse(
                item.getService().getId(),
                item.getService().getName(),
                item.getQuantity(),
                item.getAppliedUnitPrice(),
                subtotal
        );
    }
}