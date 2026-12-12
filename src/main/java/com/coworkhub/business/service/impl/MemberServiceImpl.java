package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.persistence.enums.Role;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.dto.request.MemberCreateRequest;
import com.coworkhub.presentation.dto.request.MemberUpdateRequest;
import com.coworkhub.presentation.dto.response.MemberResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final MembershipPlanRepository planRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberServiceImpl(MemberRepository memberRepository,
                             MembershipPlanRepository planRepository,
                             UserAccountRepository userAccountRepository,
                             BookingRepository bookingRepository,
                             PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.planRepository = planRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<MemberResponse> findAll(String nombre, MemberStatus estado) {
        boolean hasName = nombre != null && !nombre.isBlank();
        List<Member> members;
        if (hasName && estado != null) {
            members = memberRepository.findByFullNameContainingIgnoreCaseAndStatusOrderById(nombre.trim(), estado);
        } else if (hasName) {
            members = memberRepository.findByFullNameContainingIgnoreCaseOrderById(nombre.trim());
        } else if (estado != null) {
            members = memberRepository.findByStatusOrderById(estado);
        } else {
            members = memberRepository.findAllByOrderById();
        }
        return toResponses(members);
    }

    @Override
    public MemberResponse findById(Long id) {
        Member member = getMember(id);
        String username = userAccountRepository.findByMemberId(id)
                .map(UserAccount::getUsername)
                .orElse(null);
        return MemberResponse.from(member, username);
    }

    @Override
    @Transactional
    public MemberResponse create(MemberCreateRequest request) {
        String document = request.documento().trim();
        String email = request.email().trim().toLowerCase();
        String username = request.usuario().trim();

        // RN-11: documento, email y usuario únicos
        if (memberRepository.existsByDocumentNumber(document)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con el documento " + document);
        }
        if (memberRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con el email " + email);
        }
        if (userAccountRepository.existsByUsername(username)) {
            throw new BusinessRuleException("RN-11", "Ya existe el usuario '" + username + "'");
        }

        MembershipPlan plan = getPlan(request.planId());

        // 1) Miembro
        Member member = new Member();
        member.setDocumentNumber(document);
        member.setFullName(request.nombreCompleto().trim());
        member.setEmail(email);
        member.setStatus(MemberStatus.ACTIVE);
        member.setPlan(plan);
        memberRepository.save(member);

        // 2) Su cuenta, con rol MEMBER y contraseña en BCrypt
        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(request.contrasena()));
        account.setRole(Role.MEMBER);
        account.setMember(member);
        userAccountRepository.save(account);

        return MemberResponse.from(member, username);
    }

    @Override
    @Transactional
    public MemberResponse update(Long id, MemberUpdateRequest request) {
        Member member = getMember(id);
        String email = request.email().trim().toLowerCase();

        // RN-11: email único (sin contar este mismo miembro)
        if (memberRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con el email " + email);
        }

        member.setFullName(request.nombreCompleto().trim());
        member.setEmail(email);
        member.setPlan(getPlan(request.planId()));
        return findById(id);
    }

    @Override
    @Transactional
    public MemberResponse suspend(Long id) {
        Member member = getMember(id);
        member.setStatus(MemberStatus.SUSPENDED);
        return findById(id);
    }

    @Override
    @Transactional
    public MemberResponse activate(Long id) {
        Member member = getMember(id);
        member.setStatus(MemberStatus.ACTIVE);
        return findById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Member member = getMember(id);
        // RN-12: no se elimina un miembro con reservas
        if (bookingRepository.existsByMemberId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar el miembro porque tiene reservas");
        }
        // Primero su cuenta (tiene la FK hacia el miembro), luego el miembro
        userAccountRepository.findByMemberId(id).ifPresent(userAccountRepository::delete);
        memberRepository.delete(member);
    }

    // ---------- métodos de apoyo ----------

    private Member getMember(Long id) {
        return memberRepository.findWithPlanById(id)
                .orElseThrow(() -> NotFoundException.of("Miembro", id));
    }

    private MembershipPlan getPlan(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> NotFoundException.of("Plan", planId));
    }

    /** Convierte la lista trayendo todos los usuarios en UNA consulta (sin N+1). */
    private List<MemberResponse> toResponses(List<Member> members) {
        if (members.isEmpty()) {
            return List.of();
        }
        List<Long> ids = members.stream().map(Member::getId).toList();
        Map<Long, String> usernames = userAccountRepository.findByMemberIdIn(ids).stream()
                .collect(Collectors.toMap(a -> a.getMember().getId(), UserAccount::getUsername));
        return members.stream()
                .map(m -> MemberResponse.from(m, usernames.get(m.getId())))
                .toList();
    }
}