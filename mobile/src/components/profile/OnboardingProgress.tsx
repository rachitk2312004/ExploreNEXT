import { StyleSheet, Text, View } from "react-native";
import { colors, spacing, typography } from "../../theme";

type Props = { step: number; total?: number };

export function OnboardingProgress({ step, total = 4 }: Props) {
  return (
    <View style={styles.wrap}>
      <View style={styles.bar}>
        {Array.from({ length: total }).map((_, i) => (
          <View
            key={i}
            style={[
              styles.segment,
              { backgroundColor: i <= step ? colors.accent : colors.border },
            ]}
          />
        ))}
      </View>
      <Text style={styles.label}>
        Step {step + 1} of {total}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { marginBottom: spacing.xl },
  bar: { flexDirection: "row", gap: spacing.xs, height: 4 },
  segment: { flex: 1, height: 4, borderRadius: 2 },
  label: {
    ...typography.labelS,
    color: colors.textMuted,
    marginTop: spacing.sm,
    textTransform: "uppercase",
  },
});
