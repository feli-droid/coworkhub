package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** RN-12: no se elimina una sala con reservas. */
    boolean existsByRoomId(Long roomId);

    /** RN-12: no se elimina un miembro con reservas. */
    boolean existsByMemberId(Long memberId);

    /** Listado por miembro (GET /api/reservas?miembroId=). */
    List<Booking> findByMemberIdOrderByStartTimeDesc(Long memberId);

    /** Listado por estado (GET /api/reservas?estado=). */
    List<Booking> findByStatusOrderByStartTimeDesc(BookingStatus status);

    /**
     * Ids de las salas de una sede que tienen reservas (en los estados indicados)
     * que se CRUZAN con el rango [start, end).
     * Se cruzan si: inicioExistente < finPedido Y finExistente > inicioPedido.
     * Si una termina justo cuando empieza la otra, NO se cruzan (RN-01).
     */
    @Query("""
            SELECT DISTINCT b.room.id FROM Booking b
            WHERE b.room.location.id = :locationId
              AND b.status IN :statuses
              AND b.startTime < :end
              AND b.endTime > :start
            """)
    List<Long> findBusyRoomIds(@Param("locationId") Long locationId,
                               @Param("start") LocalDateTime start,
                               @Param("end") LocalDateTime end,
                               @Param("statuses") Collection<BookingStatus> statuses);
}