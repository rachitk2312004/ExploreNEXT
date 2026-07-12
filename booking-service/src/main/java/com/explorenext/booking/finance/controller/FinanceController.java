package com.explorenext.booking.finance.controller;

import com.explorenext.booking.dto.response.ApiResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.finance.coupon.FinanceCouponService;
import com.explorenext.booking.finance.dto.request.CreateOrderRequest;
import com.explorenext.booking.finance.dto.request.InitiatePaymentRequest;
import com.explorenext.booking.finance.dto.request.VerifyPaymentRequest;
import com.explorenext.booking.finance.dto.response.CouponResponse;
import com.explorenext.booking.finance.dto.response.FinanceDashboardResponse;
import com.explorenext.booking.finance.dto.response.InvoiceResponse;
import com.explorenext.booking.finance.dto.response.OrderResponse;
import com.explorenext.booking.finance.dto.response.PaymentResponse;
import com.explorenext.booking.finance.invoice.InvoiceService;
import com.explorenext.booking.finance.order.OrderService;
import com.explorenext.booking.finance.payment.PaymentService;
import com.explorenext.booking.finance.reporting.FinanceReportingService;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/finance")
@RequiredArgsConstructor
@Tag(name = "Finance (Guest)", description = "Orders, payments, invoices, and coupons for authenticated guests")
public class FinanceController {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final InvoiceService invoiceService;
    private final FinanceCouponService couponService;
    private final FinanceReportingService reportingService;

    @PostMapping("/orders")
    @Operation(summary = "Create a finance order for a booking")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(@Valid @RequestBody CreateOrderRequest req) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Order created",
                orderService.createOrder(req.getEntityType(), req.getBookingId(), userId)));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Get an order by id")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Order",
                orderService.getOrderForUser(id, SecurityUtils.currentUserId())));
    }

    @GetMapping("/orders/by-booking")
    @Operation(summary = "Get an order by booking reference")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderByBooking(
            @RequestParam PlatformEntityType entityType,
            @RequestParam UUID bookingId) {
        return ResponseEntity.ok(ApiResponse.success("Order",
                orderService.getByBooking(entityType, bookingId, SecurityUtils.currentUserId())));
    }

    @PostMapping("/payments")
    @Operation(summary = "Initiate payment for an order (provider selected server-side)")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @Valid @RequestBody InitiatePaymentRequest req) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Payment initiated",
                paymentService.initiatePayment(req.getOrderId(), userId, null,
                        req.getIdempotencyKey(), req.getPaymentMethod())));
    }

    @PostMapping("/payments/verify")
    @Operation(summary = "Verify Razorpay Checkout success (signature + provider lookup). Never trust the client alone.")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest req) {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(ApiResponse.success("Payment verified",
                paymentService.verifyCheckout(req.getPaymentId(), userId,
                        req.getRazorpayOrderId(), req.getRazorpayPaymentId(), req.getRazorpaySignature())));
    }

    @PostMapping("/payments/{id}/retry")
    @Operation(summary = "Retry a failed or cancelled payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> retryPayment(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Payment retry initiated",
                paymentService.retryPayment(id, SecurityUtils.currentUserId())));
    }

    @PostMapping("/payments/{id}/cancel")
    @Operation(summary = "Mark a pending payment as cancelled (e.g. user closed Checkout)")
    public ResponseEntity<ApiResponse<PaymentResponse>> cancelPayment(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Payment cancelled",
                paymentService.cancelPayment(id, SecurityUtils.currentUserId())));
    }

    @GetMapping("/payments/{id}")
    @Operation(summary = "Get a payment by id")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Payment",
                paymentService.getPaymentForUser(id, SecurityUtils.currentUserId())));
    }

    @GetMapping("/payments/mine")
    @Operation(summary = "List the guest's payments")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> myPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Payments",
                paymentService.listByUser(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/invoices/mine")
    @Operation(summary = "List the guest's invoices")
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> myInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Invoices",
                invoiceService.listByUser(SecurityUtils.currentUserId(), page, size)));
    }

    @GetMapping("/invoices/{id}")
    @Operation(summary = "Get an invoice by id")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Invoice",
                invoiceService.getInvoiceForUser(id, SecurityUtils.currentUserId())));
    }

    @GetMapping(value = "/invoices/{id}/download", produces = MediaType.TEXT_HTML_VALUE)
    @Operation(summary = "Download invoice as HTML")
    public ResponseEntity<String> downloadInvoice(@PathVariable UUID id) {
        return ResponseEntity.ok(invoiceService.downloadPdfForUser(id, SecurityUtils.currentUserId()));
    }

    @GetMapping("/coupons/validate")
    @Operation(summary = "Validate a coupon code against subtotal and vertical")
    public ResponseEntity<ApiResponse<CouponResponse>> validateCoupon(
            @RequestParam String code,
            @RequestParam BigDecimal subtotal,
            @RequestParam(required = false) PlatformEntityType vertical) {
        return ResponseEntity.ok(ApiResponse.success("Coupon valid",
                couponService.validateCoupon(code, subtotal, vertical, null)));
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Guest payment summary")
    public ResponseEntity<ApiResponse<FinanceDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success("Payment summary",
                reportingService.guestDashboard(SecurityUtils.currentUserId())));
    }
}
