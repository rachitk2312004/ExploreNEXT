import { useEffect, useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import Animated, {
  Easing,
  useAnimatedStyle,
  useSharedValue,
  withRepeat,
  withTiming,
} from "react-native-reanimated";
import { CompassLogo } from "../icons/CompassLogo";
import { AI_GENERATION_STEPS } from "../../constants/trip-transport";
import { colors, spacing, typography } from "../../theme";

type Props = { visible: boolean };

export function AiGenerationLoader({ visible }: Props) {
  const [doneIndex, setDoneIndex] = useState(0);
  const rotation = useSharedValue(0);

  useEffect(() => {
    if (!visible) {
      setDoneIndex(0);
      return;
    }
    rotation.value = withRepeat(withTiming(360, { duration: 4000, easing: Easing.linear }), -1);
    const t = setInterval(() => {
      setDoneIndex((i) => Math.min(i + 1, AI_GENERATION_STEPS.length - 1));
    }, 1500);
    return () => clearInterval(t);
  }, [visible, rotation]);

  const spinStyle = useAnimatedStyle(() => ({
    transform: [{ rotate: `${rotation.value}deg` }],
  }));

  if (!visible) return null;

  return (
    <View style={styles.overlay}>
      <Animated.View style={spinStyle}>
        <CompassLogo size={96} color={colors.accent} />
      </Animated.View>
      <Text style={styles.title}>Building your trip</Text>
      <View style={styles.steps}>
        {AI_GENERATION_STEPS.map((msg, i) => {
          const done = i < doneIndex;
          const active = i === doneIndex;
          return (
            <View key={msg} style={styles.stepRow}>
              <Text style={[styles.stepIcon, done && { color: colors.accent }]}>
                {done ? "✓" : active ? "●" : "○"}
              </Text>
              <Text
                style={[
                  typography.labelM,
                  { color: colors.textInverse, opacity: done || active ? 1 : 0.4 },
                ]}
              >
                {msg}
              </Text>
            </View>
          );
        })}
      </View>
      <Text style={styles.hint}>This usually takes 10–15 seconds</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  overlay: {
    ...StyleSheet.absoluteFillObject,
    backgroundColor: colors.primary,
    zIndex: 200,
    alignItems: "center",
    justifyContent: "center",
    padding: spacing.xxl,
  },
  title: {
    ...typography.displayM,
    color: colors.textInverse,
    marginTop: spacing.xxl,
  },
  steps: { marginTop: spacing.xxxl, alignSelf: "stretch", gap: spacing.md },
  stepRow: { flexDirection: "row", alignItems: "center", gap: spacing.md },
  stepIcon: { width: 20, color: "rgba(255,255,255,0.4)", fontSize: 16 },
  hint: { ...typography.bodyS, color: "rgba(255,255,255,0.5)", marginTop: spacing.xxxl },
});
