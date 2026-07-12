import { Pressable, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { CompassLogo } from "../icons/CompassLogo";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, spacing, typography } from "../../theme";

type Props = { unread?: number };

export function FeedHeader({ unread = 0 }: Props) {
  return (
    <View style={styles.row}>
      <View style={styles.logoRow}>
        <CompassLogo size={28} />
        <Text style={styles.brand}>Explore Next</Text>
      </View>
      <View style={styles.actions}>
        <AnimatedPressable onPress={() => router.push("/(app)/search" as never)} scaleTo={0.92}>
          <Ionicons name="search-outline" size={24} color={colors.primary} />
        </AnimatedPressable>
        <AnimatedPressable onPress={() => router.push("/(app)/notifications" as never)} scaleTo={0.92} style={{ marginLeft: spacing.md }}>
          <Ionicons name="notifications-outline" size={24} color={colors.primary} />
          {unread > 0 ? <View style={styles.dot} /> : null}
        </AnimatedPressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    backgroundColor: colors.surface,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  logoRow: { flexDirection: "row", alignItems: "center", gap: spacing.sm },
  brand: { ...typography.headingM, color: colors.primary },
  actions: { flexDirection: "row", alignItems: "center" },
  dot: {
    position: "absolute",
    top: 0,
    right: 0,
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: colors.danger,
  },
});
