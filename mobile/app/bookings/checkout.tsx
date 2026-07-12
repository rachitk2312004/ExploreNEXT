import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { PaymentCheckout } from "../../src/components/bookings/PaymentCheckout";
import { ScreenHeader } from "../../src/components/ui";
import { confirmBooking, getBooking } from "../../src/lib/api/bookings";
import { payBookingWithRazorpay } from "../../src/lib/pay-with-razorpay";
import { formatInr } from "../../src/lib/trips/format";
import { useBookingDraft } from "../../src/store/booking-draft";
import { colors, radii, spacing, typography } from "../../src/theme";

const ENTITY_TYPES = ["HOTEL", "HOSTEL", "HOUSE", "TAXI", "BUS", "BIKE", "CAR"] as const;

export default function BookingCheckoutScreen() {
  const insets = useSafeAreaInsets();
  const { bookingId, amount, title, tripId, entityType: entityTypeParam } = useLocalSearchParams<{
    bookingId?: string;
    amount?: string;
    title?: string;
    tripId?: string;
    entityType?: string;
  }>();
  const draft = useBookingDraft();
  const [paying, setPaying] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [detail, setDetail] = useState<Awaited<ReturnType<typeof getBooking>> | null>(null);

  const total = detail?.totalAmount ?? Number(amount) ?? (draft.unitPrice ?? 0) * draft.nights * 1.12;
  const displayTitle = title ? decodeURIComponent(title) : draft.hotelName ?? "Your booking";
  const entityTypeRaw = (entityTypeParam ?? "HOTEL").toUpperCase();
  const entityType = ENTITY_TYPES.includes(entityTypeRaw as (typeof ENTITY_TYPES)[number])
    ? entityTypeRaw
    : "HOTEL";

  useEffect(() => {
    if (bookingId) void getBooking(bookingId).then(setDetail).catch(() => undefined);
  }, [bookingId]);

  const breakdown = [
    { label: displayTitle, amount: total * 0.89 },
    { label: "Taxes & fees", amount: total * 0.11 },
  ];

  const onPay = async (method: string) => {
    if (!bookingId) {
      setError("Missing booking id. Start again from search and create a booking first.");
      return;
    }
    setPaying(true);
    setError(null);
    try {
      const payment = await payBookingWithRazorpay({
        entityType,
        bookingId,
        paymentMethod: method.toUpperCase(),
        description: displayTitle,
      });
      if (payment.status !== "CAPTURED") {
        throw new Error("Payment was not captured");
      }
      try {
        await confirmBooking(bookingId, payment.providerPaymentId ?? payment.id);
      } catch {
        /* vertical bookings may not use confirmBooking */
      }
      router.replace({
        pathname: "/bookings/success",
        params: {
          bookingId,
          amount: String(total),
          title: encodeURIComponent(displayTitle),
          tripId: tripId ?? draft.tripId ?? "",
          paymentId: payment.id,
        },
      } as never);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Payment failed");
    } finally {
      setPaying(false);
    }
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <ScreenHeader title="Confirm Booking" />
      <ScrollView contentContainerStyle={{ padding: spacing.lg, paddingBottom: insets.bottom + spacing.xxl }}>
        <View style={styles.summary}>
          <Text style={typography.headingS}>{displayTitle}</Text>
          {draft.checkIn ? (
            <Text style={[typography.monoS, { color: colors.textSecondary, marginTop: spacing.sm }]}>
              {draft.checkIn} → {draft.checkOut} · {draft.guests} guests
            </Text>
          ) : null}
          {draft.roomName ? (
            <Text style={[typography.bodyM, { marginTop: spacing.xs }]}>Room: {draft.roomName}</Text>
          ) : null}
          <Text style={[typography.headingS, { marginTop: spacing.md }]}>{formatInr(total)}</Text>
        </View>
        {error ? <Text style={styles.error}>{error}</Text> : null}
        <PaymentCheckout amount={total} breakdown={breakdown} onPay={onPay} loading={paying} />
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  summary: {
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    borderWidth: 1,
    borderColor: colors.border,
  },
  error: {
    marginTop: spacing.md,
    color: "#b91c1c",
    backgroundColor: "#fef2f2",
    padding: spacing.md,
    borderRadius: radii.md,
  },
});
