package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Room;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r ORDER BY r.id")
    List<Room> findAllWithDetails();

    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findByLocationIdOrderById(Long locationId);

    @EntityGraph(attributePaths = {"location", "equipment"})
    Optional<Room> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findByLocationIdAndActiveTrueOrderById(Long locationId);

    // ---------- Reglas de negocio ----------

    List<Room> findByLocationId(Long locationId);

    boolean existsByLocationId(Long locationId);

    boolean existsByLocationIdAndNameIgnoreCase(Long locationId, String name);

    boolean existsByLocationIdAndNameIgnoreCaseAndIdNot(Long locationId, String name, Long id);

    boolean existsByEquipmentId(Long equipmentId);
}