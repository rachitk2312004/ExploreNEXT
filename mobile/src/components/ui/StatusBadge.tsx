import { StyleSheet, Text, View } from "react-native";
import { useTheme } from "../../theme";

export type BadgeStatus = "pending" | "approved" | "rejected" | "premium";

const BADGE_STYLES: Record<BadgeStatus, { bg: string; text: string; label: string }> = {
  pending: { bg: "#FEF3C7", text: "#92400E", label: "Pending" },
  approved: { bg: "#D1FAE5", text: "#065F46", label: "Approved" },
  rejected: { bg: "#FEE2E2", text: "#991B1B", label: "Rejected" },
  premium: { bg: "", text: "", label: "Premium" },
};

type Props = {
  status: BadgeStatus;
  label?: string;
};

export function StatusBadge({ status, label }: Props) {
  const { colors, typography, radii, spacing } = useTheme();
  const preset = BADGE_STYLES[status];
  const isPremium = status === "premium";

  return (
    <View
      style={[
        styles.badge,
        {
          borderRadius: radii.pill,
          paddingHorizontal: 10,
          paddingVertical: spacing.xs,
          backgroundColor: isPremium ? colors.primary : preset.bg,
        },
      ]}
    >
      <Text
        style={[
          typography.labelS,
          {
            color: isPremium ? colors.textInverse : preset.text,
            textTransform: "uppercase",
          },
        ]}
      >
        {isPremium ? `✦ ${label ?? preset.label}` : (label ?? preset.label)}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  badge: { alignSelf: "flex-start" },
});
