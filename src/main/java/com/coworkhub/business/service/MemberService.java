package com.coworkhub.business.service;

import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.presentation.dto.request.MemberCreateRequest;
import com.coworkhub.presentation.dto.request.MemberUpdateRequest;
import com.coworkhub.presentation.dto.response.MemberResponse;

import java.util.List;

public interface MemberService {

    List<MemberResponse> findAll(String nombre, MemberStatus estado);

    MemberResponse findById(Long id);

    MemberResponse create(MemberCreateRequest request);

    MemberResponse update(Long id, MemberUpdateRequest request);

    MemberResponse suspend(Long id);

    MemberResponse activate(Long id);

    void delete(Long id);
}