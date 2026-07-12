import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Alert, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { createBusBooking, getBusTripDetail, quoteBusFare } from "../../src/lib/api/buses";
import { settleBookingPayment } from "../../src/lib/booking-checkout-flow";
import { newBookingIdempotencyKey } from "../../src/lib/booking-idempotency";
import { formatInr } from "../../src/lib/trips/format";
import { Button, Input, Screen, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, radii, spacing, typography } from "../../src/theme";

export default function BusBookScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const tripId = Array.isArray(id) ? id[0] : id;
  const [selected, setSelected] = useState<string[]>([]);
  const [passengerName, setPassengerName] = useState("");
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["bus-book", tripId],
    queryFn: async () => {
      if (!tripId) throw new Error("Missing trip id");
      const res = await getBusTripDetail(tripId);
      return res.data;
    },
    enabled: Boolean(tripId),
  });

  const bookedSet = useMemo(() => new Set(data?.bookedSeatNumbers ?? []), [data]);
  const availableSeats = useMemo(() => {
    const seats = data?.seats ?? [];
    return seats.filter((s) => !s.booked && !s.reserved && !bookedSet.has(s.number));
  }, [bookedSet, data]);

  useEffect(() => {
    if (!isLoading && data && availableSeats.length === 0) {
      Alert.alert("Unavailable", "No seats available on this trip.");
    }
  }, [availableSeats.length, data, isLoading]);

  const toggleSeat = (seatNumber: string) => {
    setSelected((prev) =>
      prev.includes(seatNumber) ? prev.filter((n) => n !== seatNumber) : [...prev, seatNumber]
    );
  };

  const seatPayload = useMemo(() => {
    const name = passengerName.trim() || undefined;
    return selected.map((seatNumber) => {
      const seat = availableSeats.find((s) => s.number === seatNumber);
      return {
        seatNumber,
        seatClass: seat?.seatClass,
        passengerName: name,
      };
    });
  }, [availableSeats, passengerName, selected]);

  const { data: quote } = useQuery({
    queryKey: ["bus-quote", tripId, seatPayload],
    queryFn: async () => {
      if (!tripId || seatPayload.length === 0) throw new Error("No seats");
      const res = await quoteBusFare({ tripId, seats: seatPayload });
      return res.data;
    },
    enabled: Boolean(tripId) && seatPayload.length > 0,
  });

  const unavailable = !isLoading && availableSeats.length === 0;

  const onBook = useCallback(async () => {
    if (!tripId || booking || selected.length === 0) return;
    if (!passengerName.trim()) {
      Alert.alert("Passenger name required", "Enter a passenger name for the selected seats.");
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`mobile-bus-${tripId}`);
      }
      const name = passengerName.trim();
      const res = await createBusBooking({
        tripId,
        seats: selected.map((seatNumber) => {
          const seat = availableSeats.find((s) => s.number === seatNumber);
          return { seatNumber, seatClass: seat?.seatClass, passengerName: name };
        }),
        guestName: name,
        idempotencyKey: attemptKeyRef.current,
      });
      await settleBookingPayment({ checkout: res.data?.checkout, status: res.data?.status });
      attemptKeyRef.current = null;
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    } finally {
      setBooking(false);
    }
  }, [availableSeats, booking, passengerName, selected, tripId]);

  const trip = data?.trip;
  const title = trip ? `${trip.origin} → ${trip.destination}` : "Book bus";

  return (
    <Screen padded={false} edges={["bottom"]}>
      <ScreenHeader title={title} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={120} />
          <Skeleton width="100%" height={160} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <>
          <ScrollView contentContainerStyle={styles.scroll}>
            {trip?.operatorName ? (
              <Text style={styles.meta}>{trip.operatorName}</Text>
            ) : null}
            {trip?.departureAt ? (
              <Text style={styles.meta}>Departs {new Date(trip.departureAt).toLocaleString()}</Text>
            ) : null}

            <Text style={[styles.label, { marginTop: spacing.lg }]}>Select seats</Text>
            {unavailable ? (
              <Text style={styles.warn}>No seats available on this trip.</Text>
            ) : (
              <View style={styles.seatGrid}>
                {availableSeats.map((seat) => {
                  const on = selected.includes(seat.number);
                  return (
                    <Pressable
                      key={seat.number}
                      style={[styles.seat, on && styles.seatOn]}
                      onPress={() => toggleSeat(seat.number)}
                    >
                      <Text style={[styles.seatText, on && styles.seatTextOn]}>{seat.number}</Text>
                    </Pressable>
                  );
                })}
              </View>
            )}

            <View style={{ marginTop: spacing.lg }}>
              <Input
                label="Passenger name"
                value={passengerName}
                onChangeText={setPassengerName}
                placeholder="Name for selected seats"
              />
            </View>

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
              disabled={booking || unavailable || selected.length === 0}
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
  meta: { ...typography.bodyS, color: colors.textSecondary },
  label: { ...typography.labelM, color: colors.textSecondary },
  warn: { ...typography.bodyM, color: colors.danger, marginTop: spacing.sm },
  seatGrid: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: spacing.sm,
    marginTop: spacing.sm,
  },
  seat: {
    width: 48,
    height: 48,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
  },
  seatOn: { borderColor: colors.accent, backgroundColor: colors.accent },
  seatText: { ...typography.bodyS, fontWeight: "700", color: colors.textPrimary },
  seatTextOn: { color: colors.textInverse },
  quoteBox: { marginTop: spacing.xl },
  price: { ...typography.headingM, color: colors.accent, marginTop: spacing.xs },
  footer: {
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
});
