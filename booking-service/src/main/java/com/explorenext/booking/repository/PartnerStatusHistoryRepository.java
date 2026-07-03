package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PartnerStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PartnerStatusHistoryRepository extends JpaRepository<PartnerStatusHistory, UUID> {
    List<PartnerStatusHistory> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);
}
