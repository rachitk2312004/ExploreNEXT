import { type ReactNode } from "react";
import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { useTheme } from "../../theme";
import { AnimatedPressable } from "./AnimatedPressable";

type Props = {
  children: ReactNode;
  style?: StyleProp<ViewStyle>;
  onPress?: () => void;
  padded?: boolean;
};

export function Card({ children, style, onPress, padded = true }: Props) {
  const { colors, radii, spacing, shadows } = useTheme();

  const cardStyle = [
    styles.card,
    {
      backgroundColor: colors.surface,
      borderRadius: radii.lg,
      padding: padded ? spacing.lg : 0,
    },
    shadows.cardShadow,
    style,
  ];

  if (onPress) {
    return (
      <AnimatedPressable onPress={onPress} scaleTo={0.98} style={cardStyle}>
        {children}
      </AnimatedPressable>
    );
  }

  return <View style={cardStyle}>{children}</View>;
}

const styles = StyleSheet.create({
  card: { overflow: "hidden" },
});
