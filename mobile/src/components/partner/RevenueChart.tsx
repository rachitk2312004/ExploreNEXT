import { Pressable, StyleSheet, Text, View } from "react-native";
import Svg, { Defs, LinearGradient, Polygon, Polyline, Stop } from "react-native-svg";
import { formatInr } from "../../lib/trips/format";
import { colors, radii, shadows, spacing, typography } from "../../theme";

const PERIODS = [
  { id: "7_DAYS", label: "7D" },
  { id: "30_DAYS", label: "30D" },
  { id: "6_MONTHS", label: "6M" },
  { id: "1_YEAR", label: "1Y" },
] as const;

type Props = {
  trends: { periodStart: string; revenue: number }[];
  period: string;
  onPeriodChange: (p: string) => void;
};

export function RevenueChart({ trends, period, onPeriodChange }: Props) {
  const max = Math.max(...trends.map((t) => Number(t.revenue)), 1);
  const points = trends.map((t, i) => {
    const x = trends.length > 1 ? (i / (trends.length - 1)) * 100 : 50;
    const y = 100 - (Number(t.revenue) / max) * 85;
    return `${x},${y}`;
  });
  const poly = points.length ? `0,100 ${points.join(" ")} 100,100` : "0,100 100,100";

  return (
    <View style={styles.card}>
      <View style={styles.header}>
        <Text style={typography.headingS}>Revenue</Text>
        <View style={styles.chips}>
          {PERIODS.map((p) => (
            <Pressable
              key={p.id}
              onPress={() => onPeriodChange(p.id)}
              style={[styles.chip, period === p.id && styles.chipOn]}
            >
              <Text style={[typography.labelS, { color: period === p.id ? colors.textInverse : colors.textSecondary }]}>
                {p.label}
              </Text>
            </Pressable>
          ))}
        </View>
      </View>
      <View style={styles.chart}>
        {trends.length > 0 ? (
          <Svg width="100%" height="100%" viewBox="0 0 100 100" preserveAspectRatio="none">
            <Defs>
              <LinearGradient id="revFill" x1="0" y1="0" x2="0" y2="1">
                <Stop offset="0%" stopColor={colors.accent} stopOpacity="0.35" />
                <Stop offset="100%" stopColor={colors.accent} stopOpacity="0" />
              </LinearGradient>
            </Defs>
            <Polygon fill="url(#revFill)" points={poly} />
            <Polyline
              fill="none"
              stroke={colors.accent}
              strokeWidth="2"
              points={points.join(" ")}
            />
          </Svg>
        ) : (
          <Text style={[typography.bodyS, { color: colors.textSecondary }]}>No revenue data</Text>
        )}
      </View>
      {trends[0] ? (
        <Text style={[typography.monoS, { color: colors.textMuted, marginTop: spacing.sm }]}>
          Peak {formatInr(Math.max(...trends.map((t) => t.revenue)))}
        </Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    ...shadows.cardShadow,
  },
  header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: spacing.sm },
  chips: { flexDirection: "row", backgroundColor: colors.bg, borderRadius: radii.pill, padding: 2 },
  chip: { paddingHorizontal: spacing.md, paddingVertical: spacing.xs, borderRadius: radii.pill },
  chipOn: { backgroundColor: colors.primary },
  chart: { height: 140, marginTop: spacing.lg, justifyContent: "center" },
});
