package com.explorenext.booking.repository;

import com.explorenext.booking.entity.HostelBed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelBedRepository extends JpaRepository<HostelBed, UUID> {
    Optional<HostelBed> findByIdAndDeletedFalse(UUID id);
    List<HostelBed> findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(UUID dormId);
    long countByDorm_IdAndDeletedFalse(UUID dormId);
}
