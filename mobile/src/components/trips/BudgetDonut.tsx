import { StyleSheet, Text, View } from "react-native";
import Svg, { Circle } from "react-native-svg";
import { formatInr } from "../../lib/trips/format";
import { colors, spacing, typography } from "../../theme";

const SEGMENTS = [
  { key: "transport", label: "Transport", color: "#1A3C5E", pct: 0.28 },
  { key: "stay", label: "Stay", color: "#F4845F", pct: 0.35 },
  { key: "food", label: "Food", color: "#2ECC71", pct: 0.18 },
  { key: "activities", label: "Activities", color: "#F39C12", pct: 0.12 },
  { key: "buffer", label: "Buffer", color: "#9CA3AF", pct: 0.07 },
];

type Props = { total: number };

export function BudgetDonut({ total }: Props) {
  const size = 160;
  const stroke = 18;
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  let offset = 0;

  return (
    <View style={styles.wrap}>
      <View style={{ width: size, height: size }}>
        <Svg width={size} height={size}>
          {SEGMENTS.map((seg) => {
            const dash = seg.pct * c;
            const el = (
              <Circle
                key={seg.key}
                cx={size / 2}
                cy={size / 2}
                r={r}
                stroke={seg.color}
                strokeWidth={stroke}
                fill="none"
                strokeDasharray={`${dash} ${c - dash}`}
                strokeDashoffset={-offset}
                transform={`rotate(-90 ${size / 2} ${size / 2})`}
              />
            );
            offset += dash;
            return el;
          })}
        </Svg>
        <View style={styles.center}>
          <Text style={styles.centerLabel}>{formatInr(total)}</Text>
          <Text style={styles.centerSub}>total</Text>
        </View>
      </View>
      <View style={styles.legend}>
        {SEGMENTS.map((s) => (
          <View key={s.key} style={styles.legendRow}>
            <View style={[styles.dot, { backgroundColor: s.color }]} />
            <Text style={typography.bodyS}>{s.label}</Text>
          </View>
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { alignItems: "center", marginVertical: spacing.lg },
  center: {
    ...StyleSheet.absoluteFillObject,
    alignItems: "center",
    justifyContent: "center",
  },
  centerLabel: { ...typography.monoM, color: colors.primary },
  centerSub: { ...typography.labelS, color: colors.textMuted },
  legend: { flexDirection: "row", flexWrap: "wrap", justifyContent: "center", gap: spacing.md, marginTop: spacing.lg },
  legendRow: { flexDirection: "row", alignItems: "center", gap: spacing.xs },
  dot: { width: 8, height: 8, borderRadius: 4 },
});
