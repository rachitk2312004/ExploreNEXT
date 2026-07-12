import { useCallback, useMemo, useRef, useState } from "react";
import { Alert, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { createBikeBooking, getBikeDetail, quoteBikeFare } from "../../src/lib/api/bikes";
import { settleBookingPayment } from "../../src/lib/booking-checkout-flow";
import { newBookingIdempotencyKey } from "../../src/lib/booking-idempotency";
import { formatInr } from "../../src/lib/trips/format";
import { Button, Screen, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

function defaultRentalWindow() {
  const pickup = new Date();
  pickup.setDate(pickup.getDate() + 1);
  pickup.setHours(10, 0, 0, 0);
  const ret = new Date(pickup);
  ret.setDate(ret.getDate() + 1);
  return { pickupAt: pickup.toISOString(), returnAt: ret.toISOString() };
}

export default function BikeBookScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const bikeId = Array.isArray(id) ? id[0] : id;
  const window = useMemo(() => defaultRentalWindow(), []);
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["bike-book", bikeId],
    queryFn: async () => {
      if (!bikeId) throw new Error("Missing bike id");
      const res = await getBikeDetail(bikeId);
      return res.data;
    },
    enabled: Boolean(bikeId),
  });

  const { data: quote } = useQuery({
    queryKey: ["bike-quote", bikeId, window],
    queryFn: async () => {
      if (!bikeId) throw new Error("Missing bike");
      const res = await quoteBikeFare({
        bikeId,
        rentalType: "FULL_DAY",
        pickupAt: window.pickupAt,
        returnAt: window.returnAt,
      });
      return res.data;
    },
    enabled: Boolean(bikeId),
  });

  const onBook = useCallback(async () => {
    if (!bikeId || booking) return;
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`mobile-bike-${bikeId}`);
      }
      const res = await createBikeBooking({
        bikeId,
        rentalType: "FULL_DAY",
        pickupAt: window.pickupAt,
        returnAt: window.returnAt,
        idempotencyKey: attemptKeyRef.current,
      });
      await settleBookingPayment({ checkout: res.data?.checkout, status: res.data?.status });
      attemptKeyRef.current = null;
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    } finally {
      setBooking(false);
    }
  }, [bikeId, booking, window]);

  return (
    <Screen padded={false} edges={["bottom"]}>
      <ScreenHeader title={data?.name ?? "Book bike"} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={120} />
        </View>
      ) : (
        <>
          <ScrollView contentContainerStyle={styles.scroll}>
            <Text style={styles.label}>Rental</Text>
            <Text style={styles.value}>Full day</Text>
            <Text style={[styles.label, { marginTop: spacing.lg }]}>Pickup</Text>
            <Text style={styles.value}>{new Date(window.pickupAt).toLocaleString()}</Text>
            <Text style={[styles.label, { marginTop: spacing.lg }]}>Return</Text>
            <Text style={styles.value}>{new Date(window.returnAt).toLocaleString()}</Text>
            <View style={styles.quoteBox}>
              <Text style={styles.label}>Quote</Text>
              <Text style={styles.price}>
                {quote?.total != null ? formatInr(quote.total) : "—"}
              </Text>
            </View>
          </ScrollView>
          <View style={styles.footer}>
            <Button
              label={booking ? "Booking…" : "Book & pay"}
              onPress={() => void onBook()}
              disabled={booking || !bikeId}
            />
          </View>
        </>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  pad: { padding: spacing.lg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.xl },
  label: { ...typography.labelM, color: colors.textSecondary },
  value: { ...typography.bodyM, color: colors.textPrimary, marginTop: spacing.xs },
  quoteBox: { marginTop: spacing.xl },
  price: { ...typography.headingM, color: colors.accent, marginTop: spacing.xs },
  footer: {
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
});
