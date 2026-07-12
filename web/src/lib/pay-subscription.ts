import { createSubscriptionCheckout, verifySubscriptionPayment } from "@/lib/api/users";
import { openRazorpayCheckout } from "@/lib/razorpay";
import { refreshAuthSession } from "@/lib/api/session";
import { getApiErrorMessage } from "@/lib/api/errors";
import type { User } from "@/lib/types";

export type SubscriptionCheckoutState =
  | "idle"
  | "creating"
  | "checkout"
  | "verifying"
  | "success"
  | "failed";

function mapCheckoutError(error: unknown): string {
  if (error instanceof Error) {
    if (error.message === "Payment cancelled") {
      return "Payment cancelled";
    }
    if (error.message.includes("Failed to load Razorpay")) {
      return "Could not load payment checkout. Check your connection and try again.";
    }
    if (error.message.includes("Razorpay SDK not available")) {
      return "Payment checkout is unavailable. Please refresh and try again.";
    }
    return error.message;
  }
  return getApiErrorMessage(error, "Payment failed. Please try again.");
}

/** Start Razorpay subscription checkout, verify on server, refresh JWT. */
export async function payForPremiumSubscription(): Promise<User> {
  let checkoutRes;
  try {
    checkoutRes = await createSubscriptionCheckout();
  } catch (error) {
    throw new Error(getApiErrorMessage(error, "Could not start checkout. Please try again."));
  }

  const session = checkoutRes.data;
  if (!session?.checkoutKey || !session.subscriptionId) {
    throw new Error("Could not start checkout");
  }

  let result;
  try {
    result = await openRazorpayCheckout({
      key: session.checkoutKey,
      subscription_id: session.subscriptionId,
      amount: session.amountPaise,
      currency: session.currency,
      name: "ExploreNEXT",
      description: session.planName,
      prefill: {
        name: session.userName,
        email: session.userEmail,
      },
      theme: { color: "#D4A853" },
    });
  } catch (error) {
    throw new Error(mapCheckoutError(error));
  }

  const subscriptionId = result.razorpay_subscription_id ?? session.subscriptionId;
  if (!result.razorpay_payment_id || !subscriptionId || !result.razorpay_signature) {
    throw new Error("Incomplete payment response from Razorpay");
  }

  try {
    await verifySubscriptionPayment({
      razorpayPaymentId: result.razorpay_payment_id,
      razorpaySubscriptionId: subscriptionId,
      razorpaySignature: result.razorpay_signature,
    });
  } catch (error) {
    throw new Error(getApiErrorMessage(error, "Payment verification failed. Contact support if you were charged."));
  }

  const refreshed = await refreshAuthSession();
  if (!refreshed) {
    throw new Error(
      "Payment verified but session refresh failed. Please sign out and sign in again to unlock Premium."
    );
  }
  return refreshed;
}
