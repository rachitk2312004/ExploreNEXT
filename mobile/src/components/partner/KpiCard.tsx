import { StyleSheet, Text, View } from "react-native";
import { formatInr } from "../../lib/trips/format";
import { colors, radii, shadows, spacing, typography } from "../../theme";

type Props = {
  label: string;
  value: string;
  trend?: string;
  trendPositive?: boolean;
  accentValue?: boolean;
};

export function KpiCard({ label, value, trend, trendPositive, accentValue }: Props) {
  return (
    <View style={styles.card}>
      <Text style={styles.label}>{label}</Text>
      <Text style={[styles.value, accentValue && { color: colors.accent }]}>{value}</Text>
      {trend ? (
        <Text style={[styles.trend, { color: trendPositive ? colors.success : colors.textMuted }]}>{trend}</Text>
      ) : null}
    </View>
  );
}

export function KpiRevenueCard({ amount, trend }: { amount: number; trend?: string }) {
  return (
    <KpiCard
      label="Total Revenue"
      value={formatInr(amount)}
      trend={trend ?? "↑ 12% vs last month"}
      trendPositive
      accentValue
    />
  );
}

const styles = StyleSheet.create({
  card: {
    width: 160,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginRight: spacing.md,
    ...shadows.cardShadow,
  },
  label: { ...typography.labelS, color: colors.textSecondary },
  value: { ...typography.displayM, color: colors.textPrimary, marginTop: spacing.sm },
  trend: { ...typography.labelS, marginTop: spacing.xs },
});
