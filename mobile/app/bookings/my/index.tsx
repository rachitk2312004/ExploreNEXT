import { useState } from "react";
import { Alert, Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useOfflineQuery } from "../../../src/hooks/use-offline-query";
import {
  cancelVerticalBooking,
  listMyBookings,
  type VerticalPath,
} from "../../../src/lib/api/verticals";
import { cancelMyHotelBooking, listMyHotelBookings } from "../../../src/lib/api/hotels";
import { getRefundQuote, type PlatformEntityType } from "../../../src/lib/api/finance";
import { cancelToastMessage, formatRefundStatus, isConfirmedRefund } from "../../../src/lib/refund-status";
import { CacheKeys } from "../../../src/lib/mmkv";
import { formatInr } from "../../../src/lib/trips/format";
import { Card, EmptyState, ScreenHeader, Skeleton, StatusBadge, type BadgeStatus } from "../../../src/components/ui";
import { colors, radii, spacing, typography } from "../../../src/theme";

const VERTICALS = [
  { key: "hotels", label: "Hotels" },
  { key: "hostels", label: "Hostels" },
  { key: "houses", label: "Houses" },
  { key: "taxis", label: "Taxis" },
  { key: "buses", label: "Buses" },
  { key: "bikes", label: "Bikes" },
  { key: "cars", label: "Cars" },
] as const;

type VerticalKey = (typeof VERTICALS)[number]["key"];

const ENTITY_TYPE: Record<VerticalKey, PlatformEntityType> = {
  hotels: "HOTEL",
  hostels: "HOSTEL",
  houses: "HOUSE",
  taxis: "TAXI",
  buses: "BUS",
  bikes: "BIKE",
  cars: "CAR",
};

function mapStatus(status: string): BadgeStatus {
  const s = status.toUpperCase();
  if (s.includes("CONFIRM") || s.includes("APPROV")) return "approved";
  if (s.includes("CANCEL") || s.includes("REJECT") || s.includes("EXPIR")) return "rejected";
  return "pending";
}

function canCancel(status: string, vertical: VerticalKey): boolean {
  const s = status.toUpperCase();
  if (vertical === "taxis") {
    return (
      s === "PENDING" ||
      s === "CONFIRMED" ||
      s === "REQUESTED" ||
      s === "ACCEPTED" ||
      s === "DRIVER_ASSIGNED" ||
      s === "DRIVER_ARRIVING"
    );
  }
  return s === "PENDING" || s === "CONFIRMED" || s === "REQUESTED" || s === "ACCEPTED";
}

