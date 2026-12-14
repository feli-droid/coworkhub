package com.coworkhub.security;

import com.coworkhub.persistence.repository.BookingRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Verifica si el recurso pertenece al miembro que inició sesión. */
@Component("ownership")
public class OwnershipChecker {

    private final BookingRepository bookingRepository;

    public OwnershipChecker(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    /** true si el usuario actual es el miembro con ese id. */
    public boolean isMember(Long memberId) {
        Long current = currentMemberId();
        return current != null && current.equals(memberId);
    }

    /** true si la reserva es del miembro que inició sesión. */
    public boolean ownsBooking(Long bookingId) {
        Long current = currentMemberId();
        return current != null && bookingRepository.existsByIdAndMemberId(bookingId, current);
    }

    private Long currentMemberId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthUser user) {
            return user.getMemberId();
        }
        return null;
    }
}