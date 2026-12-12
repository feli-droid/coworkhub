package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    // ---------- Consultas SIN problema N+1 ----------

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r ORDER BY r.id")
    List<Room> findAllWithDetails();

    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findByLocationIdOrderById(Long locationId);

    @EntityGraph(attributePaths = {"location", "equipment"})
    Optional<Room> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findByLocationIdAndActiveTrueOrderById(Long locationId);

    // ---------- Bloqueo para reservas simultáneas (RN-01) ----------

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    // ---------- Reglas de negocio ----------

    List<Room> findByLocationId(Long locationId);

    boolean existsByLocationId(Long locationId);

    boolean existsByLocationIdAndNameIgnoreCase(Long locationId, String name);

    boolean existsByLocationIdAndNameIgnoreCaseAndIdNot(Long locationId, String name, Long id);

    boolean existsByEquipmentId(Long equipmentId);
}