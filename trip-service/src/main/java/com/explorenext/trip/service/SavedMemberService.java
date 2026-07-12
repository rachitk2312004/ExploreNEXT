package com.explorenext.trip.service;

import com.explorenext.trip.dto.request.AddTripMemberRequest;
import com.explorenext.trip.entity.SavedTripMember;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.repository.SavedTripMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SavedMemberService {
    private final SavedTripMemberRepository repository;

    @Transactional(readOnly = true)
    public List<SavedTripMember> list(UUID ownerId) {
        return repository.findByOwnerUserIdAndDeletedFalseOrderByFullNameAsc(ownerId);
    }

    @Transactional
    public SavedTripMember save(UUID ownerId, AddTripMemberRequest req) {
        SavedTripMember m = SavedTripMember.builder()
                .ownerUserId(ownerId)
                .linkedUserId(req.getLinkedUserId())
                .fullName(req.getFullName())
                .idProofType(req.getIdProofType())
                .idNumber(req.getIdNumber())
                .age(req.getAge())
                .gender(req.getGender())
                .build();
        return repository.save(m);
    }

    @Transactional
    public void delete(UUID ownerId, UUID memberId) {
        SavedTripMember m = repository.findByIdAndOwnerUserIdAndDeletedFalse(memberId, ownerId)
                .orElseThrow(() -> new TripException("Saved member not found", HttpStatus.NOT_FOUND));
        m.setDeleted(true);
        m.setDeletedAt(Instant.now());
        repository.save(m);
    }

    @Transactional(readOnly = true)
    public SavedTripMember get(UUID ownerId, UUID memberId) {
        return repository.findByIdAndOwnerUserIdAndDeletedFalse(memberId, ownerId)
                .orElseThrow(() -> new TripException("Saved member not found", HttpStatus.NOT_FOUND));
    }
}
