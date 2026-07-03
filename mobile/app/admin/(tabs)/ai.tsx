import { ScrollView, StyleSheet, Text, View } from "react-native";
import { useQuery } from "@tanstack/react-query";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AdminKpiCard } from "../../../src/components/admin/AdminCharts";
import { getAdminAiAnalytics } from "../../../src/lib/api/planner";
import { colors, spacing, typography } from "../../../src/theme";

export default function AdminAiScreen() {
  const insets = useSafeAreaInsets();

  const { data, isLoading } = useQuery({
    queryKey: ["admin-ai-analytics"],
    queryFn: async () => {
      const res = await getAdminAiAnalytics();
      return res.data;
    },
  });

  const metrics = data ?? {};

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.lg, paddingBottom: spacing.giant }}
    >
      <Text style={styles.title}>AI Planner</Text>
      {isLoading ? (
        <Text style={styles.muted}>Loading analytics...</Text>
      ) : (
        <View style={styles.grid}>
          <AdminKpiCard
            emoji="🤖"
            label="Sessions"
            value={String(metrics.totalSessions ?? metrics.sessions ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="✅"
            label="Completed"
            value={String(metrics.completedSessions ?? metrics.completed ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="💬"
            label="Chat messages"
            value={String(metrics.chatMessages ?? metrics.totalMessages ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="📤"
            label="Shared plans"
            value={String(metrics.sharedPlans ?? metrics.shares ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="⏱️"
            label="Avg plan time"
            value={`${String(metrics.avgPlanTimeSeconds ?? metrics.avgDuration ?? 0)}s`}
            trend="—"
          />
          <AdminKpiCard
            emoji="🎯"
            label="Conversion"
            value={`${String(metrics.bookingConversionRate ?? metrics.conversionRate ?? 0)}%`}
            trend="—"
          />
        </View>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: {
    ...typography.headingL,
    paddingHorizontal: spacing.lg,
    fontFamily: "CormorantGaramond_600SemiBold",
  },
  muted: { ...typography.bodyM, color: colors.textSecondary, padding: spacing.lg },
  grid: {
    flexDirection: "row",
    flexWrap: "wrap",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    marginTop: spacing.lg,
  },
});
