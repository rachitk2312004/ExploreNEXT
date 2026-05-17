import { StyleSheet, Text, View } from "react-native";
import LottieView from "lottie-react-native";
import { router } from "expo-router";
import { Button, Screen } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

const STEPS = [
  { label: "Submitted", done: true },
  { label: "Under Review", done: false },
  { label: "Decision", done: false },
];

export default function SubmitSuccessScreen() {
  return (
    <Screen>
      <View style={styles.wrap}>
        <LottieView
          autoPlay
          loop={false}
          style={styles.lottie}
          source={{ uri: "https://assets2.lottiefiles.com/packages/lf20_jbrw3hcz.json" }}
        />
        <Text style={styles.title}>Submitted!</Text>
        <Text style={styles.sub}>Your place is under review</Text>

        <View style={styles.timeline}>
          {STEPS.map((s, i) => (
            <View key={s.label} style={styles.stepRow}>
              <View style={[styles.dot, s.done ? styles.dotDone : styles.dotPending]} />
              {i < STEPS.length - 1 ? <View style={styles.line} /> : null}
              <Text style={[typography.bodyM, { color: s.done ? colors.success : colors.textMuted }]}>
                {s.label}
              </Text>
            </View>
          ))}
        </View>

        <Button
          label="Track Status"
          onPress={() => router.push("/places/submissions" as never)}
          style={{ marginTop: spacing.xxl, width: "100%" }}
        />
        <Button
          label="Back to Explore"
          variant="ghost"
          onPress={() => router.replace("/(app)/explore")}
          style={{ marginTop: spacing.md }}
        />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  wrap: { flex: 1, alignItems: "center", justifyContent: "center", padding: spacing.xxl },
  lottie: { width: 160, height: 160 },
  title: { ...typography.displayM, color: colors.success, marginTop: spacing.lg },
  sub: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.sm },
  timeline: { marginTop: spacing.xxxl, alignSelf: "stretch" },
  stepRow: { flexDirection: "row", alignItems: "center", gap: spacing.md, marginBottom: spacing.lg },
  dot: { width: 12, height: 12, borderRadius: 6 },
  dotDone: { backgroundColor: colors.success },
  dotPending: { borderWidth: 2, borderColor: colors.border, backgroundColor: colors.surface },
  line: { position: "absolute", left: 5, top: 14, width: 2, height: 28, backgroundColor: colors.border },
});
