import { bookingApi } from "@/lib/api/bookings";
import type { ApiResponse } from "@/lib/types";
import type { PageResult } from "@/lib/api/bookings";

export type PlatformEntityType =
  | "HOTEL" | "HOSTEL" | "HOUSE" | "TAXI" | "BUS" | "BIKE" | "CAR";

export type PaymentProviderType = "MOCK" | "RAZORPAY" | "STRIPE" | "PAYPAL";
export type FinancePaymentStatus =
  | "PENDING" | "AUTHORIZED" | "CAPTURED" | "FAILED" | "CANCELLED" | "REFUNDED" | "PARTIALLY_REFUNDED";
export type SettlementStatus = "PENDING" | "SCHEDULED" | "PAID" | "FAILED" | "HOLD";
export type PayoutRequestStatus = "PENDING" | "APPROVED" | "PROCESSING" | "PAID" | "FAILED" | "REJECTED";
export type ReportingPeriod = "DAILY" | "WEEKLY" | "MONTHLY" | "YEARLY";

export interface Order {
  id: string;
  orderNumber: string;
  entityType: PlatformEntityType;
  bookingId: string;
  userId: string;
  partnerId: string;
  currency: string;
  subtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  totalAmount: number;
  gstPercent: number;
  status: string;
  description?: string;
  createdAt: string;
}

export interface Payment {
  id: string;
  orderId: string;
  userId: string;
  provider: PaymentProviderType;
  providerPaymentId?: string;
  providerOrderId?: string;
  amount: number;
  currency: string;
  status: FinancePaymentStatus;
  paymentMethod?: string;
  capturedAt?: string;
  refundedAmount: number;
  createdAt: string;
  /** Public Razorpay key id for Checkout */
  checkoutKey?: string;
  receipt?: string;
  /** Amount in paise for Razorpay Checkout */
  amountMinor?: number;
  failureReason?: string;
}

export interface Invoice {
  id: string;
  invoiceNumber: string;
  orderId: string;
  userId: string;
  partnerId: string;
  currency: string;
  subtotal: number;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  totalAmount: number;
  gstNumber?: string;
  gstPercent: number;
  status: string;
  issuedAt: string;
}

export interface Wallet {
  id: string;
  partnerId: string;
  currency: string;
  pendingBalance: number;
  availableBalance: number;
  withdrawableBalance: number;
}

export interface WalletTransaction {
  id: string;
  type: string;
  amount: number;
  currency: string;
  balanceAfter: number;
  description?: string;
  createdAt: string;
}

export interface Settlement {
  id: string;
  settlementNumber: string;
  partnerId: string;
  orderId: string;
  currency: string;
  grossAmount: number;
  platformFee: number;
  commissionAmount: number;
  taxAmount: number;
  partnerEarnings: number;
  status: SettlementStatus;
  scheduledAt?: string;
  paidAt?: string;
  holdReason?: string;
  createdAt: string;
}

export interface Payout {
  id: string;
  partnerId: string;
  amount: number;
  currency: string;
  status: PayoutRequestStatus;
  bankReference?: string;
  approvedAt?: string;
  processedAt?: string;
  createdAt: string;
}

export interface FinanceDashboard {
  period: ReportingPeriod;
  from: string;
  to: string;
  revenue: number;
  commission: number;
  settlements: number;
  refunds: number;
  taxes: number;
  partnerEarnings: number;
  orderCount: number;
  paymentCount: number;
}

export interface PartnerFinanceDashboard {
  partnerId: string;
  period: ReportingPeriod;
  grossEarnings: number;
  platformFees: number;
  settlementsPaid: number;
  pendingSettlements: number;
  withdrawableBalance: number;
  bookingCount: number;
}

export interface Coupon {
  id: string;
  code: string;
  description?: string;
  percentOff?: number;
  flatOff?: number;
  maxDiscount?: number;
  minSubtotal?: number;
  scope: string;
  usageLimit?: number;
  usageCount: number;
  active: boolean;
  validFrom?: string;
  validUntil?: string;
}

