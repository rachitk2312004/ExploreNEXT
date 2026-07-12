import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { getMyPlannerSessions } from "../../src/lib/api/planner";
import { Card, EmptyState, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, spacing, typography } from "../../src/theme";

export default function PlannerTripsScreen() {
  const { data, isLoading, refetch, isRefetching } = useQuery({
    queryKey: ["planner-sessions"],
    queryFn: async () => {
      const res = await getMyPlannerSessions();
      return res.data.content ?? [];
    },
  });

  const sessions = data ?? [];

  return (
    <View style={styles.root}>
      <ScreenHeader title="My plans" onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={88} />
          <Skeleton width="100%" height={88} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <FlashList
          data={sessions}
          keyExtractor={(s) => s.id}
          contentContainerStyle={styles.list}
          onRefresh={refetch}
          refreshing={isRefetching}
          ListEmptyComponent={
            <EmptyState title="No plans yet" subtitle="Start with the smart trip planner" icon="map-outline" />
          }
          renderItem={({ item }) => (
            <Pressable onPress={() => router.push(`/planner/results/${item.id}` as never)}>
              <Card style={styles.card}>
                <Text style={styles.prompt} numberOfLines={2}>
                  {item.rawPrompt}
                </Text>
                <Text style={styles.meta}>
                  {item.status} · {new Date(item.createdAt).toLocaleDateString()}
                </Text>
              </Card>
            </Pressable>
          )}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  pad: { padding: spacing.lg },
  list: { padding: spacing.lg, paddingBottom: spacing.giant },
  card: { marginBottom: spacing.md },
  prompt: { ...typography.bodyM, color: colors.textPrimary },
  meta: { ...typography.bodyS, color: colors.textMuted, marginTop: spacing.sm },
});
