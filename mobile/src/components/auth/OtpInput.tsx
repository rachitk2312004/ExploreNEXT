import { useRef, useEffect } from "react";
import {
  StyleSheet,
  TextInput,
  View,
  type NativeSyntheticEvent,
  type TextInputKeyPressEventData,
} from "react-native";
import Animated, {
  useAnimatedStyle,
  useSharedValue,
  withSequence,
  withTiming,
} from "react-native-reanimated";
import { colors, typography } from "../../theme";

type Props = {
  value: string;
  onChange: (value: string) => void;
  length?: number;
  error?: boolean;
  disabled?: boolean;
};

export function OtpInput({ value, onChange, length = 6, error, disabled }: Props) {
  const refs = useRef<(TextInput | null)[]>([]);
  const shake = useSharedValue(0);

  useEffect(() => {
    if (error) {
      shake.value = withSequence(
        withTiming(-8, { duration: 50 }),
        withTiming(8, { duration: 50 }),
        withTiming(-6, { duration: 50 }),
        withTiming(6, { duration: 50 }),
        withTiming(0, { duration: 50 })
      );
    }
  }, [error, shake]);

  const animatedStyle = useAnimatedStyle(() => ({
    transform: [{ translateX: shake.value }],
  }));

  const digits = value.padEnd(length, " ").slice(0, length).split("");

  const setAt = (index: number, char: string) => {
    const arr = value.padEnd(length, " ").slice(0, length).split("");
    arr[index] = char;
    onChange(arr.join("").replace(/\s/g, "").slice(0, length));
  };

  const onKeyPress = (index: number, e: NativeSyntheticEvent<TextInputKeyPressEventData>) => {
    if (e.nativeEvent.key === "Backspace") {
      if (digits[index]?.trim()) setAt(index, "");
      else if (index > 0) {
        setAt(index - 1, "");
        refs.current[index - 1]?.focus();
      }
    }
  };

  const onChangeText = (index: number, text: string) => {
    const d = text.replace(/\D/g, "").slice(-1);
    if (!d) return;
    setAt(index, d);
    if (index < length - 1) refs.current[index + 1]?.focus();
  };

  return (
    <Animated.View style={[styles.row, animatedStyle]}>
      {Array.from({ length }).map((_, i) => (
        <TextInput
          key={i}
          ref={(el) => {
            refs.current[i] = el;
          }}
          style={[
            styles.box,
            typography.headingL,
            {
              borderColor: error ? colors.danger : colors.border,
              color: colors.textPrimary,
            },
          ]}
          keyboardType="number-pad"
          maxLength={1}
          value={digits[i]?.trim() ? digits[i] : ""}
          editable={!disabled}
          onChangeText={(t) => onChangeText(i, t)}
          onKeyPress={(e) => onKeyPress(i, e)}
          selectTextOnFocus
        />
      ))}
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    justifyContent: "space-between",
    gap: 8,
  },
  box: {
    width: 52,
    height: 56,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderRadius: 12,
    textAlign: "center",
    padding: 0,
  },
});
