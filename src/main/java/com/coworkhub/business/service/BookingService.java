package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.request.BookingRequest;
import com.coworkhub.presentation.dto.response.BookingResponse;

public interface BookingService {

    BookingResponse create(BookingRequest request);

    BookingResponse findById(Long id);
}