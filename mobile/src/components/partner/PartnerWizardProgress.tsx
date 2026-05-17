import { StyleSheet, Text, View } from "react-native";
import Animated, { useAnimatedStyle, withSpring } from "react-native-reanimated";
import { ONBOARD_STEP_LABELS } from "../../constants/partner";
import { colors, spacing, typography } from "../../theme";

type Props = { step: number };

export function PartnerWizardProgress({ step }: Props) {
  return (
    <View style={styles.wrap}>
      <View style={styles.dots}>
        {ONBOARD_STEP_LABELS.map((_, i) => (
          <Dot key={i} active={i === step} filled={i < step} />
        ))}
      </View>
      <Text style={styles.label}>
        Step {step + 1} of 4 — {ONBOARD_STEP_LABELS[step]}
      </Text>
    </View>
  );
}

function Dot({ active, filled }: { active: boolean; filled: boolean }) {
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
  label: { ...typography.labelS, color: colors.textSecondary, marginTop: spacing.sm },
});
