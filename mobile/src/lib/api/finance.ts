import { bookingClient } from "./booking-client";
import type { ApiResponse, PageResult } from "./types";

export interface Payment {
  id: string;
  orderId: string;
  amount: number;
  currency: string;
  status: string;
  provider: string;
  providerPaymentId?: string;
  providerOrderId?: string;
  checkoutKey?: string;
  receipt?: string;
  amountMinor?: number;
  createdAt: string;
}

export interface Invoice {
  id: string;
  invoiceNumber: string;
  totalAmount: number;
  currency: string;
  gstPercent: number;
  issuedAt: string;
}

export interface Wallet {
  pendingBalance: number;
  availableBalance: number;
  withdrawableBalance: number;
  currency: string;
}

export async function getMyPayments(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<Payment>>>(
    `/api/v1/finance/payments/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function getMyInvoices(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<Invoice>>>(
    `/api/v1/finance/invoices/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function getPartnerWallet() {
  const { data } = await bookingClient.get<ApiResponse<Wallet>>("/api/v1/partner/finance/wallet");
  return data;
}

export async function getPartnerSettlements(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<Record<string, unknown>>>>(
    `/api/v1/partner/finance/settlements?page=${page}&size=${size}`
  );
  return data;
}

export async function requestPayout(amount: number) {
  const { data } = await bookingClient.post<ApiResponse<Record<string, unknown>>>(
    "/api/v1/partner/finance/payouts",
    { amount }
  );
  return data;
}

export async function getAdminFinanceDashboard(period = "MONTHLY") {
  const { data } = await bookingClient.get<ApiResponse<Record<string, unknown>>>(
    `/api/v1/admin/finance/dashboard?period=${period}`
  );
  return data;
}

export async function validateCoupon(code: string, subtotal: number) {
  const { data } = await bookingClient.get<ApiResponse<Record<string, unknown>>>(
    `/api/v1/finance/coupons/validate?code=${encodeURIComponent(code)}&subtotal=${subtotal}`
  );
  return data;
}

export async function createFinanceOrder(entityType: string, bookingId: string) {
  const { data } = await bookingClient.post<ApiResponse<{ id: string; orderNumber?: string }>>(
    "/api/v1/finance/orders",
    { entityType, bookingId }
  );
  return data;
}

export async function initiatePayment(orderId: string, paymentMethod = "UPI") {
  const { data } = await bookingClient.post<ApiResponse<Payment>>("/api/v1/finance/payments", {
    orderId,
    paymentMethod,
    idempotencyKey: `pay-${orderId}-${Date.now()}`,
  });
  return data;
}

export async function verifyPayment(payload: {
  paymentId: string;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}) {
  const { data } = await bookingClient.post<ApiResponse<Payment>>(
    "/api/v1/finance/payments/verify",
    payload
  );
  return data;
}

export async function cancelPayment(paymentId: string) {
  const { data } = await bookingClient.post<ApiResponse<Payment>>(
    `/api/v1/finance/payments/${paymentId}/cancel`
  );
  return data;
}

export async function retryPayment(paymentId: string) {
  const { data } = await bookingClient.post<ApiResponse<Payment>>(
    `/api/v1/finance/payments/${paymentId}/retry`
  );
  return data;
}

export interface Refund {
  id: string;
  status: string;
  amount: number;
  reason?: string;
  createdAt: string;
}

export type PlatformEntityType =
  | "HOTEL"
  | "HOSTEL"
  | "HOUSE"
  | "TAXI"
  | "BUS"
  | "BIKE"
  | "CAR";

export interface RefundQuote {
  bookingId: string;
  userId: string;
  partnerId?: string;
  currency: string;
  paidAmount: number | string;
  refundableAmount: number | string;
  policyNote: string;
}

export async function getRefundQuote(entityType: PlatformEntityType, bookingId: string) {
  const { data } = await bookingClient.get<ApiResponse<RefundQuote>>("/api/v1/refunds/quote", {
    params: { entityType, bookingId },
  });
  return data;
}

export async function getMyRefunds(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<Refund>>>(
    `/api/v1/refunds?page=${page}&size=${size}`
  );
  return data;
}

export async function getGuestFinanceDashboard() {
  const { data } = await bookingClient.get<ApiResponse<Record<string, unknown>>>("/api/v1/finance/dashboard");
  return data;
}
