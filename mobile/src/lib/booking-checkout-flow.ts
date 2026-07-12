import { Alert } from "react-native";
import { router } from "expo-router";
import { completeProviderCheckout, type PaymentCheckoutDetails } from "./checkout";

/** After create: pay via checkout only — never invent success. */
export async function settleBookingPayment(opts: {
  checkout?: PaymentCheckoutDetails | null;
  status?: string | null;
}): Promise<void> {
  const { checkout, status } = opts;
  if (checkout) {
    try {
      await completeProviderCheckout(checkout, { description: "Booking payment" });
      Alert.alert("Payment successful", "Your booking is confirmed.", [
        { text: "OK", onPress: () => router.push("/bookings/my" as never) },
      ]);
    } catch {
      Alert.alert(
        "Payment incomplete",
        "Your booking is held pending payment. Complete payment from Booking history or try again.",
        [{ text: "OK", onPress: () => router.push("/bookings/my" as never) }]
      );
    }
    return;
  }
  if (status === "CONFIRMED") {
    Alert.alert("Booking confirmed", "Your booking is confirmed.", [
      { text: "OK", onPress: () => router.push("/bookings/my" as never) },
    ]);
    return;
  }
  Alert.alert(
    "Booking created",
    "Payment is required to confirm. Open Booking history to continue.",
    [{ text: "OK", onPress: () => router.push("/bookings/my" as never) }]
  );
}
