package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.presentation.dto.request.MembershipPlanRequest;
import com.coworkhub.presentation.dto.response.MembershipPlanResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MembershipPlanServiceImpl implements MembershipPlanService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;

    public MembershipPlanServiceImpl(MembershipPlanRepository planRepository, MemberRepository memberRepository) {
        this.planRepository = planRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    public List<MembershipPlanResponse> findAll() {
        return planRepository.findAll().stream()
                .map(MembershipPlanResponse::from)
                .toList();
    }

    @Override
    public MembershipPlanResponse findById(Long id) {
        return MembershipPlanResponse.from(getPlan(id));
    }

    @Override
    @Transactional
    public MembershipPlanResponse create(MembershipPlanRequest request) {
        String name = request.nombre().trim();
        // RN-11: nombre único
        if (planRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException("RN-11", "Ya existe un plan con el nombre '" + name + "'");
        }
        MembershipPlan plan = new MembershipPlan();
        applyData(plan, name, request);
        return MembershipPlanResponse.from(planRepository.save(plan));
    }

    @Override
    @Transactional
    public MembershipPlanResponse update(Long id, MembershipPlanRequest request) {
        MembershipPlan plan = getPlan(id);
        String name = request.nombre().trim();
        // RN-11: nombre único (sin contar este mismo registro)
        if (planRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un plan con el nombre '" + name + "'");
        }
        applyData(plan, name, request);
        return MembershipPlanResponse.from(plan);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MembershipPlan plan = getPlan(id);
        if (memberRepository.existsByPlanId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar el plan porque tiene miembros asociados");
        }
        planRepository.delete(plan);
    }

    private MembershipPlan getPlan(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> NotFoundException.of("Plan", id));
    }

    private void applyData(MembershipPlan plan, String name, MembershipPlanRequest request) {
        plan.setName(name);
        plan.setIncludedHoursPerMonth(request.horasIncluidasMes());
        plan.setOverageDiscount(request.descuentoExcedente());
        plan.setMaxActiveBookings(request.maxReservasActivas());
    }
}