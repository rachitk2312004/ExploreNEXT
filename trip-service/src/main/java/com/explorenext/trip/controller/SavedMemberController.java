package com.explorenext.trip.controller;

import com.explorenext.trip.dto.request.AddTripMemberRequest;
import com.explorenext.trip.dto.response.ApiResponse;
import com.explorenext.trip.entity.SavedTripMember;
import com.explorenext.trip.security.SecurityUtils;
import com.explorenext.trip.service.SavedMemberService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/saved-members")
@RequiredArgsConstructor
@Tag(name = "Saved trip members")
public class SavedMemberController {

    private final SavedMemberService savedMemberService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<SavedTripMember>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Saved members",
                savedMemberService.list(SecurityUtils.currentUserId())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SavedTripMember>> create(@Valid @RequestBody AddTripMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Member saved",
                savedMemberService.save(SecurityUtils.currentUserId(), req)));
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID memberId) {
        savedMemberService.delete(SecurityUtils.currentUserId(), memberId);
        return ResponseEntity.ok(ApiResponse.success("Member deleted", null));
    }
}
