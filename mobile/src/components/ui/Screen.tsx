import { type ReactNode } from "react";
import { ScrollView, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import Animated from "react-native-reanimated";
import { screenEnter } from "../../theme/animations";
import { useTheme } from "../../theme";

type Props = {
  children: ReactNode;
  scroll?: boolean;
  padded?: boolean;
  style?: StyleProp<ViewStyle>;
  edges?: ("top" | "bottom")[];
  animate?: boolean;
};

export function Screen({
  children,
  scroll = false,
  padded = true,
  style,
  edges = ["top", "bottom"],
  animate = true,
}: Props) {
  const { colors, spacing } = useTheme();
  const insets = useSafeAreaInsets();

  const paddingStyle = {
    paddingTop: edges.includes("top") ? insets.top + spacing.lg : 0,
    paddingBottom: edges.includes("bottom") ? insets.bottom + spacing.lg : 0,
    paddingHorizontal: padded ? spacing.lg : 0,
  };

  const content = scroll ? (
    <ScrollView
      contentContainerStyle={[styles.scrollContent, paddingStyle, style]}
      keyboardShouldPersistTaps="handled"
      showsVerticalScrollIndicator={false}
    >
      {children}
    </ScrollView>
  ) : (
    <View style={[styles.flex, paddingStyle, style]}>{children}</View>
  );

  if (animate) {
    return (
      <Animated.View
        entering={screenEnter}
        style={[styles.flex, { backgroundColor: colors.bg }]}
      >
        {content}
      </Animated.View>
    );
  }

  return <View style={[styles.flex, { backgroundColor: colors.bg }]}>{content}</View>;
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  scrollContent: { flexGrow: 1 },
});
