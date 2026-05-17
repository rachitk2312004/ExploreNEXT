import { StyleSheet, Text, View } from "react-native";
import Animated, { useAnimatedStyle, withSpring } from "react-native-reanimated";
import { colors, spacing, typography } from "../../theme";

const LABELS = [
  "Destination",
  "Travel Group",
  "Budget",
  "Transport",
  "Review",
];

type Props = { step: number; total?: number };

export function WizardProgress({ step, total = 5 }: Props) {
  return (
    <View style={styles.wrap}>
      <View style={styles.dots}>
        {Array.from({ length: total }).map((_, i) => (
          <Dot key={i} index={i} active={i === step} filled={i < step} />
        ))}
      </View>
      <Text style={styles.label}>
        Step {step + 1} of {total} — {LABELS[step]}
      </Text>
    </View>
  );
}

function Dot({ index, active, filled }: { index: number; active: boolean; filled: boolean }) {
  const style = useAnimatedStyle(() => ({
    transform: [{ scale: withSpring(active ? 1.25 : 1, { damping: 15 }) }],
    backgroundColor: filled || active ? colors.accent : colors.border,
  }));
  return <Animated.View style={[styles.dot, style]} />;
}

const styles = StyleSheet.create({
  wrap: { alignItems: "center", paddingVertical: spacing.md },
  dots: { flexDirection: "row", gap: spacing.sm },
  dot: { width: 10, height: 10, borderRadius: 5 },
  label: { ...typography.labelS, color: colors.textSecondary, marginTop: spacing.sm, textTransform: "uppercase" },
});
