import { ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { getPlannerSession, type ItineraryDayPlan, type PlannerListingCard } from "../../../src/lib/api/planner";
import { formatInr } from "../../../src/lib/trips/format";
import { Button, Card, ScreenHeader, Skeleton } from "../../../src/components/ui";
import { colors, spacing, typography } from "../../../src/theme";

export default function PlannerResultsScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const sessionId = Array.isArray(id) ? id[0] : id;

  const { data, isLoading } = useQuery({
    queryKey: ["planner-session", sessionId],
    queryFn: async () => {
      if (!sessionId) throw new Error("Missing session");
      const res = await getPlannerSession(sessionId);
      return res.data;
    },
    enabled: Boolean(sessionId),
  });

  const intent = data?.intent;
  const budget = data?.budget;
  const recommendations = data?.recommendations ?? [];
  const itinerary = data?.itinerary ?? [];

  return (
    <View style={styles.root}>
      <ScreenHeader title="Your plan" onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={120} />
          <Skeleton width="100%" height={80} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.scroll}>
          <Card>
            <Text style={styles.sectionTitle}>Intent</Text>
            {intent ? (
              <>
                <Text style={styles.line}>Destination: {intent.destination}</Text>
                <Text style={styles.line}>Budget: {formatInr(intent.budget)}</Text>
                <Text style={styles.line}>
                  {intent.startDate} → {intent.endDate} · {intent.groupSize} travelers
                </Text>
              </>
            ) : (
              <Text style={styles.muted}>{data?.rawPrompt ?? "No intent parsed yet"}</Text>
            )}
          </Card>

          {budget ? (
            <Card style={styles.block}>
              <Text style={styles.sectionTitle}>Budget breakdown</Text>
              <Text style={styles.line}>Total: {formatInr(budget.totalBudget)}</Text>
              <Text style={styles.muted}>
                Stay {formatInr(budget.accommodation)} · Transport {formatInr(budget.transport)} ·
                Activities {formatInr(budget.activities)}
              </Text>
            </Card>
          ) : null}

          {recommendations.length > 0 ? (
            <View style={styles.block}>
              <Text style={styles.sectionTitle}>Recommendations</Text>
              {recommendations.map((rec: PlannerListingCard) => (
                <Card key={rec.id} style={{ marginBottom: spacing.sm }}>
                  <Text style={styles.recTitle}>{rec.title}</Text>
                  {rec.city ? <Text style={styles.muted}>{rec.city}</Text> : null}
                  {rec.totalPrice != null ? (
                    <Text style={styles.price}>{formatInr(rec.totalPrice)}</Text>
                  ) : null}
                </Card>
              ))}
            </View>
          ) : null}

          {itinerary.length > 0 ? (
            <View style={styles.block}>
              <Text style={styles.sectionTitle}>Itinerary</Text>
              {itinerary.map((day: ItineraryDayPlan) => (
                <Card key={day.dayNumber} style={{ marginBottom: spacing.sm }}>
                  <Text style={styles.dayTitle}>
                    Day {day.dayNumber}: {day.title}
                  </Text>
                  <Text style={styles.muted}>{day.date}</Text>
                  {day.activities.map((act, i: number) => (
                    <View key={`${day.dayNumber}-${i}`} style={styles.activity}>
                      <Text style={styles.time}>{act.time}</Text>
                      <View style={{ flex: 1 }}>
                        <Text style={styles.actTitle}>{act.title}</Text>
                        {act.description ? <Text style={styles.muted}>{act.description}</Text> : null}
                      </View>
                    </View>
                  ))}
                </Card>
              ))}
            </View>
          ) : null}

          {sessionId ? (
            <Button
              label="Chat to refine"
              variant="secondary"
              onPress={() => router.push({ pathname: "/planner/chat", params: { id: sessionId } } as never)}
              style={{ marginTop: spacing.lg }}
            />
          ) : null}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  pad: { padding: spacing.lg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.giant },
  block: { marginTop: spacing.lg },
  sectionTitle: { ...typography.headingS, color: colors.textPrimary, marginBottom: spacing.sm },
  line: { ...typography.bodyM, color: colors.textPrimary, marginTop: spacing.xs },
  muted: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  recTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  price: { ...typography.labelM, color: colors.accent, marginTop: spacing.xs },
  dayTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  activity: { flexDirection: "row", gap: spacing.md, marginTop: spacing.md },
  time: { ...typography.labelS, color: colors.textMuted, width: 48 },
  actTitle: { ...typography.bodyM, color: colors.textPrimary },
});
