package com.explorenext.social.repository;

import com.explorenext.social.entity.AdminAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AdminActionRepository extends JpaRepository<AdminAction, UUID> {}
