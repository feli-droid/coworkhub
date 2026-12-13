package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.presentation.dto.response.ConsumptionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Service
@Transactional(readOnly = true)
public class ConsumptionServiceImpl implements ConsumptionService {

    private static final BigDecimal SIXTY = BigDecimal.valueOf(60);

    private final MemberRepository memberRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;

    public ConsumptionServiceImpl(MemberRepository memberRepository,
                                  BookingRepository bookingRepository,
                                  Clock clock) {
        this.memberRepository = memberRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    @Override
    public ConsumptionResponse getConsumption(Long memberId, YearMonth mes) {
        Member member = memberRepository.findWithPlanById(memberId)
                .orElseThrow(() -> NotFoundException.of("Miembro", memberId));
        YearMonth month = (mes != null) ? mes : YearMonth.now(clock);

        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();

        // Mismo criterio que RN-07: las canceladas sin cargo devolvieron sus horas
        BigDecimal used = bookingRepository
                .findHoursConsumingInPeriod(memberId, from, to, BookingStatus.CANCELLED)
                .stream()
                .map(b -> BigDecimal.valueOf(Duration.between(b.getStartTime(), b.getEndTime()).toMinutes())
                        .divide(SIXTY, 2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal included = BigDecimal.valueOf(member.getPlan().getIncludedHoursPerMonth())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal remaining = included.subtract(used).max(BigDecimal.ZERO);
        BigDecimal overage = used.subtract(included).max(BigDecimal.ZERO);

        return new ConsumptionResponse(
                member.getId(),
                member.getFullName(),
                month.toString(),
                member.getPlan().getName(),
                included,
                used,
                remaining,
                overage
        );
    }
}
