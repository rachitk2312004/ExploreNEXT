import { Image } from "expo-image";
import { StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import type { TripSummary } from "../../lib/api/trips";
import { formatInr, tripStatusLabel, daysRemaining } from "../../lib/trips/format";
import { Card } from "../ui/Card";
import { colors, radii, spacing, typography } from "../../theme";

const HERO =
  "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=800&q=80";

type Props = {
  trip: TripSummary;
  onPress: () => void;
};

export function TripCard({ trip, onPress }: Props) {
  const status = tripStatusLabel(trip.status);
  const { remaining, total } = daysRemaining(trip.startDate, trip.endDate);
  const progress = total > 0 ? remaining / total : 0;
  const spent = Number(trip.totalEstimatedCost ?? 0);
  const planned = Number(trip.budgetAmount ?? 0);
  const over = spent > planned && planned > 0;

  const badgeStyle =
    status === "Draft"
      ? { bg: colors.surfaceAlt, text: colors.textSecondary }
      : status === "Completed"
        ? { bg: "#D1FAE5", text: "#065F46" }
        : { bg: colors.accentLight, text: colors.accent };

  return (
    <Card onPress={onPress} padded={false} style={styles.card}>
      <View>
        <Image source={{ uri: HERO }} style={styles.hero} contentFit="cover" />
        <View style={[styles.badge, { backgroundColor: badgeStyle.bg }]}>
          <Text style={[typography.labelS, { color: badgeStyle.text }]}>{status}</Text>
        </View>
      </View>
      <View style={styles.body}>
        <Text style={styles.destination}>{trip.destinationCity}</Text>
        <Text style={styles.dates}>
          {trip.startDate} → {trip.endDate}
        </Text>
        <View style={styles.avatars}>
          {Array.from({ length: Math.min(trip.memberCount ?? 1, 4) }).map((_, i) => (
            <View key={i} style={[styles.avatar, { marginLeft: i > 0 ? -10 : 0 }]}>
              <Ionicons name="person" size={14} color={colors.textMuted} />
            </View>
          ))}
          {(trip.memberCount ?? 0) > 4 ? (
            <Text style={styles.moreMembers}>+{(trip.memberCount ?? 0) - 4}</Text>
          ) : null}
        </View>
        <Text style={styles.budget}>
          {formatInr(planned)} planned /{" "}
          <Text style={{ color: over ? colors.danger : colors.accent }}>{formatInr(spent)} spent</Text>
        </Text>
        <View style={styles.progressTrack}>
          <View style={[styles.progressFill, { width: `${Math.min(1, progress) * 100}%` }]} />
        </View>
      </View>
      <View style={styles.footer}>
        <Text style={styles.footerMeta}>
          {trip.totalDistanceKm ? `${Math.round(trip.totalDistanceKm)} km` : "—"} · {total} days
        </Text>
        <Text style={styles.viewLink}>View Trip →</Text>
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  card: { marginBottom: spacing.lg },
  hero: { width: "100%", height: 180, borderTopLeftRadius: radii.lg, borderTopRightRadius: radii.lg },
  badge: {
    position: "absolute",
    top: spacing.md,
    left: spacing.md,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
  },
  body: { padding: spacing.lg },
  destination: { ...typography.headingL, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  dates: { ...typography.labelM, color: colors.textSecondary, marginTop: spacing.xs, fontFamily: "JetBrainsMono_400Regular" },
  avatars: { flexDirection: "row", alignItems: "center", marginTop: spacing.md },
  avatar: {
    width: 28,
    height: 28,
    borderRadius: 14,
    backgroundColor: colors.surfaceAlt,
    borderWidth: 2,
    borderColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
  },
  moreMembers: { ...typography.labelS, color: colors.textMuted, marginLeft: spacing.sm },
  budget: { ...typography.labelM, color: colors.textSecondary, marginTop: spacing.sm },
  progressTrack: {
    height: 4,
    backgroundColor: colors.border,
    borderRadius: 2,
    marginTop: spacing.sm,
    overflow: "hidden",
  },
  progressFill: { height: 4, backgroundColor: colors.accent },
  footer: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    padding: spacing.md,
  },
  footerMeta: { ...typography.labelS, color: colors.textMuted },
  viewLink: { ...typography.labelM, color: colors.accent },
});
