import { useCallback, useRef, useState } from "react";
import { Alert, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { createTaxiBooking, estimateFare, getTaxiDetail } from "../../src/lib/api/taxis";
import { settleBookingPayment } from "../../src/lib/booking-checkout-flow";
import { newBookingIdempotencyKey } from "../../src/lib/booking-idempotency";
import { formatInr } from "../../src/lib/trips/format";
import { Button, Input, Screen, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

export default function TaxiBookScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const operatorId = Array.isArray(id) ? id[0] : id;
  const [pickupAddress, setPickupAddress] = useState("");
  const [destinationAddress, setDestinationAddress] = useState("");
  const [passengers, setPassengers] = useState("1");
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["taxi-book", operatorId],
    queryFn: async () => {
      if (!operatorId) throw new Error("Missing operator id");
      const res = await getTaxiDetail(operatorId);
      return res.data;
    },
    enabled: Boolean(operatorId),
  });

  const passengerCount = Math.max(1, Number(passengers) || 1);
  const canEstimate = Boolean(operatorId && pickupAddress.trim() && destinationAddress.trim());

  const { data: estimate, refetch: refetchEstimate, isFetching: estimating } = useQuery({
    queryKey: ["taxi-estimate", operatorId, pickupAddress, destinationAddress],
    queryFn: async () => {
      if (!operatorId) throw new Error("Missing operator");
      const res = await estimateFare({
        operatorId,
        serviceType: "CITY_RIDE",
      });
      return res.data;
    },
    enabled: false,
  });

  const onBook = useCallback(async () => {
    if (!operatorId || booking) return;
    if (!pickupAddress.trim() || !destinationAddress.trim()) {
      Alert.alert("Missing details", "Enter pickup and destination addresses.");
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`mobile-taxi-${operatorId}`);
      }
      const res = await createTaxiBooking({
        operatorId,
        serviceType: "CITY_RIDE",
        pickupAddress: pickupAddress.trim(),
        destinationAddress: destinationAddress.trim(),
        scheduleNow: true,
        passengers: passengerCount,
        idempotencyKey: attemptKeyRef.current,
      });
      await settleBookingPayment({ checkout: res.data?.checkout, status: res.data?.status });
      attemptKeyRef.current = null;
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    } finally {
      setBooking(false);
    }
  }, [booking, destinationAddress, operatorId, passengerCount, pickupAddress]);

  const title = data?.operator?.name ?? "Book taxi";

  return (
    <Screen padded={false} edges={["bottom"]}>
      <ScreenHeader title={title} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={100} />
          <Skeleton width="100%" height={100} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <>
          <ScrollView contentContainerStyle={styles.scroll}>
            <Input
              label="Pickup address"
              value={pickupAddress}
              onChangeText={setPickupAddress}
              placeholder="Pickup location"
            />
            <View style={{ height: spacing.md }} />
            <Input
              label="Destination"
              value={destinationAddress}
              onChangeText={setDestinationAddress}
              placeholder="Where to?"
            />
            <View style={{ height: spacing.md }} />
            <Input
              label="Passengers"
              value={passengers}
              onChangeText={setPassengers}
              keyboardType="number-pad"
              placeholder="1"
            />
            <Text style={styles.hint}>Service: City ride · scheduled now</Text>

            <View style={styles.quoteBox}>
              <Text style={styles.label}>Fare estimate</Text>
              <Text style={styles.price}>
                {estimate?.fare?.total != null ? formatInr(estimate.fare.total) : "—"}
              </Text>
              <Button
                label={estimating ? "Estimating…" : "Estimate fare"}
                variant="secondary"
                onPress={() => {
                  if (!canEstimate) {
                    Alert.alert("Missing details", "Enter pickup and destination first.");
                    return;
                  }
                  void refetchEstimate();
                }}
                disabled={estimating}
                style={{ marginTop: spacing.md }}
              />
            </View>
          </ScrollView>
          <View style={styles.footer}>
            <Button
              label={booking ? "Booking…" : "Book & pay"}
              onPress={() => void onBook()}
              disabled={booking || !pickupAddress.trim() || !destinationAddress.trim()}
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
  hint: { ...typography.bodyS, color: colors.textMuted, marginTop: spacing.md },
  quoteBox: { marginTop: spacing.xl },
  label: { ...typography.labelM, color: colors.textSecondary },
  price: { ...typography.headingM, color: colors.accent, marginTop: spacing.xs },
  footer: {
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
});
