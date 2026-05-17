package com.explorenext.place.repository;

import com.explorenext.place.entity.ModerationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ModerationLogRepository extends JpaRepository<ModerationLog, UUID> {}
