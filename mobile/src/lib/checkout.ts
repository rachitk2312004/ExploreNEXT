import { Platform } from "react-native";
import { cancelPayment, verifyPayment, type Payment } from "./api/finance";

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
};

/**
 * Unified checkout for all verticals. Uses react-native-razorpay on device builds.
 */
export async function completeProviderCheckout(
  checkout: PaymentCheckoutDetails,
  opts?: { description?: string }
): Promise<Payment> {
  if (checkout.paymentStatus === "CAPTURED") {
    return {
      id: checkout.paymentId,
      orderId: checkout.financeOrderId,
      amount: checkout.amount,
      currency: checkout.currency,
      status: "CAPTURED",
      provider: checkout.provider,
      providerOrderId: checkout.providerOrderId,
      createdAt: new Date().toISOString(),
    };
  }

  if (!checkout.checkoutKey || !checkout.providerOrderId || checkout.amountMinor == null) {
    throw new Error("Checkout details incomplete");
  }

  try {
    const RazorpayCheckout = (await import("react-native-razorpay")).default;
    const result = await RazorpayCheckout.open({
      key: checkout.checkoutKey,
      amount: String(checkout.amountMinor),
      currency: checkout.currency || "INR",
      order_id: checkout.providerOrderId,
      name: "ExploreNEXT",
      description: opts?.description ?? checkout.orderNumber ?? "Booking payment",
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
    if (err instanceof Error && err.message.includes("Requiring unknown module")) {
      throw new Error(
        `Razorpay native module required on ${Platform.OS}. Use a dev build, not Expo Go.`
      );
    }
    throw err;
  }
}
