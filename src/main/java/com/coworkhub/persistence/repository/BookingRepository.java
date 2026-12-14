package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.enums.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // ---------- RN-12 ----------

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);

    // ---------- Seguridad: dueño de la reserva ----------

    boolean existsByIdAndMemberId(Long id, Long memberId);

    // ---------- Consultas con detalles (sin N+1) ----------

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    Optional<Booking> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findAllByOrderByStartTimeDesc();

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByMemberIdOrderByStartTimeDesc(Long memberId);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByRoomIdOrderByStartTimeAsc(Long roomId);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
            Long roomId, LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByStatusOrderByStartTimeDesc(BookingStatus status);

    // ---------- Disponibilidad ----------

    /** Salas de una sede con reservas que se cruzan con [start, end). */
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

    // ---------- Reglas al crear una reserva ----------

    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.room.id = :roomId
              AND b.status IN :statuses
              AND b.startTime < :end
              AND b.endTime > :start
            """)
    boolean existsOverlapping(@Param("roomId") Long roomId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("statuses") Collection<BookingStatus> statuses);

    /** RN-06 */
    long countByMemberIdAndStatusInAndStartTimeAfter(Long memberId,
                                                     Collection<BookingStatus> statuses,
                                                     LocalDateTime now);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.member.id = :memberId
              AND b.startTime >= :from
              AND b.startTime < :to
              AND (b.status <> :cancelled OR b.cancellationFee > 0)
            """)
    List<Booking> findHoursConsumingInPeriod(@Param("memberId") Long memberId,
                                             @Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to,
                                             @Param("cancelled") BookingStatus cancelled);
}