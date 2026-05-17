import { ScrollView, StyleSheet, Text, View } from "react-native";
import type { WeatherDay } from "../../lib/api/trips";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, radii, spacing, typography } from "../../theme";

function weatherEmoji(desc?: string): string {
  const d = (desc ?? "").toLowerCase();
  if (d.includes("rain")) return "🌧️";
  if (d.includes("snow")) return "❄️";
  if (d.includes("cloud")) return "☁️";
  return "☀️";
}

type Props = {
  days: WeatherDay[];
  activeIndex?: number;
  onSelectDay?: (index: number) => void;
};

export function WeatherStrip({ days, activeIndex = 0, onSelectDay }: Props) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.scroll}>
      {days.map((d, i) => {
        const active = i === activeIndex;
        const label = new Date(d.forecastDate).toLocaleDateString("en-IN", { weekday: "short" });
        const temp = d.tempMax != null ? `${Math.round(d.tempMax)}°C` : "—";
        return (
          <AnimatedPressable
            key={d.forecastDate}
            onPress={() => onSelectDay?.(i)}
            style={[styles.card, active && styles.cardActive]}
          >
            <Text style={styles.day}>{label}</Text>
            <Text style={styles.icon}>{weatherEmoji(d.description)}</Text>
            <Text style={styles.temp}>{temp}</Text>
          </AnimatedPressable>
        );
      })}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  scroll: { paddingHorizontal: spacing.lg, gap: spacing.sm, paddingVertical: spacing.md },
  card: {
    width: 70,
    paddingVertical: spacing.sm,
    alignItems: "center",
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    marginRight: spacing.sm,
  },
  cardActive: { borderColor: colors.accent },
  day: { ...typography.labelS, color: colors.textMuted },
  icon: { fontSize: 22, marginVertical: spacing.xs },
  temp: { ...typography.monoS, color: colors.textPrimary },
});
