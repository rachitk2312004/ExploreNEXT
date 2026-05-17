package com.explorenext.social.repository;

import com.explorenext.social.entity.AnalyticsSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalyticsSnapshotRepository extends JpaRepository<AnalyticsSnapshot, UUID> {
    Optional<AnalyticsSnapshot> findBySnapshotDateAndPeriodAndDeletedFalse(LocalDate date, String period);
    List<AnalyticsSnapshot> findByPeriodAndDeletedFalseOrderBySnapshotDateDesc(String period);
}
