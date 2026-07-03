import { useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useOfflineQuery } from "../../../src/hooks/use-offline-query";
import { listMyBookings } from "../../../src/lib/api/verticals";
import { listMyHotelBookings } from "../../../src/lib/api/hotels";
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

function mapStatus(status: string): BadgeStatus {
  const s = status.toUpperCase();
  if (s.includes("CONFIRM") || s.includes("APPROV")) return "approved";
  if (s.includes("CANCEL") || s.includes("REJECT")) return "rejected";
  return "pending";
}

export default function MyTypedBookingsScreen() {
  const [vertical, setVertical] = useState<VerticalKey>("hotels");

  const { data, isLoading, refetch, isRefetching } = useOfflineQuery({
    queryKey: ["my-bookings", vertical],
    cacheKey: `${CacheKeys.bookings}:${vertical}`,
    queryFn: async () => {
      const res =
        vertical === "hotels"
          ? await listMyHotelBookings()
          : await listMyBookings(vertical);
      return res.data.content ?? [];
    },
  });

  const bookings = data ?? [];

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
          keyExtractor={(b, i) => String((b as Record<string, unknown>).id ?? i)}
          contentContainerStyle={styles.list}
          onRefresh={refetch}
          refreshing={isRefetching}
          ListEmptyComponent={
            <EmptyState title="No bookings" subtitle={`No ${vertical} bookings yet`} icon="calendar-outline" />
          }
          renderItem={({ item }) => {
            const row = item as Record<string, unknown>;
            const status = String(row.status ?? "PENDING");
            const amount = typeof row.totalAmount === "number" ? row.totalAmount : Number(row.amount ?? 0);
            const checkIn = String(row.checkIn ?? row.startDate ?? "");
            const checkOut = String(row.checkOut ?? row.endDate ?? "");
            const name = String(row.listingName ?? row.hotelName ?? row.name ?? "Booking");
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
});
