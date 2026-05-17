import { useState } from "react";
import { StyleSheet, Text, TextInput, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import Animated, { FadeIn } from "react-native-reanimated";
import { colors, spacing, typography } from "../../theme";

type Props = {
  label?: string;
  value: string;
  onChangeText: (v: string) => void;
  error?: string;
};

export function PhoneInput({ label = "Phone", value, onChangeText, error }: Props) {
  const [focused, setFocused] = useState(false);

  return (
    <View>
      {label ? (
        <Text style={[typography.labelM, { color: colors.textSecondary, marginBottom: 6 }]}>
          {label}
        </Text>
      ) : null}
      <View
        style={[
          styles.field,
          {
            borderColor: error ? colors.danger : focused ? colors.accent : colors.border,
          },
        ]}
      >
        <View style={styles.prefix}>
          <Text style={[typography.labelM, { color: colors.primary }]}>+91</Text>
        </View>
        <Ionicons name="call-outline" size={20} color={colors.textMuted} style={{ marginRight: spacing.sm }} />
        <TextInput
          value={value}
          onChangeText={onChangeText}
          keyboardType="phone-pad"
          placeholder="9876543210"
          placeholderTextColor={colors.textMuted}
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
          style={[styles.input, typography.bodyM, { fontSize: 15, color: colors.textPrimary }]}
        />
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
  field: {
    height: 56,
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderRadius: 14,
    paddingHorizontal: spacing.lg,
  },
  prefix: {
    paddingRight: spacing.sm,
    marginRight: spacing.sm,
    borderRightWidth: StyleSheet.hairlineWidth,
    borderRightColor: colors.border,
  },
  input: { flex: 1, paddingVertical: 0 },
});
