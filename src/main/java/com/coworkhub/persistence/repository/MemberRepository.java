package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.enums.MemberStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPlanId(Long planId);

    List<Member> findByStatus(MemberStatus status);

    List<Member> findByFullNameContainingIgnoreCase(String fullName);

    List<Member> findByFullNameContainingIgnoreCaseAndStatus(String fullName, MemberStatus status);
}