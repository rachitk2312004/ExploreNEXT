import { ScrollView, StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import type { PartnerType } from "../../lib/api/bookings";
import { PARTNER_TYPE_OPTIONS } from "../../constants/partner";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, radii, spacing, typography } from "../../theme";

type Props = {
  value: PartnerType;
  onChange: (v: PartnerType) => void;
};

export function BusinessTypeGrid({ value, onChange }: Props) {
  return (
    <ScrollView contentContainerStyle={styles.grid} showsVerticalScrollIndicator={false}>
      {PARTNER_TYPE_OPTIONS.map((opt) => {
        const selected = value === opt.value;
        return (
          <AnimatedPressable
            key={opt.value}
            onPress={() => onChange(opt.value)}
            style={[styles.card, selected && styles.cardOn]}
          >
            {selected ? (
              <Ionicons name="checkmark-circle" size={18} color={colors.accent} style={styles.check} />
            ) : null}
            <Text style={styles.emoji}>{opt.emoji}</Text>
            <Text style={[typography.labelM, { color: selected ? colors.accent : colors.textPrimary }]}>
              {opt.label}
            </Text>
          </AnimatedPressable>
        );
      })}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  grid: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: spacing.md,
    paddingVertical: spacing.lg,
  },
  card: {
    width: "22%",
    minWidth: 76,
    aspectRatio: 1,
    maxHeight: 100,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    padding: spacing.xs,
  },
  cardOn: { borderColor: colors.accent, backgroundColor: colors.accentLight },
  check: { position: "absolute", top: 4, right: 4 },
  emoji: { fontSize: 28 },
});
