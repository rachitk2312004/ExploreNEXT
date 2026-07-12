import { useCallback, useState } from "react";
import { FlatList, Pressable, StyleSheet, Text, View } from "react-native";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import { EmptyState } from "../../src/components/ui";
import { Card } from "../../src/components/ui";
import {
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  type AppNotification,
} from "../../src/lib/api/notifications";
import { colors, spacing, typography } from "../../src/theme";

function typeOf(n: AppNotification) {
  return n.notificationType ?? n.type ?? "SYSTEM";
}

export default function NotificationsScreen() {
  const insets = useSafeAreaInsets();
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading, isRefetching, refetch } = useQuery({
    queryKey: ["notifications", page],
    queryFn: () => listNotifications(page, 20),
  });

  const items: AppNotification[] = data?.data?.content ?? [];
  const hasMore = data?.data && !data.data.last && (data.data.totalPages ?? 0) > page + 1;

  const onRead = useCallback(
    async (n: AppNotification) => {
      if (n.read) return;
      try {
        await markNotificationRead(n.id);
        await qc.invalidateQueries({ queryKey: ["notifications"] });
        await qc.invalidateQueries({ queryKey: ["notifications-unread"] });
      } catch {
        /* ignore */
      }
    },
    [qc]
  );

  const onMarkAll = useCallback(async () => {
    try {
      await markAllNotificationsRead();
      await qc.invalidateQueries({ queryKey: ["notifications"] });
      await qc.invalidateQueries({ queryKey: ["notifications-unread"] });
    } catch {
      /* ignore */
    }
  }, [qc]);

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Text style={styles.title}>Notifications</Text>
        {items.some((n) => !n.read) && (
          <Pressable onPress={onMarkAll}>
            <Text style={styles.markAll}>Mark all read</Text>
          </Pressable>
        )}
      </View>

      <FlatList
        data={items}
        keyExtractor={(n) => n.id}
        refreshing={isRefetching}
        onRefresh={() => refetch()}
        contentContainerStyle={styles.list}
        ListEmptyComponent={
          isLoading ? null : (
            <EmptyState title="You're all caught up" subtitle="Booking, trip, and social updates appear here" icon="notifications-outline" />
          )
        }
        renderItem={({ item }) => (
          <Pressable onPress={() => onRead(item)}>
            <Card style={[styles.card, !item.read && styles.unread]}>
              <Text style={styles.cardTitle}>{item.title}</Text>
              {!!item.body && <Text style={styles.body}>{item.body}</Text>}
              <Text style={styles.meta}>{typeOf(item)}</Text>
            </Card>
          </Pressable>
        )}
        ListFooterComponent={
          hasMore ? (
            <Pressable style={styles.more} onPress={() => setPage((p) => p + 1)}>
              <Text style={styles.markAll}>Load more</Text>
              <Ionicons name="chevron-down" size={16} color={colors.accent} />
            </Pressable>
          ) : null
        }
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
  },
  title: { ...typography.headingM, color: colors.primary },
  markAll: { ...typography.labelM, color: colors.accent, fontWeight: "600" },
  list: { padding: spacing.lg, gap: spacing.sm, flexGrow: 1 },
  card: { marginBottom: spacing.sm },
  unread: { borderColor: colors.accent, borderWidth: 1 },
  cardTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  body: { ...typography.bodyS, color: colors.textSecondary, marginTop: 4 },
  meta: { ...typography.bodyS, color: colors.textMuted, marginTop: 8 },
  more: { flexDirection: "row", alignItems: "center", justifyContent: "center", gap: 6, padding: spacing.md },
});