// ── Guest ──────────────────────────────────────────────────────────────

export async function getRefundQuote(entityType: PlatformEntityType, bookingId: string) {
  const { data } = await bookingApi.get<ApiResponse<RefundQuote>>("/api/v1/refunds/quote", {
    params: { entityType, bookingId },
  });
  return data;
}

export interface RefundQuote {
  bookingId: string;
  userId: string;
  partnerId?: string;
  currency: string;
  paidAmount: number | string;
  refundableAmount: number | string;
  policyNote: string;
}

export async function createFinanceOrder(entityType: PlatformEntityType, bookingId: string) {
  const { data } = await bookingApi.post<ApiResponse<Order>>("/api/v1/finance/orders", { entityType, bookingId });
  return data;
}

export async function initiatePayment(orderId: string, paymentMethod = "CARD") {
  const idempotencyKey = `pay-${orderId}-${Date.now()}`;
  const { data } = await bookingApi.post<ApiResponse<Payment>>("/api/v1/finance/payments", {
    orderId,
    paymentMethod,
    idempotencyKey,
  });
  return data;
}

export async function verifyPayment(payload: {
  paymentId: string;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<Payment>>("/api/v1/finance/payments/verify", payload);
  return data;
}

export async function cancelPayment(paymentId: string) {
  const { data } = await bookingApi.post<ApiResponse<Payment>>(`/api/v1/finance/payments/${paymentId}/cancel`);
  return data;
}

export async function retryPayment(paymentId: string) {
  const { data } = await bookingApi.post<ApiResponse<Payment>>(`/api/v1/finance/payments/${paymentId}/retry`);
  return data;
}

export async function getOrderByBooking(entityType: PlatformEntityType, bookingId: string) {
  const { data } = await bookingApi.get<ApiResponse<Order>>(
    `/api/v1/finance/orders/by-booking?entityType=${entityType}&bookingId=${bookingId}`
  );
  return data;
}

export async function getMyPayments(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Payment>>>(
    `/api/v1/finance/payments/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function getMyInvoices(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Invoice>>>(
    `/api/v1/finance/invoices/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function downloadInvoice(id: string) {
  const { data } = await bookingApi.get<string>(`/api/v1/finance/invoices/${id}/download`, {
    responseType: "text" as const,
  });
  return data;
}

export async function getGuestFinanceDashboard() {
  const { data } = await bookingApi.get<ApiResponse<FinanceDashboard>>("/api/v1/finance/dashboard");
  return data;
}

export async function validateCoupon(code: string, subtotal: number, vertical?: PlatformEntityType) {
  const params = new URLSearchParams({ code, subtotal: String(subtotal) });
  if (vertical) params.set("vertical", vertical);
  const { data } = await bookingApi.get<ApiResponse<Coupon>>(`/api/v1/finance/coupons/validate?${params}`);
  return data;
}

// ── Partner ────────────────────────────────────────────────────────────

export async function getPartnerFinanceDashboard(period: ReportingPeriod = "MONTHLY") {
  const { data } = await bookingApi.get<ApiResponse<PartnerFinanceDashboard>>(
    `/api/v1/partner/finance/dashboard?period=${period}`
  );
  return data;
}

export async function getPartnerWallet() {
  const { data } = await bookingApi.get<ApiResponse<Wallet>>("/api/v1/partner/finance/wallet");
  return data;
}

export async function getPartnerWalletTransactions(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<WalletTransaction>>>(
    `/api/v1/partner/finance/wallet/transactions?page=${page}&size=${size}`
  );
  return data;
}

export async function getPartnerSettlements(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Settlement>>>(
    `/api/v1/partner/finance/settlements?page=${page}&size=${size}`
  );
  return data;
}

export async function getPartnerFinanceInvoices(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Invoice>>>(
    `/api/v1/partner/finance/invoices?page=${page}&size=${size}`
  );
  return data;
}

export async function requestPayout(amount: number) {
  const { data } = await bookingApi.post<ApiResponse<Payout>>("/api/v1/partner/finance/payouts", { amount });
  return data;
}

export async function getPartnerPayouts(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Payout>>>(
    `/api/v1/partner/finance/payouts?page=${page}&size=${size}`
  );
  return data;
}

// ── Admin ──────────────────────────────────────────────────────────────

export async function getAdminFinanceDashboard(period: ReportingPeriod = "MONTHLY") {
  const { data } = await bookingApi.get<ApiResponse<FinanceDashboard>>(
    `/api/v1/admin/finance/dashboard?period=${period}`
  );
  return data;
}

export async function adminListSettlements(status?: SettlementStatus, page = 0, size = 20) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) params.set("status", status);
  const { data } = await bookingApi.get<ApiResponse<PageResult<Settlement>>>(
    `/api/v1/admin/finance/settlements?${params}`
  );
  return data;
}

export async function adminApproveSettlement(id: string) {
  const { data } = await bookingApi.post<ApiResponse<Settlement>>(`/api/v1/admin/finance/settlements/${id}/approve`);
  return data;
}

export async function adminHoldSettlement(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<Settlement>>(
    `/api/v1/admin/finance/settlements/${id}/hold`, { reason }
  );
  return data;
}

export async function adminMarkSettlementPaid(id: string) {
  const { data } = await bookingApi.post<ApiResponse<Settlement>>(`/api/v1/admin/finance/settlements/${id}/mark-paid`);
  return data;
}

export async function adminListPayouts(status?: PayoutRequestStatus, page = 0, size = 20) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) params.set("status", status);
  const { data } = await bookingApi.get<ApiResponse<PageResult<Payout>>>(`/api/v1/admin/finance/payouts?${params}`);
  return data;
}

