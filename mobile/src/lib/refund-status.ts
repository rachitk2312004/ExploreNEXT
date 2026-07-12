/** Shared refund status labels for cancel/refund UX. */

export type RefundLifecycleStatus =
  | "NOT_REQUIRED"
  | "PENDING"
  | "PROCESSING"
  | "REFUNDED"
  | "PARTIALLY_REFUNDED"
  | "FAILED"
  | "MANUAL_REVIEW"
  | "REJECTED"
  | "REQUESTED"
  | "APPROVED"
  | "COMPLETED"
  | string;

export function formatRefundStatus(status?: string | null): string {
  if (!status) return "No refund info";
  switch (status) {
    case "NOT_REQUIRED":
      return "No refund due";
    case "PENDING":
    case "REQUESTED":
    case "APPROVED":
      return "Refund pending";
    case "PROCESSING":
      return "Refund processing";
    case "REFUNDED":
    case "COMPLETED":
      return "Refunded";
    case "PARTIALLY_REFUNDED":
      return "Partially refunded";
    case "FAILED":
      return "Refund failed";
    case "MANUAL_REVIEW":
      return "Refund under review";
    case "REJECTED":
      return "Refund rejected";
    default:
      return status;
  }
}

export function isConfirmedRefund(status?: string | null): boolean {
  return status === "REFUNDED" || status === "PARTIALLY_REFUNDED" || status === "COMPLETED";
}

export function cancelToastMessage(booking: {
  refundStatus?: string | null;
  refundAmount?: number | string | null;
  currency?: string | null;
  refundPolicyNote?: string | null;
}): string {
  const status = booking.refundStatus;
  const amount = booking.refundAmount != null ? String(booking.refundAmount) : null;
  const currency = booking.currency ?? "INR";
  if (status === "NOT_REQUIRED") {
    return "Booking cancelled. No refund was due.";
  }
  if (isConfirmedRefund(status) && amount) {
    return `Booking cancelled. ${formatRefundStatus(status)}: ${currency} ${amount}.`;
  }
  if (status === "PROCESSING" || status === "PENDING") {
    return amount
      ? `Booking cancelled. Refund of ${currency} ${amount} is processing.`
      : "Booking cancelled. Refund is processing.";
  }
  if (status === "MANUAL_REVIEW" || status === "FAILED") {
    return "Booking cancelled. Refund needs review — we'll update you shortly.";
  }
  return booking.refundPolicyNote
    ? `Booking cancelled. ${booking.refundPolicyNote}`
    : "Booking cancelled.";
}
