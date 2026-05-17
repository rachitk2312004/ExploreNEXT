import { StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import type { InventoryCard } from "../../lib/api/bookings";
import { formatInr } from "../../lib/trips/format";
import { Button } from "../ui/Button";
import { colors, radii, shadows, spacing, typography } from "../../theme";

const PLACEHOLDER = "https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=800&q=80";

function unitsLeft(id: string): number {
  const n = id.charCodeAt(0) % 5;
  return n === 0 ? 0 : n;
}

type Props = {
  item: InventoryCard;
  nights?: number;
  onSelect: () => void;
};

export function StayCard({ item, nights = 1, onSelect }: Props) {
  const left = unitsLeft(item.id);
  const total = item.basePrice * nights;

  return (
    <View style={styles.card}>
      <Image source={{ uri: item.thumbnailUrl ?? PLACEHOLDER }} style={styles.hero} contentFit="cover" />
      {left > 0 && left <= 3 ? (
        <View style={styles.warnBadge}>
          <Text style={styles.warnText}>Only {left} rooms left!</Text>
        </View>
      ) : null}
      <View style={styles.body}>
        <View style={styles.row1}>
          <Text style={styles.name}>{item.name}</Text>
          <View style={styles.rating}>
            <Text style={typography.labelS}>⭐ 4.5</Text>
          </View>
        </View>
        <Text style={[typography.labelS, { color: colors.textMuted }]}>2.1 km from city center</Text>
        <Text style={styles.amenities}>📶 ❄️ 🅿️</Text>
        <View style={styles.priceRow}>
          <View>
            <Text style={styles.priceNight}>
              {formatInr(item.basePrice)} <Text style={styles.perNight}>/ night</Text>
            </Text>
            {nights > 1 ? (
              <Text style={[typography.labelS, { color: colors.textSecondary }]}>
                {formatInr(total)} for {nights} nights
              </Text>
            ) : null}
          </View>
          <Button label="Select" onPress={onSelect} fullWidth={false} style={{ minWidth: 100 }} />
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    overflow: "hidden",
    marginBottom: spacing.lg,
    ...shadows.cardShadow,
  },
  hero: { height: 200, width: "100%" },
  warnBadge: {
    position: "absolute",
    top: spacing.md,
    left: spacing.md,
    backgroundColor: colors.warning,
    paddingHorizontal: spacing.sm,
    paddingVertical: 4,
    borderRadius: radii.pill,
  },
  warnText: { ...typography.labelS, color: colors.textInverse },
  body: { padding: spacing.lg },
  row1: { flexDirection: "row", justifyContent: "space-between", alignItems: "flex-start" },
  name: { ...typography.headingS, fontFamily: "CormorantGaramond_600SemiBold", flex: 1, color: colors.textPrimary },
  rating: { backgroundColor: colors.surfaceAlt, paddingHorizontal: spacing.sm, paddingVertical: 2, borderRadius: radii.pill },
  amenities: { marginTop: spacing.sm, fontSize: 14 },
  priceRow: { flexDirection: "row", justifyContent: "space-between", alignItems: "flex-end", marginTop: spacing.md },
  priceNight: { ...typography.monoM, color: colors.accent },
  perNight: { ...typography.bodyS, color: colors.textSecondary },
});
