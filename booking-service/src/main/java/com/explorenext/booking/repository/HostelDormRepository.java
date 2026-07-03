package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HostelDorm;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelDormRepository extends JpaRepository<HostelDorm, UUID> {
    Optional<HostelDorm> findByIdAndDeletedFalse(UUID id);
    List<HostelDorm> findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(UUID hostelId);
    List<HostelDorm> findByHostel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(UUID hostelId);

    /** Pessimistic write lock to serialize concurrent bed assignment within a dorm. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM HostelDorm d WHERE d.id = :id AND d.deleted = false")
    Optional<HostelDorm> findByIdForUpdate(@Param("id") UUID id);
}
