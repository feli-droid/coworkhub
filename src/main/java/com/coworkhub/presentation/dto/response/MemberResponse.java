package com.coworkhub.presentation.dto.response;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.enums.MemberStatus;

public record MemberResponse(
        Long id,
        String documento,
        String nombreCompleto,
        String email,
        MemberStatus estado,
        Long planId,
        String planNombre,
        String usuario
) {

    public static MemberResponse from(Member member, String username) {
        return new MemberResponse(
                member.getId(),
                member.getDocumentNumber(),
                member.getFullName(),
                member.getEmail(),
                member.getStatus(),
                member.getPlan().getId(),
                member.getPlan().getName(),
                username
        );
    }
}