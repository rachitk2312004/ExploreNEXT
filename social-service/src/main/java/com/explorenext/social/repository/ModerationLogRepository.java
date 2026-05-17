package com.explorenext.social.repository;

import com.explorenext.social.entity.ModerationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ModerationLogRepository extends JpaRepository<ModerationLog, UUID> {}
