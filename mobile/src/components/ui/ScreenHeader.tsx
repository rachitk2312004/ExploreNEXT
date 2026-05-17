import type { ReactNode } from "react";
import { StyleSheet, Text, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import * as Haptics from "expo-haptics";
import { useTheme } from "../../theme";
import { AnimatedPressable } from "./AnimatedPressable";

type Props = {
  title: string;
  showBack?: boolean;
  onBack?: () => void;
  right?: ReactNode;
};

export function ScreenHeader({ title, showBack = true, onBack, right }: Props) {
  const { colors, typography, spacing } = useTheme();
  const insets = useSafeAreaInsets();

  const goBack = () => {
    void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
    if (onBack) onBack();
    else if (router.canGoBack()) router.back();
  };

  return (
    <View
      style={[
        styles.header,
        {
          paddingTop: insets.top + spacing.sm,
          paddingBottom: spacing.md,
          paddingHorizontal: spacing.lg,
          backgroundColor: colors.bg,
        },
      ]}
    >
      <View style={styles.side}>
        {showBack ? (
          <AnimatedPressable onPress={goBack} scaleTo={0.92} style={styles.backBtn}>
            <Ionicons name="chevron-back" size={28} color={colors.primary} />
          </AnimatedPressable>
        ) : (
          <View style={styles.backPlaceholder} />
        )}
      </View>
      <Text
        style={[typography.headingM, { color: colors.textPrimary, flex: 1, textAlign: "center" }]}
        numberOfLines={1}
      >
        {title}
      </Text>
      <View style={[styles.side, styles.right]}>{right ?? <View style={styles.backPlaceholder} />}</View>
    </View>
  );
}

const styles = StyleSheet.create({
  header: { flexDirection: "row", alignItems: "center" },
  side: { width: 44 },
  right: { alignItems: "flex-end" },
  backBtn: { width: 44, height: 44, justifyContent: "center" },
  backPlaceholder: { width: 44, height: 44 },
});
