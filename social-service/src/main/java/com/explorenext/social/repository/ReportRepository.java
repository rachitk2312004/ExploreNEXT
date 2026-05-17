package com.explorenext.social.repository;

import com.explorenext.social.entity.Report;
import com.explorenext.social.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, UUID> {
    Page<Report> findByStatusAndDeletedFalseOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);
}
