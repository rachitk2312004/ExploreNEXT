import { Platform } from "react-native";
import {
  createSubscriptionCheckout,
  verifySubscriptionPayment,
} from "./api/users";
import { refreshAuthSession } from "./api/refresh";
import type { User } from "../store/auth";

/**
 * Native Razorpay subscription checkout → server verify → JWT refresh.
 * Never trusts client payment status alone.
 */
export async function payForPremiumSubscription(): Promise<User> {
  const checkoutRes = await createSubscriptionCheckout();
  const session = checkoutRes.data;
  if (!session?.checkoutKey || !session.subscriptionId) {
    throw new Error("Could not start checkout");
  }

  let result: {
    razorpay_payment_id: string;
    razorpay_subscription_id?: string;
    razorpay_signature: string;
  };
  try {
    const RazorpayCheckout = (await import("react-native-razorpay")).default;
    result = await RazorpayCheckout.open({
      key: session.checkoutKey,
      amount: String(session.amountPaise),
      currency: session.currency || "INR",
      subscription_id: session.subscriptionId,
      name: "ExploreNEXT",
      description: session.planName || "ExploreNEXT Premium",
      prefill: {
        email: session.userEmail,
        name: session.userName,
      },
      theme: { color: "#D4A853" },
    });
  } catch (err) {
    const e = err as { description?: string; code?: number | string; message?: string };
    if (
      typeof e?.message === "string" &&
      (e.message.includes("react-native-razorpay") || e.message.includes("Requiring unknown module"))
    ) {
      throw new Error(
        `Razorpay native module is required on ${Platform.OS}. Use a dev build (expo prebuild), not Expo Go.`
      );
    }
    const message =
      e?.description ||
      (e?.code === 0 || e?.code === "0" ? "Payment cancelled" : e?.message || "Payment failed");
    throw new Error(message);
  }

  const subscriptionId = result.razorpay_subscription_id ?? session.subscriptionId;
  if (!result.razorpay_payment_id || !subscriptionId || !result.razorpay_signature) {
    throw new Error("Incomplete payment response from Razorpay");
  }

  await verifySubscriptionPayment({
    razorpayPaymentId: result.razorpay_payment_id,
    razorpaySubscriptionId: subscriptionId,
    razorpaySignature: result.razorpay_signature,
  });

  const refreshed = await refreshAuthSession();
  if (!refreshed) {
    throw new Error(
      "Payment verified but session refresh failed. Sign out and sign in again to unlock Premium."
    );
  }
  return refreshed;
}
