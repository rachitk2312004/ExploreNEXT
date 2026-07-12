import { useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { createPlannerSession, planSession } from "../../src/lib/api/planner";
import { getApiErrorMessage } from "../../src/lib/api/errors";
import { Button, Input, Screen, ScreenHeader } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

export default function PlannerHomeScreen() {
  const [prompt, setPrompt] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | undefined>();

  const onPlan = async () => {
    const trimmed = prompt.trim();
    if (!trimmed) {
      setError("Describe your trip to get started");
      return;
    }
    setError(undefined);
    setLoading(true);
    try {
      const created = await createPlannerSession(trimmed);
      const sessionId = created.data.id;
      await planSession(sessionId);
      router.push(`/planner/results/${sessionId}` as never);
    } catch (err) {
      setError(getApiErrorMessage(err, "Could not create plan. Please try again."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Screen scroll padded={false} edges={["bottom"]} animate={false}>
      <ScreenHeader title="AI Trip Planner" onBack={() => router.back()} />
      <View style={styles.body}>
        <Text style={styles.lead}>
          Tell us where you want to go, your budget, and travel style — we will build an itinerary.
        </Text>
        <Input
          label="Trip prompt"
          value={prompt}
          onChangeText={setPrompt}
          placeholder="3-day family trip to Manali under ₹25,000..."
          multiline
          numberOfLines={5}
          style={styles.prompt}
          error={error}
        />
        <Button label="Plan my trip" onPress={() => void onPlan()} loading={loading} />
        <Button
          label="My planner sessions"
          variant="secondary"
          onPress={() => router.push("/planner/trips" as never)}
          style={{ marginTop: spacing.md }}
        />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  body: { flex: 1, padding: spacing.lg },
  lead: { ...typography.bodyM, color: colors.textSecondary, marginBottom: spacing.lg },
  prompt: { minHeight: 120, textAlignVertical: "top", paddingTop: spacing.md },
});
