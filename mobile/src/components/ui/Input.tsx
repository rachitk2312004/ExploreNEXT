import { useState, type ReactNode } from "react";
import {
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
  type TextInputProps,
} from "react-native";
import { Ionicons } from "@expo/vector-icons";
import Animated, { FadeIn } from "react-native-reanimated";
import { useTheme } from "../../theme";

type Props = TextInputProps & {
  label?: string;
  error?: string;
  leftIcon?: keyof typeof Ionicons.glyphMap;
  rightSlot?: ReactNode;
  onClear?: () => void;
};

export function Input({
  label,
  error,
  leftIcon,
  rightSlot,
  onClear,
  style,
  value,
  onFocus,
  onBlur,
  ...rest
}: Props) {
  const { colors, typography, spacing, radii, layout } = useTheme();
  const [focused, setFocused] = useState(false);
  const hasError = Boolean(error);

  return (
    <View style={styles.wrap}>
      {label ? (
        <Text style={[typography.labelM, { color: colors.textSecondary, marginBottom: 6 }]}>
          {label}
        </Text>
      ) : null}
      <View
        style={[
          styles.field,
          {
            height: layout.inputHeight,
            backgroundColor: colors.surface,
            borderColor: hasError ? colors.danger : focused ? colors.accent : colors.border,
            borderRadius: 14,
            paddingHorizontal: spacing.lg,
          },
          focused && !hasError ? styles.focusGlow : null,
        ]}
      >
        {leftIcon ? (
          <Ionicons
            name={leftIcon}
            size={20}
            color={colors.textMuted}
            style={{ marginRight: spacing.sm }}
          />
        ) : null}
        <TextInput
          {...rest}
          value={value}
          placeholderTextColor={colors.textMuted}
          onFocus={(e) => {
            setFocused(true);
            onFocus?.(e);
          }}
          onBlur={(e) => {
            setFocused(false);
            onBlur?.(e);
          }}
          style={[
            styles.input,
            typography.bodyM,
            { fontSize: 15, color: colors.textPrimary, flex: 1 },
            style,
          ]}
        />
        {rightSlot}
        {onClear && value ? (
          <Pressable onPress={onClear} hitSlop={8}>
            <Ionicons name="close-circle" size={20} color={colors.textMuted} />
          </Pressable>
        ) : null}
      </View>
      {error ? (
        <Animated.Text
          entering={FadeIn.duration(200)}
          style={[typography.bodyS, { color: colors.danger, marginTop: spacing.xs }]}
        >
          {error}
        </Animated.Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { width: "100%" },
  field: {
    flexDirection: "row",
    alignItems: "center",
    borderWidth: 1.5,
  },
  focusGlow: {
    shadowColor: "#F4845F",
    shadowOffset: { width: 0, height: 0 },
    shadowOpacity: 0.25,
    shadowRadius: 6,
    elevation: 2,
  },
  input: { paddingVertical: 0 },
});
