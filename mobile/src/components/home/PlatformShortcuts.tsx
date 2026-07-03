import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { colors, radii, spacing, typography } from "../../theme";

const SHORTCUTS = [
  { label: "AI Planner", route: "/planner", icon: "sparkles" as const },
  { label: "Hotels", route: "/hotels", icon: "bed" as const },
  { label: "Hostels", route: "/hostels", icon: "people" as const },
  { label: "Homestays", route: "/houses", icon: "home" as const },
  { label: "Taxis", route: "/taxis", icon: "car" as const },
  { label: "Buses", route: "/buses", icon: "bus" as const },
  { label: "Bikes", route: "/bikes", icon: "bicycle" as const },
  { label: "Cars", route: "/cars", icon: "car-sport" as const },
  { label: "Payments", route: "/profile/finance", icon: "wallet" as const },
] as const;

export function PlatformShortcuts() {
  return (
    <View style={styles.wrap}>
      <Text style={styles.title}>Book & plan</Text>
      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={styles.row}
      >
        {SHORTCUTS.map((item) => (
          <Pressable
            key={item.route}
            style={styles.chip}
            onPress={() => router.push(item.route as never)}
          >
            <View style={styles.iconWrap}>
              <Ionicons name={item.icon} size={20} color={colors.accent} />
            </View>
            <Text style={styles.label} numberOfLines={1}>
              {item.label}
            </Text>
          </Pressable>
        ))}
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { marginTop: spacing.md, marginBottom: spacing.sm },
  title: {
    ...typography.headingS,
    color: colors.textPrimary,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.md,
  },
  row: { paddingHorizontal: spacing.lg, gap: spacing.sm },
  chip: {
    alignItems: "center",
    width: 76,
  },
  iconWrap: {
    width: 52,
    height: 52,
    borderRadius: radii.lg,
    backgroundColor: colors.surface,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    marginBottom: spacing.xs,
  },
  label: {
    ...typography.labelS,
    color: colors.textSecondary,
    textAlign: "center",
  },
});
