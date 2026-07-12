package com.explorenext.booking.finance.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.finance.coupon.FinanceCouponService;
import com.explorenext.booking.finance.dto.request.CouponUpsertRequest;
import com.explorenext.booking.finance.dto.request.PromotionUpsertRequest;
import com.explorenext.booking.finance.dto.request.SettlementHoldRequest;
import com.explorenext.booking.finance.dto.response.CouponResponse;
import com.explorenext.booking.finance.dto.response.FinanceDashboardResponse;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.dto.response.PayoutResponse;
import com.explorenext.booking.finance.dto.response.PromotionResponse;
import com.explorenext.booking.finance.dto.response.SettlementResponse;
import com.explorenext.booking.finance.dto.response.WebhookEventResponse;
import com.explorenext.booking.finance.entity.FinanceWebhookEvent;
import com.explorenext.booking.finance.enums.FinancePaymentStatus;
import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import com.explorenext.booking.finance.enums.ReportingPeriod;
import com.explorenext.booking.finance.enums.SettlementStatus;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.payout.PayoutService;
import com.explorenext.booking.finance.reconciliation.PaymentReconciliationService;
import com.explorenext.booking.finance.promotion.PromotionService;
import com.explorenext.booking.finance.reporting.FinanceReportingService;
import com.explorenext.booking.finance.repository.FinanceWebhookEventRepository;
import com.explorenext.booking.finance.settlement.SettlementService;
import org.springframework.data.domain.PageRequest;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/finance")
@RequiredArgsConstructor
@Tag(name = "Finance (Admin)", description = "Admin finance operations, settlements, payouts, coupons, and reports")
public class AdminFinanceController {

    private final FinanceReportingService reportingService;
    private final SettlementService settlementService;
    private final PayoutService payoutService;
    private final FinanceCouponService couponService;
    private final PromotionService promotionService;
    private final PaymentService paymentService;
    private final FinanceWebhookEventRepository webhookEventRepository;
    private final PaymentReconciliationService reconciliationService;

    @GetMapping("/dashboard")
    @Operation(summary = "Admin finance dashboard")
    public ResponseEntity<ApiResponse<FinanceDashboardResponse>> dashboard(
            @RequestParam(defaultValue = "MONTHLY") ReportingPeriod period) {
        return ResponseEntity.ok(ApiResponse.success("Finance dashboard", reportingService.adminDashboard(period)));
    }

    @PostMapping("/reconciliation/run")
    @Operation(summary = "Run payment reconciliation against the active provider")
    public ResponseEntity<ApiResponse<PaymentReconciliationService.ReconciliationReport>> runReconciliation() {
        return ResponseEntity.ok(ApiResponse.success("Reconciliation complete",
                reconciliationService.reconcileRecent()));
    }

    @GetMapping("/payments")
    @Operation(summary = "List payments (optionally filter by status: CAPTURED, FAILED, PENDING, …)")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> payments(
            @RequestParam(required = false) FinancePaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Payments", paymentService.adminList(status, page, size)));
    }

    @PostMapping("/payments/{id}/retry-refund")
    @Operation(summary = "Retry a refund against the payment provider")
    public ResponseEntity<ApiResponse<PaymentResponse>> retryRefund(
            @PathVariable UUID id,
            @RequestParam java.math.BigDecimal amount,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(ApiResponse.success("Refund retried",
                paymentService.adminRetryRefund(id, amount, reason != null ? reason : "Admin retry")));
    }

