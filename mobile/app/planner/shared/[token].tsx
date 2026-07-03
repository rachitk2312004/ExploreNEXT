import { ScrollView, StyleSheet, Text, View } from "react-native";
import { useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { getSharedPlan, type ItineraryDayPlan } from "../../../src/lib/api/planner";
import { formatInr } from "../../../src/lib/trips/format";
import { Card, ScreenHeader, Skeleton } from "../../../src/components/ui";
import { colors, spacing, typography } from "../../../src/theme";

export default function SharedPlanScreen() {
  const { token } = useLocalSearchParams<{ token: string }>();
  const shareToken = Array.isArray(token) ? token[0] : token;

  const { data, isLoading } = useQuery({
    queryKey: ["shared-plan", shareToken],
    queryFn: async () => {
      if (!shareToken) throw new Error("Missing token");
      const res = await getSharedPlan(shareToken);
      return res.data;
    },
    enabled: Boolean(shareToken),
  });

  return (
    <View style={styles.root}>
      <ScreenHeader title="Shared plan" showBack={false} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={120} />
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.scroll}>
          <Card>
            <Text style={styles.prompt}>{data?.rawPrompt}</Text>
            {data?.intent ? (
              <Text style={styles.meta}>
                {data.intent.destination} · {formatInr(data.intent.budget)}
              </Text>
            ) : null}
          </Card>
          {(data?.itinerary ?? []).map((day: ItineraryDayPlan) => (
            <Card key={day.dayNumber} style={styles.day}>
              <Text style={styles.dayTitle}>
                Day {day.dayNumber}: {day.title}
              </Text>
              {day.activities.map((act, i: number) => (
                <Text key={i} style={styles.activity}>
                  {act.time} — {act.title}
                </Text>
              ))}
            </Card>
          ))}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  pad: { padding: spacing.lg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.giant },
  prompt: { ...typography.bodyM, color: colors.textPrimary },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.sm },
  day: { marginTop: spacing.md },
  dayTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  activity: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
});
