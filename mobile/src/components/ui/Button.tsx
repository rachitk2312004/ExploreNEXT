import { ActivityIndicator, StyleSheet, Text, type ViewStyle } from "react-native";
import * as Haptics from "expo-haptics";
import { useTheme } from "../../theme";
import { AnimatedPressable } from "./AnimatedPressable";

export type ButtonVariant = "primary" | "secondary" | "ghost";

type Props = {
  label: string;
  onPress: () => void;
  variant?: ButtonVariant;
  loading?: boolean;
  disabled?: boolean;
  style?: ViewStyle;
  fullWidth?: boolean;
};

export function Button({
  label,
  onPress,
  variant = "primary",
  loading = false,
  disabled = false,
  style,
  fullWidth = true,
}: Props) {
  const { colors, typography, radii, layout } = useTheme();
  const isDisabled = disabled || loading;

  const variantStyles = {
    primary: {
      container: { backgroundColor: colors.accent, borderWidth: 0 },
      text: { color: colors.textInverse },
      spinner: colors.textInverse,
    },
    secondary: {
      container: {
        backgroundColor: "transparent",
        borderWidth: 2,
        borderColor: colors.primary,
      },
      text: { color: colors.primary },
      spinner: colors.primary,
    },
    ghost: {
      container: { backgroundColor: colors.accentLight, borderWidth: 0 },
      text: { color: colors.accent },
      spinner: colors.accent,
    },
  }[variant];

  const handlePress = () => {
    if (isDisabled) return;
    if (variant === "primary") {
      void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Medium);
    }
    onPress();
  };

  return (
    <AnimatedPressable
      onPress={handlePress}
      disabled={isDisabled}
      scaleTo={0.97}
      style={[
        styles.base,
        {
          height: layout.buttonHeight,
          borderRadius: layout.buttonHeight / 2,
          opacity: isDisabled ? 0.45 : 1,
          width: fullWidth ? "100%" : undefined,
        },
        variantStyles.container,
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={variantStyles.spinner} />
      ) : (
        <Text style={[typography.headingS, { fontSize: 16 }, variantStyles.text]}>{label}</Text>
      )}
    </AnimatedPressable>
  );
}

const styles = StyleSheet.create({
  base: {
    alignItems: "center",
    justifyContent: "center",
    paddingHorizontal: 24,
  },
});