    @GetMapping("/webhooks")
    @Operation(summary = "List payment webhook events")
    public ResponseEntity<ApiResponse<PageResponse<WebhookEventResponse>>> webhooks(
            @RequestParam(required = false) Boolean processed,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100));
        var result = processed == null
                ? webhookEventRepository.findByDeletedFalseOrderByCreatedAtDesc(pageable)
                : webhookEventRepository.findByProcessedAndDeletedFalseOrderByCreatedAtDesc(processed, pageable);
        return ResponseEntity.ok(ApiResponse.success("Webhook events", PageResponse.from(result.map(this::toWebhookResponse))));
    }

    private WebhookEventResponse toWebhookResponse(FinanceWebhookEvent e) {
        return WebhookEventResponse.builder()
                .id(e.getId())
                .provider(e.getProvider())
                .eventId(e.getEventId())
                .eventType(e.getEventType())
                .verified(e.isVerified())
                .processed(e.isProcessed())
                .processedAt(e.getProcessedAt())
                .retryCount(e.getRetryCount())
                .errorMessage(e.getErrorMessage())
                .createdAt(e.getCreatedAt())
                .build();
    }

    @GetMapping("/settlements")
    @Operation(summary = "List settlements by status")
    public ResponseEntity<ApiResponse<PageResponse<SettlementResponse>>> settlements(
            @RequestParam(required = false) SettlementStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Settlements",
                settlementService.adminList(status, page, size)));
    }

    @PostMapping("/settlements/{id}/approve")
    @Operation(summary = "Approve a settlement")
    public ResponseEntity<ApiResponse<SettlementResponse>> approveSettlement(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Settlement approved", settlementService.adminApprove(id)));
    }

    @PostMapping("/settlements/{id}/hold")
    @Operation(summary = "Place a settlement on hold")
    public ResponseEntity<ApiResponse<SettlementResponse>> holdSettlement(
            @PathVariable UUID id,
            @RequestBody(required = false) SettlementHoldRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Settlement on hold", settlementService.hold(id, reason)));
    }

    @PostMapping("/settlements/{id}/mark-paid")
    @Operation(summary = "Mark a settlement as paid")
    public ResponseEntity<ApiResponse<SettlementResponse>> markSettlementPaid(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Settlement marked paid", settlementService.markPaid(id)));
    }

    @GetMapping("/payouts")
    @Operation(summary = "List payout requests by status")
    public ResponseEntity<ApiResponse<PageResponse<PayoutResponse>>> payouts(
            @RequestParam(required = false) PayoutRequestStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Payouts", payoutService.adminList(status, page, size)));
    }

    @PostMapping("/payouts/{id}/approve")
    @Operation(summary = "Approve a payout request")
    public ResponseEntity<ApiResponse<PayoutResponse>> approvePayout(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Payout approved",
                payoutService.adminApprove(id, SecurityUtils.currentUserId())));
    }

    @PostMapping("/payouts/{id}/reject")
    @Operation(summary = "Reject a payout request")
    public ResponseEntity<ApiResponse<PayoutResponse>> rejectPayout(
            @PathVariable UUID id,
            @RequestBody(required = false) SettlementHoldRequest req) {
        String reason = req == null ? null : req.getReason();
        return ResponseEntity.ok(ApiResponse.success("Payout rejected", payoutService.adminReject(id, reason)));
    }

    @PostMapping("/payouts/{id}/process")
    @Operation(summary = "Process an approved payout")
    public ResponseEntity<ApiResponse<PayoutResponse>> processPayout(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Payout processed", payoutService.processPayout(id)));
    }

    @GetMapping("/coupons")
    @Operation(summary = "List coupons")
    public ResponseEntity<ApiResponse<PageResponse<CouponResponse>>> coupons(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Coupons", couponService.list(page, size)));
    }

    @PostMapping("/coupons")
    @Operation(summary = "Create a coupon")
    public ResponseEntity<ApiResponse<CouponResponse>> createCoupon(@Valid @RequestBody CouponUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Coupon created", couponService.create(req)));
    }

    @PutMapping("/coupons/{id}")
    @Operation(summary = "Update a coupon")
    public ResponseEntity<ApiResponse<CouponResponse>> updateCoupon(
            @PathVariable UUID id,
            @Valid @RequestBody CouponUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Coupon updated", couponService.update(id, req)));
    }

    @DeleteMapping("/coupons/{id}")
    @Operation(summary = "Deactivate a coupon")
    public ResponseEntity<ApiResponse<CouponResponse>> deleteCoupon(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Coupon deactivated", couponService.deactivate(id)));
    }

    @GetMapping("/promotions")
    @Operation(summary = "List promotions")
    public ResponseEntity<ApiResponse<PageResponse<PromotionResponse>>> promotions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Promotions", promotionService.list(page, size)));
    }

    @PostMapping("/promotions")
    @Operation(summary = "Create a promotion")
    public ResponseEntity<ApiResponse<PromotionResponse>> createPromotion(@Valid @RequestBody PromotionUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Promotion created", promotionService.create(req)));
    }

    @PutMapping("/promotions/{id}")
    @Operation(summary = "Update a promotion")
    public ResponseEntity<ApiResponse<PromotionResponse>> updatePromotion(
            @PathVariable UUID id,
            @Valid @RequestBody PromotionUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Promotion updated", promotionService.update(id, req)));
    }

    @GetMapping("/reports/revenue")
    @Operation(summary = "Revenue report for a period")
    public ResponseEntity<ApiResponse<FinanceDashboardResponse>> revenueReport(
            @RequestParam(defaultValue = "MONTHLY") ReportingPeriod period) {
        return ResponseEntity.ok(ApiResponse.success("Revenue report", reportingService.adminDashboard(period)));
    }

    @GetMapping("/reports/settlements")
    @Operation(summary = "Settlements report for a period")
    public ResponseEntity<ApiResponse<FinanceDashboardResponse>> settlementsReport(
            @RequestParam(defaultValue = "MONTHLY") ReportingPeriod period) {
        return ResponseEntity.ok(ApiResponse.success("Settlements report", reportingService.adminDashboard(period)));
    }
}
