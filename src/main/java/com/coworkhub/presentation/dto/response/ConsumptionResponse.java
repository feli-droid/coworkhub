package com.coworkhub.presentation.dto.response;

import java.math.BigDecimal;

public record ConsumptionResponse(
        Long miembroId,
        String miembroNombre,
        String mes,
        String plan,
        BigDecimal horasIncluidas,
        BigDecimal horasUsadas,
        BigDecimal horasRestantes,
        BigDecimal horasExcedentes
) {
}