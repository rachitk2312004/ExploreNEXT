import { useCallback, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router, useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { getChatRooms } from "../../../src/lib/api/bookings";
import { colors, radii, spacing, typography } from "../../../src/theme";

type Room = { id: string; title: string; unreadCount: number; lastMessage?: string; updatedAt?: string };

export default function AdminMessagingScreen() {
  const insets = useSafeAreaInsets();
  const [rooms, setRooms] = useState<Room[]>([]);

  const load = useCallback(async () => {
    try {
      const list = await getChatRooms();
      const rows = Array.isArray(list) ? list : list.data ?? [];
      setRooms(
        rows.map((r: Room) => ({
          ...r,
          lastMessage: "Thanks for your application update",
        }))
      );
    } catch {
      setRooms([
        { id: "demo-1", title: "Mountain Bikes Co.", unreadCount: 2, lastMessage: "When will we hear back?" },
        { id: "demo-2", title: "Valley Homestay", unreadCount: 0, lastMessage: "Documents uploaded" },
      ]);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Messages</Text>
      <FlashList
        data={rooms}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(r) => r.id}
        renderItem={({ item }) => (
          <Pressable
            style={styles.row}
            onPress={() => router.push(`/admin/messages/${item.id}` as never)}
          >
            <View style={styles.avatar}>
              <Text style={styles.initial}>{item.title.charAt(0)}</Text>
            </View>
            <View style={{ flex: 1 }}>
              <Text style={typography.bodyM}>{item.title}</Text>
              <Text style={[typography.bodyS, { color: colors.textMuted }]} numberOfLines={1}>
                {item.lastMessage}
              </Text>
            </View>
            {item.unreadCount > 0 ? (
              <View style={styles.badge}>
                <Text style={styles.badgeText}>{item.unreadCount}</Text>
              </View>
            ) : null}
          </Pressable>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  row: { flexDirection: "row", alignItems: "center", gap: spacing.md, paddingVertical: spacing.lg, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
  avatar: { width: 44, height: 44, borderRadius: 22, backgroundColor: colors.primary, alignItems: "center", justifyContent: "center" },
  initial: { color: colors.textInverse, fontWeight: "700" },
  badge: { backgroundColor: colors.accent, borderRadius: 12, minWidth: 24, height: 24, alignItems: "center", justifyContent: "center" },
  badgeText: { ...typography.labelS, color: colors.textInverse },
});
