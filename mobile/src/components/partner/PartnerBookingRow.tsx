import { StyleSheet, Text, View } from "react-native";
import type { PartnerBookingRow as Row } from "../../lib/api/bookings";
import { formatInr } from "../../lib/trips/format";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, radii, spacing, typography } from "../../theme";

function statusColor(status: string) {
  if (status === "CONFIRMED" || status === "COMPLETED") return colors.success;
  if (status === "PENDING") return colors.warning;
  if (status === "CANCELLED") return colors.danger;
  return colors.textMuted;
}

type Props = {
  booking: Row;
  onPress?: () => void;
  compact?: boolean;
};

export function PartnerBookingRowCard({ booking, onPress, compact }: Props) {
  return (
    <AnimatedPressable onPress={onPress} style={styles.row}>
      <View style={styles.avatar}>
        <Text style={styles.initial}>{booking.guestInitials}</Text>
      </View>
      <View style={{ flex: 1 }}>
        <Text style={typography.bodyM}>{booking.guestName}</Text>
        <Text style={[typography.labelS, { color: colors.textSecondary }]}>{booking.inventoryName}</Text>
        {!compact ? (
          <Text style={[typography.monoS, { color: colors.textMuted, marginTop: 2 }]}>
            {booking.checkIn} → {booking.checkOut}
          </Text>
        ) : null}
      </View>
      <View style={{ alignItems: "flex-end" }}>
        <Text style={[typography.monoM, { color: colors.accent }]}>{formatInr(booking.totalAmount)}</Text>
        <View style={[styles.badge, { backgroundColor: statusColor(booking.status) + "22" }]}>
          <Text style={[typography.labelS, { color: statusColor(booking.status) }]}>{booking.status}</Text>
        </View>
      </View>
    </AnimatedPressable>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    alignItems: "center",
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    gap: spacing.md,
  },
  avatar: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: colors.primary,
    alignItems: "center",
    justifyContent: "center",
  },
  initial: { ...typography.labelM, color: colors.textInverse, fontWeight: "700" },
  badge: { marginTop: spacing.xs, paddingHorizontal: spacing.sm, paddingVertical: 2, borderRadius: radii.pill },
});