export async function adminApprovePayout(id: string) {
  const { data } = await bookingApi.post<ApiResponse<Payout>>(`/api/v1/admin/finance/payouts/${id}/approve`);
  return data;
}

export async function adminRejectPayout(id: string) {
  const { data } = await bookingApi.post<ApiResponse<Payout>>(`/api/v1/admin/finance/payouts/${id}/reject`);
  return data;
}

export async function adminProcessPayout(id: string) {
  const { data } = await bookingApi.post<ApiResponse<Payout>>(`/api/v1/admin/finance/payouts/${id}/process`);
  return data;
}

export async function adminListCoupons(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<PageResult<Coupon>>>(
    `/api/v1/admin/finance/coupons?page=${page}&size=${size}`
  );
  return data;
}

export async function adminCreateCoupon(body: Partial<Coupon> & { code: string }) {
  const { data } = await bookingApi.post<ApiResponse<Coupon>>("/api/v1/admin/finance/coupons", body);
  return data;
}

export async function adminUpdateCoupon(id: string, body: Partial<Coupon>) {
  const { data } = await bookingApi.put<ApiResponse<Coupon>>(`/api/v1/admin/finance/coupons/${id}`, body);
  return data;
}

export async function adminDeleteCoupon(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<void>>(`/api/v1/admin/finance/coupons/${id}`);
  return data;
}

export const PAYMENT_STATUS_LABEL: Record<FinancePaymentStatus, string> = {
  PENDING: "Pending",
  AUTHORIZED: "Authorized",
  CAPTURED: "Paid",
  FAILED: "Failed",
  CANCELLED: "Cancelled",
  REFUNDED: "Refunded",
  PARTIALLY_REFUNDED: "Partially Refunded",
};

export const SETTLEMENT_STATUS_LABEL: Record<SettlementStatus, string> = {
  PENDING: "Pending",
  SCHEDULED: "Scheduled",
  PAID: "Paid",
  FAILED: "Failed",
  HOLD: "On Hold",
};
