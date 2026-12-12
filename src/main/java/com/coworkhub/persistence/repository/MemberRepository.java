package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.enums.MemberStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    // ---------- Listados con el plan incluido (sin N+1) ----------

    @EntityGraph(attributePaths = "plan")
    List<Member> findAllByOrderById();

    @EntityGraph(attributePaths = "plan")
    List<Member> findByStatusOrderById(MemberStatus status);

    @EntityGraph(attributePaths = "plan")
    List<Member> findByFullNameContainingIgnoreCaseOrderById(String fullName);

    @EntityGraph(attributePaths = "plan")
    List<Member> findByFullNameContainingIgnoreCaseAndStatusOrderById(String fullName, MemberStatus status);

    @EntityGraph(attributePaths = "plan")
    Optional<Member> findWithPlanById(Long id);

    // ---------- Reglas de negocio ----------

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByPlanId(Long planId);
}