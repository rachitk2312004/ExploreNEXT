import { cancelPayment, verifyPayment, type Payment } from "@/lib/api/finance";
import { openRazorpayCheckout } from "@/lib/razorpay";

/** Checkout payload returned by every vertical booking create. */
export type PaymentCheckoutDetails = {
  financeOrderId: string;
  orderNumber?: string;
  paymentId: string;
  provider: string;
  paymentStatus: string;
  entityType: string;
  bookingId: string;
  amount: number;
  currency: string;
  checkoutKey?: string;
  providerOrderId?: string;
  amountMinor?: number;
  receipt?: string;
  holdExpiresAt?: string;
};

/**
 * Unified checkout pipeline for all verticals.
 * If payment is already CAPTURED (MOCK auto-capture), returns immediately.
 */
export async function completeProviderCheckout(
  checkout: PaymentCheckoutDetails,
  opts?: { description?: string; prefill?: { name?: string; email?: string; contact?: string } }
): Promise<Payment> {
  if (checkout.paymentStatus === "CAPTURED") {
    return {
      id: checkout.paymentId,
      orderId: checkout.financeOrderId,
      userId: "",
      provider: checkout.provider as Payment["provider"],
      amount: checkout.amount,
      currency: checkout.currency,
      status: "CAPTURED",
      refundedAmount: 0,
      createdAt: new Date().toISOString(),
      providerPaymentId: checkout.providerOrderId,
      providerOrderId: checkout.providerOrderId,
    };
  }

  if (!checkout.checkoutKey || !checkout.providerOrderId || checkout.amountMinor == null) {
    throw new Error("Checkout details incomplete — payment provider not ready");
  }

  try {
    const result = await openRazorpayCheckout({
      key: checkout.checkoutKey,
      amount: checkout.amountMinor,
      currency: checkout.currency || "INR",
      name: "ExploreNEXT",
      description: opts?.description ?? checkout.orderNumber ?? "Booking payment",
      order_id: checkout.providerOrderId,
      prefill: opts?.prefill,
      notes: {
        financePaymentId: checkout.paymentId,
        financeOrderId: checkout.financeOrderId,
        bookingId: checkout.bookingId,
        entityType: checkout.entityType,
      },
      theme: { color: "#D4A853" },
    });

    const verified = await verifyPayment({
      paymentId: checkout.paymentId,
      razorpayOrderId: result.razorpay_order_id ?? checkout.providerOrderId,
      razorpayPaymentId: result.razorpay_payment_id,
      razorpaySignature: result.razorpay_signature,
    });
    if (!verified.data) {
      throw new Error(verified.message ?? "Payment verification failed");
    }
    return verified.data;
  } catch (err) {
    try {
      await cancelPayment(checkout.paymentId);
    } catch {
      /* ignore */
    }
    throw err;
  }
}
