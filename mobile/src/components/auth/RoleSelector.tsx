import { StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import * as Haptics from "expo-haptics";
import type { RegistrationRole } from "../../lib/api/auth";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, spacing, typography } from "../../theme";

type Props = {
  value: RegistrationRole;
  onChange: (role: RegistrationRole) => void;
};

const OPTIONS: {
  role: RegistrationRole;
  emoji: string;
  title: string;
  desc: string;
}[] = [
  { role: "USER", emoji: "🧳", title: "Traveler", desc: "Explore, plan, book" },
  { role: "PARTNER", emoji: "🏨", title: "Partner", desc: "List your business" },
];

export function RoleSelector({ value, onChange }: Props) {
  return (
    <View style={styles.row}>
      {OPTIONS.map((opt) => {
        const selected = value === opt.role;
        return (
          <AnimatedPressable
            key={opt.role}
            onPress={() => {
              void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
              onChange(opt.role);
            }}
            scaleTo={0.98}
            style={[
              styles.card,
              {
                backgroundColor: selected ? colors.accentLight : colors.surface,
                borderColor: selected ? colors.accent : colors.border,
                borderWidth: selected ? 2 : 1.5,
              },
            ]}
          >
            {selected ? (
              <View style={styles.check}>
                <Ionicons name="checkmark-circle" size={22} color={colors.accent} />
              </View>
            ) : null}
            <Text style={styles.emoji}>{opt.emoji}</Text>
            <Text style={[typography.headingS, { color: colors.textPrimary }]}>{opt.title}</Text>
            <Text style={[typography.bodyS, { color: colors.textSecondary, marginTop: spacing.xs, textAlign: "center" }]}>
              {opt.desc}
            </Text>
          </AnimatedPressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", gap: spacing.md },
  card: {
    flex: 1,
    borderRadius: 16,
    padding: spacing.lg,
    alignItems: "center",
    minHeight: 130,
    justifyContent: "center",
  },
  check: { position: "absolute", top: spacing.sm, right: spacing.sm },
  emoji: { fontSize: 32, marginBottom: spacing.sm },
});
