package com.explorenext.booking.finance.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.finance.dto.request.PayoutRequestDto;
import com.explorenext.booking.finance.dto.response.InvoiceResponse;
import com.explorenext.booking.finance.dto.response.PartnerFinanceDashboardResponse;
import com.explorenext.booking.finance.dto.response.PayoutResponse;
import com.explorenext.booking.finance.dto.response.SettlementResponse;
import com.explorenext.booking.finance.dto.response.WalletResponse;
import com.explorenext.booking.finance.dto.response.WalletTransactionResponse;
import com.explorenext.booking.finance.enums.ReportingPeriod;
import com.explorenext.booking.finance.invoice.InvoiceService;
import com.explorenext.booking.finance.payout.PayoutService;
import com.explorenext.booking.finance.reporting.FinanceReportingService;
import com.explorenext.booking.finance.settlement.SettlementService;
import com.explorenext.booking.finance.wallet.WalletService;
import com.explorenext.booking.security.PartnerAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/partner/finance")
@RequiredArgsConstructor
@Tag(name = "Finance (Partner)", description = "Partner wallet, settlements, invoices, and payouts")
public class PartnerFinanceController {

    private final PartnerAccessService partnerAccess;
    private final FinanceReportingService reportingService;
    private final WalletService walletService;
    private final SettlementService settlementService;
    private final InvoiceService invoiceService;
    private final PayoutService payoutService;

    private Partner partner() {
        return partnerAccess.requirePartner();
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Partner finance dashboard")
    public ResponseEntity<ApiResponse<PartnerFinanceDashboardResponse>> dashboard() {
        Partner partner = partner();
        return ResponseEntity.ok(ApiResponse.success("Finance dashboard",
                reportingService.partnerReport(partner.getId(), ReportingPeriod.MONTHLY)));
    }

    @GetMapping("/wallet")
    @Operation(summary = "Partner wallet balances")
    public ResponseEntity<ApiResponse<WalletResponse>> wallet() {
        return ResponseEntity.ok(ApiResponse.success("Wallet",
                walletService.getBalance(partner().getId())));
    }

    @GetMapping("/wallet/transactions")
    @Operation(summary = "Partner wallet transaction history")
    public ResponseEntity<ApiResponse<PageResponse<WalletTransactionResponse>>> walletTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Wallet transactions",
                walletService.listTransactions(partner().getId(), page, size)));
    }

    @GetMapping("/settlements")
    @Operation(summary = "Partner settlement history")
    public ResponseEntity<ApiResponse<PageResponse<SettlementResponse>>> settlements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Settlements",
                settlementService.listByPartner(partner().getId(), page, size)));
    }

    @GetMapping("/invoices")
    @Operation(summary = "Partner invoices")
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> invoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Invoices",
                invoiceService.listByPartner(partner().getId(), page, size)));
    }

    @PostMapping("/payouts")
    @Operation(summary = "Request a withdrawal from withdrawable balance")
    public ResponseEntity<ApiResponse<PayoutResponse>> requestPayout(@Valid @RequestBody PayoutRequestDto req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Payout requested",
                payoutService.requestPayout(partner().getId(), req)));
    }

    @GetMapping("/payouts")
    @Operation(summary = "Partner payout request history")
    public ResponseEntity<ApiResponse<PageResponse<PayoutResponse>>> payouts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Payouts",
                payoutService.listByPartner(partner().getId(), page, size)));
    }
}
