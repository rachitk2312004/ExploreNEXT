import { Platform } from "react-native";
import {
  cancelPayment,
  createFinanceOrder,
  initiatePayment,
  verifyPayment,
  type Payment,
} from "./api/finance";

type CheckoutSuccess = {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
};

/**
 * Opens the official Razorpay native Checkout (react-native-razorpay).
 * Requires a dev/production build (not Expo Go).
 */
async function openNativeCheckout(options: {
  key: string;
  amount: number;
  currency: string;
  order_id: string;
  name?: string;
  description?: string;
  prefill?: { email?: string; contact?: string; name?: string };
}): Promise<CheckoutSuccess> {
  const RazorpayCheckout = (await import("react-native-razorpay")).default;
  try {
    const result = await RazorpayCheckout.open({
      key: options.key,
      amount: String(options.amount),
      currency: options.currency,
      order_id: options.order_id,
      name: options.name ?? "ExploreNEXT",
      description: options.description ?? "Booking payment",
      prefill: options.prefill ?? {},
      theme: { color: "#D4A853" },
    });
    if (!result.razorpay_order_id) {
      throw new Error("Incomplete payment response from Razorpay");
    }
    return {
      razorpay_payment_id: result.razorpay_payment_id,
      razorpay_order_id: result.razorpay_order_id,
      razorpay_signature: result.razorpay_signature,
    };
  } catch (err) {
    const e = err as { description?: string; code?: number | string };
    const message =
      e?.description ||
      (e?.code === 0 || e?.code === "0" ? "Payment cancelled" : "Payment failed");
    throw new Error(message);
  }
}

export async function payBookingWithRazorpay(opts: {
  entityType: string;
  bookingId: string;
  paymentMethod?: string;
  description?: string;
}): Promise<Payment> {
  const orderRes = await createFinanceOrder(opts.entityType, opts.bookingId);
  const orderId = orderRes.data?.id;
  if (!orderId) {
    throw new Error(orderRes.message ?? "Failed to create finance order");
  }

  const payRes = await initiatePayment(orderId, opts.paymentMethod ?? "UPI");
  const payment = payRes.data;
  if (!payment?.id) {
    throw new Error(payRes.message ?? "Failed to initiate payment");
  }

  if (payment.status === "CAPTURED") {
    return payment;
  }

  if (!payment.checkoutKey || !payment.providerOrderId || payment.amountMinor == null) {
    throw new Error("Payment provider did not return Checkout parameters");
  }

  try {
    const result = await openNativeCheckout({
      key: payment.checkoutKey,
      amount: payment.amountMinor,
      currency: payment.currency || "INR",
      order_id: payment.providerOrderId,
      description: opts.description,
    });

    const verified = await verifyPayment({
      paymentId: payment.id,
      razorpayOrderId: result.razorpay_order_id,
      razorpayPaymentId: result.razorpay_payment_id,
      razorpaySignature: result.razorpay_signature,
    });
    if (!verified.data) {
      throw new Error(verified.message ?? "Payment verification failed");
    }
    return verified.data;
  } catch (err) {
    try {
      await cancelPayment(payment.id);
    } catch {
      /* ignore */
    }
    if (
      err instanceof Error &&
      (err.message.includes("react-native-razorpay") || err.message.includes("Requiring unknown module"))
    ) {
      throw new Error(
        `Razorpay native module is required on ${Platform.OS}. Use a dev build (expo prebuild), not Expo Go.`
      );
    }
    throw err;
  }
}
