package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.request.RoomRequest;
import com.coworkhub.presentation.dto.response.RoomResponse;

import java.util.List;

public interface RoomService {

    /** Lista todas las salas, o solo las de una sede si sedeId no es null. */
    List<RoomResponse> findAll(Long sedeId);

    RoomResponse findById(Long id);

    RoomResponse create(RoomRequest request);

    RoomResponse update(Long id, RoomRequest request);

    void delete(Long id);
}