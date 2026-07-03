import { Pressable, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { useAuth } from "../../store/auth";
import { useAppMode, type AppMode } from "../../store/app-mode";
import { isAdminRole, isPartnerRole } from "../../constants/partner";
import { colors, radii, spacing, typography } from "../../theme";

const MODES: { id: AppMode; label: string; route: string }[] = [
  { id: "traveler", label: "Traveler", route: "/(app)/explore" },
  { id: "partner", label: "Partner", route: "/partner" },
  { id: "admin", label: "Admin", route: "/admin" },
];

export function RoleModeSwitcher() {
  const user = useAuth((s) => s.user);
  const mode = useAppMode((s) => s.mode);
  const setMode = useAppMode((s) => s.setMode);

  const available = MODES.filter((m) => {
    if (m.id === "partner") return isPartnerRole(user?.roles);
    if (m.id === "admin") return isAdminRole(user?.roles);
    return true;
  });

  if (available.length <= 1) return null;

  return (
    <View style={styles.wrap} accessibilityRole="radiogroup" accessibilityLabel="Switch app mode">
      <Text style={styles.title}>Switch mode</Text>
      <View style={styles.row}>
        {available.map((m) => {
          const active = mode === m.id;
          return (
            <Pressable
              key={m.id}
              accessibilityRole="radio"
              accessibilityState={{ selected: active }}
              accessibilityLabel={`${m.label} mode`}
              onPress={() => {
                setMode(m.id);
                router.replace(m.route as never);
              }}
              style={[styles.chip, active && styles.chipActive]}
            >
              <Text style={[styles.chipLabel, active && styles.chipLabelActive]}>{m.label}</Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { marginBottom: spacing.md },
  title: {
    ...typography.labelS,
    color: colors.textMuted,
    textTransform: "uppercase",
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
    marginBottom: spacing.sm,
  },
  row: { flexDirection: "row", gap: spacing.sm, paddingHorizontal: spacing.lg, paddingBottom: spacing.md },
  chip: {
    flex: 1,
    paddingVertical: spacing.sm,
    borderRadius: radii.md,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
    alignItems: "center",
  },
  chipActive: { backgroundColor: colors.accentLight, borderColor: colors.accent },
  chipLabel: { ...typography.labelM, color: colors.textSecondary },
  chipLabelActive: { color: colors.accent },
});
