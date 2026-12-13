package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.*;
import com.coworkhub.persistence.enums.BookingStatus;
import com.coworkhub.persistence.enums.MemberStatus;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.request.BookingRequest;
import com.coworkhub.presentation.dto.request.BookingServiceRequest;
import com.coworkhub.presentation.dto.response.BookingResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    /** Estados que ocupan una sala y cuentan como "activas" (RN-01 y RN-06). */
    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private static final long MIN_MINUTES = 30;
    private static final long MAX_MINUTES = 8 * 60;
    private static final BigDecimal SIXTY = BigDecimal.valueOf(60);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal HALF = new BigDecimal("0.50");

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceRepository serviceRepository;
    private final Clock clock;

    public BookingServiceImpl(BookingRepository bookingRepository,
                              RoomRepository roomRepository,
                              MemberRepository memberRepository,
                              AdditionalServiceRepository serviceRepository,
                              Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.serviceRepository = serviceRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse create(BookingRequest request) {
        // 0) PRIMERO se bloquea la sala: otra solicitud para la misma sala espera aquí
        Room room = roomRepository.findByIdForUpdate(request.salaId())
                .orElseThrow(() -> NotFoundException.of("Sala", request.salaId()));
        Member member = memberRepository.findWithPlanById(request.miembroId())
                .orElseThrow(() -> NotFoundException.of("Miembro", request.miembroId()));

        LocalDateTime start = request.inicio();
        LocalDateTime end = request.fin();
        LocalDateTime now = LocalDateTime.now(clock);

        validateDuration(start, end);                          // RN-02
        validateSchedule(room.getLocation(), start, end, now); // RN-03
        validateRoom(room, request.asistentes());              // RN-04
        validateMemberActive(member);                          // RN-05
        validateActiveBookingsLimit(member, now);              // RN-06

        // RN-01: con la sala bloqueada, se revisa si hay cruce
        if (bookingRepository.existsOverlapping(room.getId(), start, end, ACTIVE_STATUSES)) {
            throw new BusinessRuleException("RN-01", "La sala ya está reservada en ese horario");
        }

        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setAttendees(request.asistentes());
        booking.setStatus(BookingStatus.PENDING);

        if (request.servicios() != null) {
            Map<Long, Integer> quantities = new LinkedHashMap<>();
            request.servicios().forEach(s -> quantities.merge(s.servicioId(), s.cantidad(), Integer::sum));
            quantities.forEach((serviceId, quantity) -> addOrIncreaseItem(booking, serviceId, quantity));
        }
        booking.setRoomCost(calculateRoomCost(member, room, start, end)); // RN-07
        recalculateTotals(booking);

        bookingRepository.save(booking);
        return BookingResponse.from(booking);
    }

    @Override
    public BookingResponse findById(Long id) {
        return BookingResponse.from(getBooking(id));
    }

    @Override
    public List<BookingResponse> findAll(Long miembroId, Long salaId, LocalDate fecha, BookingStatus estado) {
        List<Booking> bookings;
        if (miembroId != null) {
            bookings = bookingRepository.findByMemberIdOrderByStartTimeDesc(miembroId);
        } else if (salaId != null && fecha != null) {
            bookings = bookingRepository.findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                    salaId, fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay());
        } else if (salaId != null) {
            bookings = bookingRepository.findByRoomIdOrderByStartTimeAsc(salaId);
        } else if (estado != null) {
            bookings = bookingRepository.findByStatusOrderByStartTimeDesc(estado);
        } else {
            bookings = bookingRepository.findAllByOrderByStartTimeDesc();
        }
        return bookings.stream().map(BookingResponse::from).toList();
    }

    @Override
    @Transactional
    public BookingResponse addService(Long bookingId, BookingServiceRequest request) {
        Booking booking = getBooking(bookingId);
        requirePendingForServices(booking);                       // RN-10
        addOrIncreaseItem(booking, request.servicioId(), request.cantidad());
        recalculateTotals(booking);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse removeService(Long bookingId, Long serviceId) {
        Booking booking = getBooking(bookingId);
        requirePendingForServices(booking);                       // RN-10
        BookingItem item = booking.getItems().stream()
                .filter(i -> i.getService().getId().equals(serviceId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "La reserva " + bookingId + " no tiene el servicio con id " + serviceId));
        booking.removeItem(item);                                 // orphanRemoval lo borra de la BD
        recalculateTotals(booking);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long id) {
        Booking booking = getBooking(id);
        requireStatus(booking, "confirmar", BookingStatus.PENDING);
        booking.setStatus(BookingStatus.CONFIRMED);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = getBooking(id);
        requireStatus(booking, "cancelar", BookingStatus.PENDING, BookingStatus.CONFIRMED);   // RN-09

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = booking.getStartTime();

        // RN-08: si ya empezó o faltan menos de 2 h, no se puede cancelar
        if (!now.isBefore(start)) {
            throw new BusinessRuleException("RN-08", "La reserva ya empezó y no se puede cancelar");
        }
        Duration untilStart = Duration.between(now, start);
        if (untilStart.compareTo(Duration.ofHours(2)) < 0) {
            throw new BusinessRuleException("RN-08",
                    "No se puede cancelar con menos de 2 horas de anticipación");
        }

        // RN-08: >= 24 h -> sin cargo (y se devuelven las horas); entre 24 h y 2 h -> 50 % del costo de la sala
        BigDecimal fee = untilStart.compareTo(Duration.ofHours(24)) >= 0
                ? BigDecimal.ZERO
                : booking.getRoomCost().multiply(HALF).setScale(2, RoundingMode.HALF_UP);

        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse complete(Long id) {
        Booking booking = getBooking(id);
        requireStatus(booking, "completar", BookingStatus.CONFIRMED);
        booking.setStatus(BookingStatus.COMPLETED);
        return BookingResponse.from(booking);
    }

    // =====================================================================
    // REGLAS DE NEGOCIO (validaciones)
    // =====================================================================

    private void validateDuration(LocalDateTime start, LocalDateTime end) {
        if (!start.isBefore(end)) {
            throw new BusinessRuleException("RN-02", "La hora de inicio debe ser anterior a la hora de fin");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BusinessRuleException("RN-02", "La reserva debe empezar y terminar el mismo día");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            throw new BusinessRuleException("RN-02", "La reserva debe durar entre 30 minutos y 8 horas");
        }
        if (minutes % 30 != 0) {
            throw new BusinessRuleException("RN-02", "La duración debe ser múltiplo de 30 minutos");
        }
    }

    private void validateSchedule(Location location, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (start.toLocalTime().isBefore(location.getOpeningTime())
                || end.toLocalTime().isAfter(location.getClosingTime())) {
            throw new BusinessRuleException("RN-03", "La reserva está fuera del horario de la sede ("
                    + location.getOpeningTime() + " a " + location.getClosingTime() + ")");
        }
        if (start.isBefore(now.plusHours(1))) {
            throw new BusinessRuleException("RN-03",
                    "La reserva debe ser futura y hacerse con al menos 1 hora de anticipación");
        }
    }

    private void validateRoom(Room room, int attendees) {
        if (!room.isActive()) {
            throw new BusinessRuleException("RN-04", "La sala no está activa");
        }
        if (attendees > room.getCapacity()) {
            throw new BusinessRuleException("RN-04",
                    "Los asistentes (" + attendees + ") superan la capacidad de la sala (" + room.getCapacity() + ")");
        }
    }

    private void validateMemberActive(Member member) {
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessRuleException("RN-05", "El miembro está suspendido y no puede reservar");
        }
    }

    private void validateActiveBookingsLimit(Member member, LocalDateTime now) {
        long active = bookingRepository.countByMemberIdAndStatusInAndStartTimeAfter(
                member.getId(), ACTIVE_STATUSES, now);
        int max = member.getPlan().getMaxActiveBookings();
        if (active >= max) {
            throw new BusinessRuleException("RN-06",
                    "El miembro ya tiene " + active + " reservas activas futuras y su plan permite " + max);
        }
    }

    private void requireStatus(Booking booking, String action, BookingStatus... allowed) {
        for (BookingStatus status : allowed) {
            if (booking.getStatus() == status) {
                return;
            }
        }
        throw new BusinessRuleException("RN-09",
                "No se puede " + action + " una reserva en estado " + booking.getStatus());
    }

    private void requirePendingForServices(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10",
                    "Los servicios solo se pueden cambiar mientras la reserva está PENDING (estado actual: "
                            + booking.getStatus() + ")");
        }
    }

    private BigDecimal calculateRoomCost(Member member, Room room, LocalDateTime start, LocalDateTime end) {
        MembershipPlan plan = member.getPlan();
        BigDecimal hours = hoursBetween(start, end);

        BigDecimal used = usedHoursInMonth(member.getId(), YearMonth.from(start));
        BigDecimal included = BigDecimal.valueOf(plan.getIncludedHoursPerMonth());
        BigDecimal remaining = included.subtract(used).max(BigDecimal.ZERO);

        BigDecimal freeHours = hours.min(remaining);
        BigDecimal chargedHours = hours.subtract(freeHours);

        BigDecimal discountFactor = BigDecimal.ONE.subtract(
                plan.getOverageDiscount().divide(HUNDRED, 4, RoundingMode.HALF_UP));

        return chargedHours
                .multiply(room.getHourlyRate())
                .multiply(discountFactor)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // =====================================================================
    // MÉTODOS DE APOYO
    // =====================================================================

    private Booking getBooking(Long id) {
        return bookingRepository.findWithDetailsById(id)
                .orElseThrow(() -> NotFoundException.of("Reserva", id));
    }

    /** Horas que el miembro ya consumió en un mes (para RN-07). */
    private BigDecimal usedHoursInMonth(Long memberId, YearMonth month) {
        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();
        return bookingRepository.findHoursConsumingInPeriod(memberId, from, to, BookingStatus.CANCELLED)
                .stream()
                .map(b -> hoursBetween(b.getStartTime(), b.getEndTime()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal hoursBetween(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return BigDecimal.valueOf(minutes).divide(SIXTY, 2, RoundingMode.HALF_UP);
    }

    private void addOrIncreaseItem(Booking booking, Long serviceId, int quantity) {
        AdditionalService service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> NotFoundException.of("Servicio adicional", serviceId));

        booking.getItems().stream()
                .filter(i -> i.getService().getId().equals(serviceId))
                .findFirst()
                .ifPresentOrElse(
                        existing -> existing.setQuantity(existing.getQuantity() + quantity),
                        () -> {
                            BookingItem item = new BookingItem();
                            item.setService(service);
                            item.setQuantity(quantity);
                            item.setAppliedUnitPrice(service.getUnitPrice());
                            booking.addItem(item);
                        });
    }

    /** costoServicios = Σ cantidad × precio aplicado; costoTotal = costoSala + costoServicios. */
    private void recalculateTotals(Booking booking) {
        BigDecimal servicesCost = booking.getItems().stream()
                .map(i -> i.getAppliedUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        booking.setServicesCost(servicesCost);
        booking.setTotalCost(booking.getRoomCost().add(servicesCost));
    }
}