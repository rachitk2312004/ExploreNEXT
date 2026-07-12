import { Pressable, StyleSheet, Text, View } from "react-native";
import Svg, { Circle, Defs, LinearGradient, Polyline, Polygon, Stop } from "react-native-svg";
import { colors, radii, shadows, spacing, typography } from "../../theme";

export function AdminKpiCard({
  emoji,
  label,
  value,
  trend,
  trendUp,
}: {
  emoji: string;
  label: string;
  value: string;
  trend?: string;
  trendUp?: boolean;
}) {
  return (
    <View style={styles.kpi}>
      <View style={styles.iconCircle}>
        <Text style={{ fontSize: 22 }}>{emoji}</Text>
      </View>
      <Text style={[typography.displayM, { color: colors.accent, marginTop: spacing.sm }]}>{value}</Text>
      <Text style={[typography.labelS, { color: colors.textSecondary }]}>{label}</Text>
      {trend ? (
        <Text style={[typography.labelS, { color: trendUp ? colors.success : colors.danger, marginTop: 4 }]}>
          {trend}
        </Text>
      ) : null}
    </View>
  );
}

export function DualLineChart({
  labels,
  revenue,
  users,
}: {
  labels: string[];
  revenue: number[];
  users: number[];
}) {
  if (!revenue.length || !users.length) {
    return (
      <View style={styles.chartCard}>
        <Text style={typography.headingS}>Revenue & users</Text>
        <Text style={[typography.bodyS, { color: colors.textMuted, marginTop: spacing.md }]}>
          Chart data unavailable.
        </Text>
      </View>
    );
  }
  const max = Math.max(...revenue, ...users, 1);
  const revPts = revenue.map((v, i) => {
    const x = labels.length > 1 ? (i / (labels.length - 1)) * 100 : 50;
    const y = 100 - (v / max) * 85;
    return `${x},${y}`;
  });
  const userPts = users.map((v, i) => {
    const x = labels.length > 1 ? (i / (labels.length - 1)) * 100 : 50;
    const y = 100 - (v / max) * 85;
    return `${x},${y}`;
  });

  return (
    <View style={styles.chartCard}>
      <Text style={typography.headingS}>Revenue & users</Text>
      <View style={{ height: 140, marginTop: spacing.md }}>
        <Svg width="100%" height="100%" viewBox="0 0 100 100" preserveAspectRatio="none">
          <Defs>
            <LinearGradient id="revFill" x1="0" y1="0" x2="0" y2="1">
              <Stop offset="0%" stopColor={colors.accent} stopOpacity="0.3" />
              <Stop offset="100%" stopColor={colors.accent} stopOpacity="0" />
            </LinearGradient>
          </Defs>
          <Polygon fill="url(#revFill)" points={`0,100 ${revPts.join(" ")} 100,100`} />
          <Polyline fill="none" stroke={colors.accent} strokeWidth="2" points={revPts.join(" ")} />
          <Polyline fill="none" stroke={colors.primary} strokeWidth="2" points={userPts.join(" ")} />
        </Svg>
      </View>
      <View style={{ flexDirection: "row", justifyContent: "space-between", marginTop: spacing.sm }}>
        {labels.map((l) => (
          <Text key={l} style={[typography.monoS, { color: colors.textMuted }]}>
            {l}
          </Text>
        ))}
      </View>
    </View>
  );
}

export function BookingDonut({ segments }: { segments: { label: string; value: number; color: string }[] }) {
  if (!segments.length) {
    return (
      <View style={styles.chartCard}>
        <Text style={typography.headingS}>Booking distribution</Text>
        <Text style={[typography.bodyS, { color: colors.textMuted, marginTop: spacing.md }]}>
          Distribution data unavailable.
        </Text>
      </View>
    );
  }
  const total = segments.reduce((s, x) => s + x.value, 0) || 1;
  let offset = 0;
  const r = 40;
  const cx = 50;
  const cy = 50;

  return (
    <View style={styles.chartCard}>
      <Text style={typography.headingS}>Booking distribution</Text>
      <View style={{ alignItems: "center", marginTop: spacing.md }}>
        <Svg width={120} height={120} viewBox="0 0 100 100">
          {segments.map((seg) => {
            const pct = seg.value / total;
            const stroke = pct * 2 * Math.PI * r;
            const el = (
              <Circle
                key={seg.label}
                cx={cx}
                cy={cy}
                r={r}
                stroke={seg.color}
                strokeWidth={12}
                fill="none"
                strokeDasharray={`${stroke} ${2 * Math.PI * r}`}
                strokeDashoffset={-offset}
                rotation={-90}
                origin={`${cx}, ${cy}`}
              />
            );
            offset += stroke;
            return el;
          })}
        </Svg>
        <Text style={[typography.headingM, { position: "absolute", marginTop: 44 }]}>{total}</Text>
      </View>
      {segments.map((s) => (
        <View key={s.label} style={styles.legendRow}>
          <View style={[styles.dot, { backgroundColor: s.color }]} />
          <Text style={typography.bodyS}>{s.label}</Text>
          <Text style={[typography.monoS, { marginLeft: "auto" }]}>{s.value}</Text>
        </View>
      ))}
    </View>
  );
}

export function PeriodChips({ period, onChange }: { period: string; onChange: (p: string) => void }) {
  const PERIODS = [
    { value: "DAYS_7", label: "7D" },
    { value: "DAYS_30", label: "1M" },
    { value: "MONTHS_6", label: "6M" },
    { value: "YEAR_1", label: "1Y" },
    { value: "ALL", label: "All" },
  ];
  return (
    <View style={styles.chips}>
      {PERIODS.map((p) => (
        <Pressable
          key={p.value}
          onPress={() => onChange(p.value)}
          style={[styles.chip, period === p.value && styles.chipOn]}
        >
          <Text style={[typography.labelS, { color: period === p.value ? colors.textInverse : colors.textSecondary }]}>
            {p.label}
          </Text>
        </Pressable>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  kpi: {
    width: "48%",
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    ...shadows.cardShadow,
  },
  iconCircle: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: colors.accentLight,
    alignItems: "center",
    justifyContent: "center",
  },
  chartCard: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    ...shadows.cardShadow,
  },
  legendRow: { flexDirection: "row", alignItems: "center", marginTop: spacing.sm, gap: spacing.sm },
  dot: { width: 8, height: 8, borderRadius: 4 },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.md },
  chip: { paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: radii.pill, backgroundColor: colors.surfaceAlt },
  chipOn: { backgroundColor: colors.primary },
});
