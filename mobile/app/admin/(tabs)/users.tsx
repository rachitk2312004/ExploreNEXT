import { StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { colors, spacing, typography } from "../../../src/theme";

export default function UserManagementScreen() {
  const insets = useSafeAreaInsets();

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Users</Text>
      <View style={styles.card}>
        <Text style={typography.headingS}>User directory unavailable</Text>
        <Text style={[typography.bodyS, { color: colors.textSecondary, marginTop: spacing.sm }]}>
          Listing, suspending, and deleting users from this screen is not available yet. Contact
          platform operations for account actions.
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: {
    ...typography.headingL,
    paddingHorizontal: spacing.lg,
    fontFamily: "CormorantGaramond_600SemiBold",
  },
  card: {
    margin: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: 14,
  },
});
