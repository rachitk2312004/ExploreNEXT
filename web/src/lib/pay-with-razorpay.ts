import {
  cancelPayment,
  createFinanceOrder,
  initiatePayment,
  verifyPayment,
  type PlatformEntityType,
  type Payment,
} from "@/lib/api/finance";
import { openRazorpayCheckout } from "@/lib/razorpay";

/**
 * Full guest payment flow:
 * FinanceOrder → Razorpay Order → Checkout → verify signature server-side.
 */
export async function payBookingWithRazorpay(opts: {
  entityType: PlatformEntityType;
  bookingId: string;
  paymentMethod?: string;
  description?: string;
  prefill?: { name?: string; email?: string; contact?: string };
}): Promise<Payment> {
  const orderRes = await createFinanceOrder(opts.entityType, opts.bookingId);
  const order = orderRes.data;
  if (!order?.id) {
    throw new Error(orderRes.message ?? "Failed to create finance order");
  }

  const payRes = await initiatePayment(order.id, opts.paymentMethod ?? "UPI");
  const payment = payRes.data;
  if (!payment?.id) {
    throw new Error(payRes.message ?? "Failed to initiate payment");
  }

  // Mock provider captures inline — no Checkout needed
  if (payment.status === "CAPTURED") {
    return payment;
  }

  if (!payment.checkoutKey || !payment.providerOrderId || !payment.amountMinor) {
    throw new Error("Payment provider did not return Checkout parameters");
  }

  try {
    const result = await openRazorpayCheckout({
      key: payment.checkoutKey,
      amount: payment.amountMinor,
      currency: payment.currency || "INR",
      name: "ExploreNEXT",
      description: opts.description ?? order.orderNumber,
      order_id: payment.providerOrderId,
      prefill: opts.prefill,
      notes: {
        financePaymentId: payment.id,
        financeOrderId: order.id,
        bookingId: opts.bookingId,
      },
      theme: { color: "#D4A853" },
    });

    const verified = await verifyPayment({
      paymentId: payment.id,
      razorpayOrderId: result.razorpay_order_id ?? payment.providerOrderId!,
      razorpayPaymentId: result.razorpay_payment_id,
      razorpaySignature: result.razorpay_signature,
    });
    if (!verified.data) {
      throw new Error(verified.message ?? "Payment verification failed");
    }
    return verified.data;
  } catch (err) {
    // Best-effort cancel so the guest can retry cleanly
    try {
      await cancelPayment(payment.id);
    } catch {
      /* ignore */
    }
    throw err;
  }
}