export default function MyTypedBookingsScreen() {
  const [vertical, setVertical] = useState<VerticalKey>("hotels");
  const [cancellingIds, setCancellingIds] = useState<Set<string>>(new Set());

  const { data, isLoading, refetch, isRefetching } = useOfflineQuery({
    queryKey: ["my-bookings", vertical],
    cacheKey: `${CacheKeys.bookings}:${vertical}`,
    queryFn: async () => {
      const res =
        vertical === "hotels"
          ? await listMyHotelBookings()
          : await listMyBookings(vertical as VerticalPath);
      return res.data.content ?? [];
    },
  });

  const bookings = data ?? [];

  const performCancel = async (bookingId: string) => {
    if (cancellingIds.has(bookingId)) return;
    setCancellingIds((prev) => new Set(prev).add(bookingId));
    try {
      const res =
        vertical === "hotels"
          ? await cancelMyHotelBooking(bookingId, "Cancelled by guest")
          : await cancelVerticalBooking(vertical as VerticalPath, bookingId, "Cancelled by guest");
      Alert.alert("Cancelled", cancelToastMessage(res.data ?? {}));
      await refetch();
    } catch {
      Alert.alert("Cancel failed", "Could not cancel this booking.");
    } finally {
      setCancellingIds((prev) => {
        const next = new Set(prev);
        next.delete(bookingId);
        return next;
      });
    }
  };

  const onCancel = (bookingId: string) => {
    if (cancellingIds.has(bookingId)) return;
    void (async () => {
      let confirmMsg = "Cancel this booking?";
      try {
        const quote = await getRefundQuote(ENTITY_TYPE[vertical], bookingId);
        const q = quote.data;
        if (q) {
          const refundable = Number(q.refundableAmount ?? 0);
          confirmMsg =
            refundable <= 0
              ? `Cancel this booking?\n\nEstimated refund: none.\n${q.policyNote ?? ""}`
              : `Cancel this booking?\n\nEstimated refund: ${q.currency} ${q.refundableAmount}\n${q.policyNote ?? ""}`;
        }
      } catch {
        confirmMsg =
          "Cancel this booking? Refund follows the booking policy and is confirmed by the payment provider.";
      }
      Alert.alert("Cancel booking", confirmMsg.trim(), [
        { text: "Keep", style: "cancel" },
        {
          text: "Cancel booking",
          style: "destructive",
          onPress: () => {
            void performCancel(bookingId);
          },
        },
      ]);
    })();
  };

  return (
    <View style={styles.root}>
      <ScreenHeader title="Booking history" onBack={() => router.back()} />
      <View style={styles.segments}>
        {VERTICALS.map((v) => (
          <Pressable
            key={v.key}
            onPress={() => setVertical(v.key)}
            style={[styles.segment, vertical === v.key && styles.segmentActive]}
          >
            <Text style={[styles.segmentLabel, vertical === v.key && styles.segmentLabelActive]}>
              {v.label}
            </Text>
          </Pressable>
        ))}
      </View>
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={88} />
        </View>
      ) : (
        <FlashList
          data={bookings}
          keyExtractor={(b, i) => String((b as { id?: string }).id ?? i)}
          contentContainerStyle={styles.list}
          onRefresh={refetch}
          refreshing={isRefetching}
          ListEmptyComponent={
            <EmptyState title="No bookings" subtitle={`No ${vertical} bookings yet`} icon="calendar-outline" />
          }
          renderItem={({ item }) => {
            const row = item as unknown as Record<string, unknown>;
            const id = String(row.id ?? "");
            const status = String(row.status ?? "PENDING");
            const amount =
              typeof row.totalAmount === "number" ? row.totalAmount : Number(row.amount ?? 0);
            const checkIn = String(row.checkIn ?? row.startDate ?? row.pickupAt ?? "");
            const checkOut = String(row.checkOut ?? row.endDate ?? row.returnAt ?? "");
            const name = String(
              row.listingName ?? row.hotelName ?? row.houseName ?? row.name ?? "Booking"
            );
            const refundStatus =
              typeof row.refundStatus === "string" ? row.refundStatus : undefined;
            const refundAmount = row.refundAmount as number | string | undefined;
            const currency = typeof row.currency === "string" ? row.currency : "INR";
            const busy = cancellingIds.has(id);
            return (
              <Card style={styles.card}>
                <StatusBadge status={mapStatus(status)} label={status} />
                <Text style={styles.name}>{name}</Text>
                {amount > 0 ? <Text style={styles.amount}>{formatInr(amount)}</Text> : null}
                {checkIn ? (
                  <Text style={styles.dates}>
                    {checkIn.slice(0, 10)}
                    {checkOut ? ` → ${checkOut.slice(0, 10)}` : ""}
                  </Text>
                ) : null}
                {refundStatus ? (
                  <Text style={styles.refund}>
                    Refund: {formatRefundStatus(refundStatus)}
                    {refundAmount != null && Number(refundAmount) > 0
                      ? ` · ${currency} ${refundAmount}`
                      : ""}
                    {isConfirmedRefund(refundStatus) ? " (confirmed)" : ""}
                  </Text>
                ) : null}
                {id && canCancel(status, vertical) ? (
                  <Pressable
                    onPress={() => onCancel(id)}
                    style={[styles.cancelBtn, busy && styles.cancelBtnDisabled]}
                    disabled={busy}
                  >
                    <Text style={styles.cancelLabel}>{busy ? "Cancelling…" : "Cancel"}</Text>
                  </Pressable>
                ) : null}
              </Card>
            );
          }}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  segments: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: spacing.xs,
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.md,
  },
  segment: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
    backgroundColor: colors.surfaceAlt,
  },
  segmentActive: { backgroundColor: colors.accentLight },
  segmentLabel: { ...typography.labelS, color: colors.textMuted },
  segmentLabelActive: { color: colors.accent, fontWeight: "600" },
  pad: { padding: spacing.lg },
  list: { padding: spacing.lg, paddingBottom: spacing.giant },
  card: { marginBottom: spacing.md },
  name: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary, marginTop: spacing.sm },
  amount: { ...typography.monoM, color: colors.textPrimary, marginTop: spacing.xs },
  dates: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  refund: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  cancelBtn: { marginTop: spacing.md, alignSelf: "flex-start" },
  cancelBtnDisabled: { opacity: 0.5 },
  cancelLabel: { ...typography.labelS, color: colors.danger },
});
