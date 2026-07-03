import { ScrollView, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../../src/store/auth";
import { getPartnerAiImpressions } from "../../src/lib/api/planner";
import { Card, EmptyState, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

export default function PartnerAiImpressionsScreen() {
  const partnerId = useAuth((s) => s.user?.bookingPartnerId);

  const { data, isLoading } = useQuery({
    queryKey: ["partner-ai-impressions", partnerId],
    queryFn: async () => {
      if (!partnerId) return [];
      const res = await getPartnerAiImpressions(partnerId);
      return res.data ?? [];
    },
    enabled: Boolean(partnerId),
  });

  const rows = data ?? [];

  return (
    <View style={styles.root}>
      <ScreenHeader title="AI Impressions" onBack={() => router.back()} />
      {!partnerId ? (
        <EmptyState
          title="Partner profile required"
          subtitle="Complete partner onboarding to view AI recommendation insights"
          icon="sparkles-outline"
        />
      ) : isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={72} />
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.scroll}>
          {rows.length === 0 ? (
            <EmptyState
              title="No impressions yet"
              subtitle="When the AI planner recommends your listings, stats appear here"
              icon="analytics-outline"
            />
          ) : (
            rows.map((row) => (
              <Card key={row.listingId} style={styles.row}>
                <Text style={styles.title}>{row.listingTitle}</Text>
                <Text style={styles.meta}>
                  {row.entityType} · {row.impressions} impressions · {row.conversions} bookings
                </Text>
              </Card>
            ))
          )}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  pad: { padding: spacing.lg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.giant },
  row: { marginBottom: spacing.md },
  title: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
});
