package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HostelPrivateRoom;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelPrivateRoomRepository extends JpaRepository<HostelPrivateRoom, UUID> {
    Optional<HostelPrivateRoom> findByIdAndDeletedFalse(UUID id);
    List<HostelPrivateRoom> findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(UUID hostelId);
    List<HostelPrivateRoom> findByHostel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(UUID hostelId);

    /** Pessimistic write lock to serialize concurrent bookings for one private room. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM HostelPrivateRoom r WHERE r.id = :id AND r.deleted = false")
    Optional<HostelPrivateRoom> findByIdForUpdate(@Param("id") UUID id);
}
