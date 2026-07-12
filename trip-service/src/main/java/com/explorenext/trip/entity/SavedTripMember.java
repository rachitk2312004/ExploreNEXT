package com.explorenext.trip.entity;

import com.explorenext.trip.enums.IdProofType;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "saved_trip_members")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SavedTripMember extends BaseEntity {
    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;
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
