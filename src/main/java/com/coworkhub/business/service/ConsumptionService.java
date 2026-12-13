package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.response.ConsumptionResponse;

import java.time.YearMonth;

public interface ConsumptionService {

    /** Consumo de horas del plan en un mes. Si mes es null, usa el mes actual. */
    ConsumptionResponse getConsumption(Long memberId, YearMonth mes);
}