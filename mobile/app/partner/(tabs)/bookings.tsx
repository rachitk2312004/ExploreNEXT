import { useCallback, useRef, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Swipeable } from "react-native-gesture-handler";
import { Ionicons } from "@expo/vector-icons";
import Toast from "react-native-toast-message";
import { listPartnerBookings, type PartnerBookingRow } from "../../../src/lib/api/bookings";
import { formatInr } from "../../../src/lib/trips/format";
import { Button } from "../../../src/components/ui";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

type Tab = "ALL" | "PENDING" | "CONFIRMED" | "COMPLETED" | "CANCELLED";

const TABS: { id: Tab; label: string }[] = [
  { id: "ALL", label: "All" },
  { id: "PENDING", label: "Pending" },
  { id: "CONFIRMED", label: "Confirmed" },
  { id: "COMPLETED", label: "Completed" },
  { id: "CANCELLED", label: "Cancelled" },
];

export default function PartnerBookingManagementScreen() {
  const insets = useSafeAreaInsets();
  const [tab, setTab] = useState<Tab>("ALL");
  const [rows, setRows] = useState<PartnerBookingRow[]>([]);
  const [selected, setSelected] = useState<PartnerBookingRow | null>(null);
  const sheetRef = useRef<BottomSheet>(null);

  const load = useCallback(async () => {
    setRows(await listPartnerBookings());
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const pendingCount = rows.filter((r) => r.status === "PENDING").length;
  const filtered =
    tab === "ALL" ? rows : rows.filter((r) => r.status === tab);

  const openDetail = (b: PartnerBookingRow) => {
    setSelected(b);
    sheetRef.current?.expand();
  };

  const updateStatus = (id: string, status: string) => {
    setRows((prev) => prev.map((r) => (r.id === id ? { ...r, status } : r)));
    Toast.show({ type: "success", text1: `Booking ${status.toLowerCase()}` });
    sheetRef.current?.close();
  };

  const renderRight = (b: PartnerBookingRow) => (
    <Pressable style={[styles.swipeAction, { backgroundColor: colors.success }]} onPress={() => updateStatus(b.id, "CONFIRMED")}>
      <Text style={styles.swipeText}>Confirm</Text>
    </Pressable>
  );

  const renderLeft = (b: PartnerBookingRow) => (
    <Pressable style={[styles.swipeAction, { backgroundColor: colors.danger }]} onPress={() => updateStatus(b.id, "CANCELLED")}>
      <Text style={styles.swipeText}>Cancel</Text>
    </Pressable>
  );

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Bookings</Text>
      <View style={styles.tabs}>
        {TABS.map((t) => (
          <Pressable key={t.id} onPress={() => setTab(t.id)} style={styles.tab}>
            <Text style={[styles.tabLabel, tab === t.id && styles.tabOn]}>{t.label}</Text>
            {t.id === "PENDING" && pendingCount > 0 ? (
              <View style={styles.badge}>
                <Text style={styles.badgeText}>{pendingCount}</Text>
              </View>
            ) : null}
          </Pressable>
        ))}
      </View>

      <FlashList
        data={filtered}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(b) => b.id}
        renderItem={({ item }) => (
          <Swipeable
            renderRightActions={() => (item.status === "PENDING" ? renderRight(item) : null)}
            renderLeftActions={() => (item.status === "PENDING" ? renderLeft(item) : null)}
          >
            <Pressable style={styles.card} onPress={() => openDetail(item)}>
              <View style={styles.avatar}>
                <Text style={styles.initial}>{item.guestInitials}</Text>
              </View>
              <View style={{ flex: 1 }}>
                <Text style={typography.bodyM}>{item.guestName}</Text>
                <Text style={[typography.monoS, { color: colors.textMuted }]}>#{item.id.slice(0, 8)}</Text>
                <Text style={[typography.labelS, { color: colors.textSecondary, marginTop: spacing.xs }]}>
                  {item.inventoryName} · {item.checkIn} → {item.checkOut}
                </Text>
              </View>
              <View style={{ alignItems: "flex-end" }}>
                <Text style={[typography.monoM, { color: colors.accent }]}>{formatInr(item.totalAmount)}</Text>
                <Text style={[typography.labelS, { marginTop: spacing.xs }]}>{item.status}</Text>
              </View>
            </Pressable>
          </Swipeable>
        )}
      />

      <BottomSheet ref={sheetRef} index={-1} snapPoints={["55%"]} enablePanDownToClose>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          {selected ? (
            <>
              <Text style={typography.headingM}>{selected.guestName}</Text>
              <Text style={[typography.monoS, { color: colors.textMuted }]}>Booking {selected.id}</Text>
              <View style={styles.verifyRow}>
                <Ionicons
                  name={selected.idVerified ? "checkmark-circle" : "warning"}
                  size={20}
                  color={selected.idVerified ? colors.success : colors.warning}
                />
                <Text style={typography.bodyM}>
                  {selected.idVerified ? "ID Verified" : "ID Pending"}
                </Text>
              </View>
              <Text style={[typography.bodyM, { marginTop: spacing.md }]}>
                {selected.inventoryName} · {selected.checkIn} → {selected.checkOut}
              </Text>
              <Text style={[typography.monoM, { color: colors.accent, marginTop: spacing.sm }]}>
                {formatInr(selected.totalAmount)}
              </Text>
              <Text style={{ marginTop: spacing.sm }}>
                Payment: {selected.paymentStatus === "PAID" ? "✓ Paid" : "⚠️ Pending"}
              </Text>
              {selected.status === "PENDING" ? (
                <View style={{ marginTop: spacing.xl, gap: spacing.md }}>
                  <Button label="Confirm Booking" onPress={() => updateStatus(selected.id, "CONFIRMED")} />
                  <Button label="Decline" variant="secondary" onPress={() => updateStatus(selected.id, "CANCELLED")} />
                </View>
              ) : null}
              {selected.status === "CONFIRMED" ? (
                <View style={{ marginTop: spacing.xl, gap: spacing.md }}>
                  <Button label="Mark as Complete" onPress={() => updateStatus(selected.id, "COMPLETED")} />
                  <Button label="Contact Guest" variant="ghost" onPress={() => {}} />
                </View>
              ) : null}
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
  tabs: { flexDirection: "row", paddingHorizontal: spacing.lg, marginTop: spacing.md, flexWrap: "wrap", gap: spacing.sm },
  tab: { flexDirection: "row", alignItems: "center", marginRight: spacing.md },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabOn: { color: colors.primary, fontWeight: "600" },
  badge: {
    marginLeft: 4,
    backgroundColor: colors.danger,
    borderRadius: 10,
    minWidth: 18,
    height: 18,
    alignItems: "center",
    justifyContent: "center",
  },
  badgeText: { ...typography.labelS, color: colors.textInverse, fontSize: 10 },
  card: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.md,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    ...shadows.cardShadow,
  },
  avatar: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: colors.primary,
    alignItems: "center",
    justifyContent: "center",
  },
  initial: { color: colors.textInverse, fontWeight: "700" },
  swipeAction: { justifyContent: "center", paddingHorizontal: spacing.xl, marginBottom: spacing.md, borderRadius: radii.lg },
  swipeText: { ...typography.labelM, color: colors.textInverse },
  verifyRow: { flexDirection: "row", alignItems: "center", gap: spacing.sm, marginTop: spacing.md },
});
