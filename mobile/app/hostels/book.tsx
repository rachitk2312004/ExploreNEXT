import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Alert, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import {
  createHostelBooking,
  getHostelDetail,
  quoteHostel,
  type GenderPolicy,
  type HostelBookingType,
} from "../../src/lib/api/hostels";
import { settleBookingPayment } from "../../src/lib/booking-checkout-flow";
import { newBookingIdempotencyKey } from "../../src/lib/booking-idempotency";
import { formatInr } from "../../src/lib/trips/format";
import { Button, Screen, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, radii, spacing, typography } from "../../src/theme";

function defaultStayDates() {
  const checkIn = new Date();
  checkIn.setDate(checkIn.getDate() + 7);
  const checkOut = new Date(checkIn);
  checkOut.setDate(checkOut.getDate() + 2);
  return {
    checkIn: checkIn.toISOString().slice(0, 10),
    checkOut: checkOut.toISOString().slice(0, 10),
  };
}

export default function HostelBookScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const hostelId = Array.isArray(id) ? id[0] : id;
  const dates = useMemo(() => defaultStayDates(), []);
  const [bookingType, setBookingType] = useState<HostelBookingType>("BED");
  const [unitId, setUnitId] = useState<string | undefined>();
  const [guestGender, setGuestGender] = useState<GenderPolicy>("MIXED");
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["hostel-book", hostelId],
    queryFn: async () => {
      if (!hostelId) throw new Error("Missing hostel id");
      const res = await getHostelDetail(hostelId);
      return res.data;
    },
    enabled: Boolean(hostelId),
  });

  const dorms = useMemo(
    () => (data?.dorms ?? []).filter((d) => d.active !== false && d.visible !== false && d.bedCount > 0),
    [data]
  );
  const rooms = useMemo(
    () =>
      (data?.privateRooms ?? []).filter(
        (r) => r.active !== false && r.visible !== false && r.availableQuantity > 0
      ),
    [data]
  );

  useEffect(() => {
    if (!data) return;
    const availableDorms = (data.dorms ?? []).filter(
      (d) => d.active !== false && d.visible !== false && d.bedCount > 0
    );
    const availableRooms = (data.privateRooms ?? []).filter(
      (r) => r.active !== false && r.visible !== false && r.availableQuantity > 0
    );
    if (availableDorms.length > 0) {
      setBookingType("BED");
      setUnitId(availableDorms[0].id);
      setGuestGender(
        availableDorms[0].genderPolicy === "MIXED" ? "MIXED" : availableDorms[0].genderPolicy
      );
    } else if (availableRooms.length > 0) {
      setBookingType("PRIVATE_ROOM");
      setUnitId(availableRooms[0].id);
    } else {
      Alert.alert("Unavailable", "No dorms or private rooms available for booking.");
    }
  }, [data]);

  const quotePayload = useMemo(() => {
    if (!unitId) return null;
    return {
      bookingType,
      dormId: bookingType === "BED" ? unitId : undefined,
      privateRoomId: bookingType === "PRIVATE_ROOM" ? unitId : undefined,
      checkIn: dates.checkIn,
      checkOut: dates.checkOut,
      beds: bookingType === "BED" ? 1 : undefined,
      rooms: bookingType === "PRIVATE_ROOM" ? 1 : undefined,
      guests: 1,
    };
  }, [bookingType, dates, unitId]);

  const { data: quote } = useQuery({
    queryKey: ["hostel-quote", quotePayload],
    queryFn: async () => {
      if (!quotePayload) throw new Error("No quote");
      const res = await quoteHostel(quotePayload);
      return res.data;
    },
    enabled: Boolean(quotePayload),
  });

  const unavailable = dorms.length === 0 && rooms.length === 0;

  const onBook = useCallback(async () => {
    if (!hostelId || !unitId || booking || unavailable) return;
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`mobile-hostel-${unitId}`);
      }
      const res = await createHostelBooking({
        bookingType,
        dormId: bookingType === "BED" ? unitId : undefined,
        privateRoomId: bookingType === "PRIVATE_ROOM" ? unitId : undefined,
        checkIn: dates.checkIn,
        checkOut: dates.checkOut,
        beds: bookingType === "BED" ? 1 : undefined,
        rooms: bookingType === "PRIVATE_ROOM" ? 1 : undefined,
        guests: 1,
        guestGender: bookingType === "BED" ? guestGender : undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      await settleBookingPayment({ checkout: res.data?.checkout, status: res.data?.status });
      attemptKeyRef.current = null;
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    } finally {
      setBooking(false);
    }
  }, [booking, bookingType, dates, guestGender, hostelId, unavailable, unitId]);

  const title = data?.hostel?.name ?? "Book hostel";

  return (
    <Screen padded={false} edges={["bottom"]}>
      <ScreenHeader title={title} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={120} />
          <Skeleton width="100%" height={80} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <>
          <ScrollView contentContainerStyle={styles.scroll}>
            <Text style={styles.label}>Stay dates</Text>
            <Text style={styles.value}>
              {dates.checkIn} → {dates.checkOut}
            </Text>

            {dorms.length > 0 && rooms.length > 0 ? (
              <View style={styles.segmentRow}>
                <Pressable
                  style={[styles.segment, bookingType === "BED" && styles.segmentOn]}
                  onPress={() => {
                    setBookingType("BED");
                    setUnitId(dorms[0]?.id);
                  }}
                >
                  <Text style={styles.segmentText}>Dorm bed</Text>
                </Pressable>
                <Pressable
                  style={[styles.segment, bookingType === "PRIVATE_ROOM" && styles.segmentOn]}
                  onPress={() => {
                    setBookingType("PRIVATE_ROOM");
                    setUnitId(rooms[0]?.id);
                  }}
                >
                  <Text style={styles.segmentText}>Private room</Text>
                </Pressable>
              </View>
            ) : null}

            <Text style={[styles.label, { marginTop: spacing.lg }]}>
              {bookingType === "BED" ? "Dorm" : "Private room"}
            </Text>
            {(bookingType === "BED" ? dorms : rooms).map((unit) => (
              <Pressable
                key={unit.id}
                style={[styles.option, unitId === unit.id && styles.optionOn]}
                onPress={() => setUnitId(unit.id)}
              >
                <Text style={styles.optionTitle}>{unit.name}</Text>
                <Text style={styles.optionMeta}>
                  {bookingType === "BED"
                    ? `${formatInr((unit as (typeof dorms)[0]).pricePerBed)} / bed`
                    : `${formatInr((unit as (typeof rooms)[0]).basePrice)} / night`}
                </Text>
              </Pressable>
            ))}

            {bookingType === "BED" ? (
              <View style={{ marginTop: spacing.lg }}>
                <Text style={styles.label}>Guest gender</Text>
                <View style={styles.segmentRow}>
                  {(["MALE", "FEMALE", "MIXED"] as GenderPolicy[]).map((g) => (
                    <Pressable
                      key={g}
                      style={[styles.segment, guestGender === g && styles.segmentOn]}
                      onPress={() => setGuestGender(g)}
                    >
                      <Text style={styles.segmentText}>{g}</Text>
                    </Pressable>
                  ))}
                </View>
              </View>
            ) : null}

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
              disabled={booking || unavailable || !unitId}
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
  segmentRow: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.sm, flexWrap: "wrap" },
  segment: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  segmentOn: { borderColor: colors.accent, backgroundColor: colors.surface },
  segmentText: { ...typography.bodyS, color: colors.textPrimary, fontWeight: "600" },
  option: {
    marginTop: spacing.sm,
    padding: spacing.md,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  optionOn: { borderColor: colors.accent },
  optionTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  optionMeta: { ...typography.bodyS, color: colors.textSecondary, marginTop: 2 },
  quoteBox: { marginTop: spacing.xl },
  price: { ...typography.headingM, color: colors.accent, marginTop: spacing.xs },
  footer: {
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
});
