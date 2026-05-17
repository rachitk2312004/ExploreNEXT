import { useRef, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Swipeable } from "react-native-gesture-handler";
import { demoAdminUsers, type AdminUserRow } from "../../../src/lib/admin/demo-data";
import { formatDateShort } from "../../../src/lib/format";
import { suspendUserAdmin } from "../../../src/lib/api/social";
import { Input } from "../../../src/components/ui";
import { Button } from "../../../src/components/ui";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

export default function UserManagementScreen() {
  const insets = useSafeAreaInsets();
  const [users, setUsers] = useState(demoAdminUsers());
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState<AdminUserRow | null>(null);
  const sheetRef = useRef<BottomSheet>(null);

  const filtered = users.filter(
    (u) =>
      u.fullName.toLowerCase().includes(query.toLowerCase()) ||
      u.email.toLowerCase().includes(query.toLowerCase())
  );

  const openUser = (u: AdminUserRow) => {
    setSelected(u);
    sheetRef.current?.expand();
  };

  const suspend = async (id: string) => {
    setUsers((prev) => prev.map((u) => (u.id === id ? { ...u, status: "SUSPENDED" as const } : u)));
    await suspendUserAdmin(id, "Policy violation").catch(() => undefined);
    sheetRef.current?.close();
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Users</Text>
      <Input label="" value={query} onChangeText={setQuery} placeholder="Search users…" style={{ margin: spacing.lg }} />

      <FlashList
        data={filtered}
        contentContainerStyle={{ padding: spacing.lg }}
        keyboardDismissMode="on-drag"
        keyExtractor={(u) => u.id}
        renderItem={({ item }) => (
          <Swipeable
            renderLeftActions={() => (
              <Pressable style={[styles.swipe, { backgroundColor: colors.warning }]} onPress={() => suspend(item.id)}>
                <Text style={styles.swipeText}>Suspend</Text>
              </Pressable>
            )}
            renderRightActions={() => (
              <Pressable
                style={[styles.swipe, { backgroundColor: colors.danger }]}
                onPress={() => setUsers((p) => p.filter((u) => u.id !== item.id))}
              >
                <Text style={styles.swipeText}>Delete</Text>
              </Pressable>
            )}
          >
            <Pressable style={styles.row} onPress={() => openUser(item)}>
              <View style={styles.avatar}>
                <Text style={styles.initial}>{item.fullName.charAt(0)}</Text>
              </View>
              <View style={{ flex: 1 }}>
                <Text style={[typography.bodyM, { fontWeight: "700" }]}>{item.fullName}</Text>
                <Text style={[typography.labelS, { color: colors.textSecondary }]}>{item.email}</Text>
                <View style={styles.badges}>
                  <Text style={styles.badge}>{item.role}</Text>
                  <Text style={styles.badge}>{item.subscription}</Text>
                  <Text style={[styles.badge, item.status === "SUSPENDED" && { color: colors.danger }]}>
                    {item.status}
                  </Text>
                </View>
              </View>
              <Text style={[typography.monoS, { color: colors.textMuted }]}>{formatDateShort(item.joinedAt)}</Text>
            </Pressable>
          </Swipeable>
        )}
      />

      <BottomSheet ref={sheetRef} index={-1} snapPoints={["80%"]} enablePanDownToClose>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          {selected ? (
            <>
              <Text style={typography.headingM}>{selected.fullName}</Text>
              <Text style={typography.bodyS}>{selected.email}</Text>
              {selected.status === "SUSPENDED" ? (
                <View style={styles.suspendedBanner}>
                  <Text style={{ color: colors.danger }}>Account suspended</Text>
                  <Button
                    label="Reinstate"
                    variant="ghost"
                    onPress={() => {
                      setUsers((p) =>
                        p.map((u) => (u.id === selected.id ? { ...u, status: "ACTIVE" } : u))
                      );
                      sheetRef.current?.close();
                    }}
                  />
                </View>
              ) : null}
              <Text style={{ marginTop: spacing.lg }}>
                Trips planned: {selected.tripsPlanned} · Reviews: {selected.reviewsWritten}
              </Text>
              <Button label="Suspend Account" variant="secondary" onPress={() => suspend(selected.id)} style={{ marginTop: spacing.xl }} />
              <Button label="Delete Account" onPress={() => setUsers((p) => p.filter((u) => u.id !== selected.id))} style={{ marginTop: spacing.md }} />
            </>
          ) : null}
        </BottomSheetScrollView>
      </BottomSheet>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.md,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: 8,
    ...shadows.cardShadow,
  },
  avatar: { width: 40, height: 40, borderRadius: 20, backgroundColor: colors.primary, alignItems: "center", justifyContent: "center" },
  initial: { color: colors.textInverse, fontWeight: "700" },
  badges: { flexDirection: "row", flexWrap: "wrap", gap: 4, marginTop: 4 },
  badge: { ...typography.labelS, color: colors.textMuted },
  swipe: { justifyContent: "center", paddingHorizontal: spacing.xl, marginBottom: 8, borderRadius: radii.lg },
  swipeText: { ...typography.labelM, color: colors.textInverse },
  suspendedBanner: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.danger + "18",
    borderRadius: radii.md,
  },
});
