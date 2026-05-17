import { StyleSheet, Text, View } from "react-native";
import Animated, { FadeIn } from "react-native-reanimated";
import { Ionicons } from "@expo/vector-icons";
import { colors, spacing, typography } from "../../theme";

const STEPS = ["Submitted", "Document Verification", "Approval Decision"];

export function PartnerStatusTimeline() {
  return (
    <View style={styles.wrap}>
      {STEPS.map((label, i) => {
        const done = i === 0;
        const active = i === 0;
        return (
          <View key={label} style={styles.row}>
            <View style={styles.lineCol}>
              <View style={[styles.dot, done && styles.dotDone, active && styles.dotActive]}>
                {done ? (
                  <Animated.View entering={FadeIn}>
                    <Ionicons name="checkmark" size={14} color={colors.textInverse} />
                  </Animated.View>
                ) : null}
              </View>
              {i < STEPS.length - 1 ? <View style={styles.line} /> : null}
            </View>
            <Text style={[typography.bodyM, { color: done ? colors.textPrimary : colors.textMuted }]}>
              {label}
            </Text>
          </View>
        );
      })}
      <Text style={[typography.bodyM, { color: colors.textSecondary, marginTop: spacing.xl }]}>
        Estimated: 2–3 business days
      </Text>
      <Text style={[typography.labelM, { color: colors.textMuted, marginTop: spacing.sm }]}>
        We&apos;ll notify you via email and SMS
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { padding: spacing.lg },
  row: { flexDirection: "row", alignItems: "flex-start", marginBottom: spacing.md },
  lineCol: { alignItems: "center", width: 28, marginRight: spacing.md },
  dot: {
    width: 22,
    height: 22,
    borderRadius: 11,
    borderWidth: 2,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  dotDone: { backgroundColor: colors.accent, borderColor: colors.accent },
  dotActive: { transform: [{ scale: 1.1 }] },
  line: { width: 2, flex: 1, minHeight: 28, backgroundColor: colors.border, marginVertical: spacing.xs },
});
