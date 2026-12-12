package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.MembershipPlan;

import java.math.BigDecimal;

public record MembershipPlanResponse(
        Long id,
        String nombre,
        Integer horasIncluidasMes,
        BigDecimal descuentoExcedente,
        Integer maxReservasActivas
) {

    public static MembershipPlanResponse from(MembershipPlan plan) {
        return new MembershipPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getIncludedHoursPerMonth(),
                plan.getOverageDiscount(),
                plan.getMaxActiveBookings()
        );
    }
}
