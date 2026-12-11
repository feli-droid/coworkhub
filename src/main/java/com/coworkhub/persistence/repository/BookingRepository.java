package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);

    List<Booking> findByMemberIdOrderByStartTimeDesc(Long memberId);

    List<Booking> findByStatusOrderByStartTimeDesc(BookingStatus status);
}