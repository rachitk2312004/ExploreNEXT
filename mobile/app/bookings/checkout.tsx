import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { PaymentCheckout } from "../../src/components/bookings/PaymentCheckout";
import { ScreenHeader } from "../../src/components/ui";
import { confirmBooking, getBooking } from "../../src/lib/api/bookings";
import { formatInr } from "../../src/lib/trips/format";
import { useBookingDraft } from "../../src/store/booking-draft";
import { colors, radii, spacing, typography } from "../../src/theme";

export default function BookingCheckoutScreen() {
  const insets = useSafeAreaInsets();
  const { bookingId, amount, title, tripId } = useLocalSearchParams<{
    bookingId?: string;
    amount?: string;
    title?: string;
    tripId?: string;
  }>();
  const draft = useBookingDraft();
  const [paying, setPaying] = useState(false);
  const [detail, setDetail] = useState<Awaited<ReturnType<typeof getBooking>> | null>(null);

  const total = detail?.totalAmount ?? Number(amount) ?? (draft.unitPrice ?? 0) * draft.nights * 1.12;
  const displayTitle = title ? decodeURIComponent(title) : draft.hotelName ?? "Your booking";

  useEffect(() => {
    if (bookingId) void getBooking(bookingId).then(setDetail).catch(() => undefined);
  }, [bookingId]);

  const breakdown = [
    { label: displayTitle, amount: total * 0.89 },
    { label: "Taxes & fees", amount: total * 0.11 },
  ];

  const onPay = async (method: string) => {
    setPaying(true);
    try {
      if (bookingId) {
        await confirmBooking(bookingId, `RZP-${method}-${Date.now()}`);
      }
      router.replace({
        pathname: "/bookings/success",
        params: {
          bookingId: bookingId ?? "demo",
          amount: String(total),
          title: encodeURIComponent(displayTitle),
          tripId: tripId ?? draft.tripId ?? "",
        },
      } as never);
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
        </View>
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
});
