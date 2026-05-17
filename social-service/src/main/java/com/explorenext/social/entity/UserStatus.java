package com.explorenext.social.entity;

import com.explorenext.social.enums.UserAccountStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_status")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStatus extends BaseEntity {
    @Column(nullable = false, unique = true)
    private UUID userId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private UserAccountStatus status = UserAccountStatus.ACTIVE;
    private String reason;
    private Instant suspendedUntil;
}
