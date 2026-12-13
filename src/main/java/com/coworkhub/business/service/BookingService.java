package com.coworkhub.business.service;

import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.presentation.dto.request.BookingRequest;
import com.coworkhub.presentation.dto.request.BookingServiceRequest;
import com.coworkhub.presentation.dto.response.BookingResponse;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {

    BookingResponse create(BookingRequest request);

    BookingResponse findById(Long id);

    List<BookingResponse> findAll(Long miembroId, Long salaId, LocalDate fecha, BookingStatus estado);

    BookingResponse addService(Long bookingId, BookingServiceRequest request);

    BookingResponse removeService(Long bookingId, Long serviceId);

    BookingResponse confirm(Long id);

    BookingResponse cancel(Long id);

    BookingResponse complete(Long id);
}