import { useEffect, useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { bookingHistory } from "../../src/lib/api/bookings";
import { formatInr } from "../../src/lib/trips/format";
import { Card, EmptyState, ScreenHeader, Skeleton, StatusBadge, type BadgeStatus } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

type Booking = {
  id: string;
  status: string;
  totalAmount: number;
  checkIn: string;
  checkOut: string;
};

function mapStatus(status: string): BadgeStatus {
  const s = status.toUpperCase();
  if (s.includes("APPROV") || s === "CONFIRMED") return "approved";
  if (s.includes("REJECT") || s === "CANCELLED") return "rejected";
  return "pending";
}

export default function BookingHistoryScreen() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    (async () => {
      try {
        setBookings(await bookingHistory());
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  return (
    <View style={styles.root}>
      <ScreenHeader title="My bookings" />
      {loading ? (
        <View style={{ padding: spacing.lg }}>
          <Skeleton width="100%" height={100} borderRadius={16} />
        </View>
      ) : (
        <FlashList
          data={bookings}
          contentContainerStyle={{ padding: spacing.lg }}
          keyExtractor={(b) => b.id}
          ListEmptyComponent={
            <EmptyState title="No bookings" subtitle="Book stays and rentals from your trip planner" icon="bed-outline" />
          }
          renderItem={({ item }) => (
            <Card style={{ marginBottom: spacing.md }}>
              <StatusBadge status={mapStatus(item.status)} label={item.status} />
              <Text style={styles.amount}>{formatInr(item.totalAmount)}</Text>
              <Text style={styles.dates}>
                {new Date(item.checkIn).toLocaleDateString()} → {new Date(item.checkOut).toLocaleDateString()}
              </Text>
            </Card>
          )}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  amount: { ...typography.monoM, color: colors.textPrimary, marginTop: spacing.md },
  dates: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
});
