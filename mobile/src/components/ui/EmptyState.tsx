import { StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import { useTheme } from "../../theme";
import { Button } from "./Button";

type Props = {
  title: string;
  subtitle: string;
  icon?: keyof typeof Ionicons.glyphMap;
  actionLabel?: string;
  onAction?: () => void;
};

export function EmptyState({
  title,
  subtitle,
  icon = "compass-outline",
  actionLabel,
  onAction,
}: Props) {
  const { colors, typography, spacing } = useTheme();

  return (
    <View style={styles.wrap}>
      <View style={[styles.iconRing, { backgroundColor: colors.accentLight }]}>
        <Ionicons name={icon} size={48} color={colors.accent} />
      </View>
      <Text style={[typography.displayM, { color: colors.textPrimary, textAlign: "center", marginTop: spacing.xxl }]}>
        {title}
      </Text>
      <Text
        style={[
          typography.bodyM,
          { color: colors.textSecondary, textAlign: "center", marginTop: spacing.sm, maxWidth: 280 },
        ]}
      >
        {subtitle}
      </Text>
      {actionLabel && onAction ? (
        <View style={{ marginTop: spacing.xxl, width: "100%", maxWidth: 280 }}>
          <Button label={actionLabel} onPress={onAction} />
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 24,
  },
  iconRing: {
    width: 96,
    height: 96,
    borderRadius: 48,
    alignItems: "center",
    justifyContent: "center",
  },
});
