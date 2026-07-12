package com.explorenext.trip.entity;

import com.explorenext.trip.enums.IdProofType;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "trip_members")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class TripMember extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;
    @Column(name = "saved_member_id")
    private UUID savedMemberId;
    /** ExploreNEXT user account linked to this companion, if any. */
    @Column(name = "linked_user_id")
    private UUID linkedUserId;
    @Column(name = "full_name", nullable = false)
    private String fullName;
    @Enumerated(EnumType.STRING)
    @Column(name = "id_proof_type")
    private IdProofType idProofType;
    @Column(name = "id_number")
    private String idNumber;
    @Column(name = "id_proof_url")
    private String idProofUrl;
    private Integer age;
    private String gender;
}
