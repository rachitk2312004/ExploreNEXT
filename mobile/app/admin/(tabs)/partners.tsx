import { useCallback, useRef, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { listPendingPartners, approvePartner, type PartnerProfile } from "../../../src/lib/api/bookings";
import { partnerTypeLabel } from "../../../src/constants/partner";
import { formatInr } from "../../../src/lib/trips/format";
import { Button } from "../../../src/components/ui";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

type Tab = "APPLICATIONS" | "ACTIVE" | "SUSPENDED";

const DEMO_ACTIVE: (PartnerProfile & { rating?: number; bookings?: number; revenue?: number })[] = [
  { id: "p1", businessName: "Himalayan Homestay", partnerType: "HOTEL_OWNER", status: "APPROVED", city: "Manali", rating: 4.6, bookings: 48, revenue: 124500 },
  { id: "p2", businessName: "Valley Cabs", partnerType: "TAXI_OWNER", status: "APPROVED", city: "Manali", rating: 4.4, bookings: 32, revenue: 89000 },
];

export default function PartnerManagementScreen() {
  const insets = useSafeAreaInsets();
  const [tab, setTab] = useState<Tab>("APPLICATIONS");
  const [applications, setApplications] = useState<PartnerProfile[]>([]);
  const [active] = useState(DEMO_ACTIVE);
  const [rejectSheet, setRejectSheet] = useState(false);
  const [target, setTarget] = useState<PartnerProfile | null>(null);
  const sheetRef = useRef<BottomSheet>(null);

  const load = useCallback(async () => {
    try {
      const res = await listPendingPartners();
      setApplications(res.data?.content ?? []);
    } catch {
      setApplications([]);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const approve = async (id: string) => {
    await approvePartner(id).catch(() => undefined);
    setApplications((a) => a.filter((p) => p.id !== id));
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Partners</Text>
      <View style={styles.tabs}>
        {(["APPLICATIONS", "ACTIVE", "SUSPENDED"] as Tab[]).map((t) => (
          <Pressable key={t} onPress={() => setTab(t)} style={styles.tab}>
            <Text style={[styles.tabLabel, tab === t && styles.tabOn]}>
              {t === "APPLICATIONS" ? `Applications (${applications.length})` : t}
            </Text>
          </Pressable>
        ))}
      </View>

      {tab === "APPLICATIONS" ? (
        <FlashList
          data={applications}
          contentContainerStyle={{ padding: spacing.lg }}
          keyExtractor={(p) => p.id}
          ListEmptyComponent={<Text style={styles.empty}>No pending applications</Text>}
          renderItem={({ item }) => (
            <View style={styles.appCard}>
              <Text style={{ fontSize: 40 }}>🏨</Text>
              <View style={{ flex: 1, marginLeft: spacing.md }}>
                <Text style={typography.headingS}>{item.businessName}</Text>
                <Text style={typography.bodyS}>{partnerTypeLabel(String(item.partnerType))}</Text>
                <Text style={[typography.labelS, { color: colors.textMuted }]}>
                  {item.city} · {item.createdAt?.slice(0, 10) ?? "Recently"}
                </Text>
                <Button label="View Documents" variant="ghost" fullWidth={false} onPress={() => {}} style={{ marginTop: spacing.sm, alignSelf: "flex-start" }} />
              </View>
              <View style={styles.actions}>
                <Pressable style={[styles.act, { backgroundColor: colors.success }]} onPress={() => approve(item.id)}>
                  <Text style={styles.actText}>✓ Approve</Text>
                </Pressable>
                <Pressable
                  style={[styles.act, { backgroundColor: colors.danger }]}
                  onPress={() => {
                    setTarget(item);
                    setRejectSheet(true);
                    sheetRef.current?.expand();
                  }}
                >
                  <Text style={styles.actText}>✗ Reject</Text>
                </Pressable>
              </View>
            </View>
          )}
        />
      ) : (
        <FlashList
          data={tab === "ACTIVE" ? active : []}
          contentContainerStyle={{ padding: spacing.lg }}
          keyExtractor={(p) => p.id}
          renderItem={({ item }) => (
            <Pressable style={styles.compactRow}>
              <Text>🏨</Text>
              <View style={{ flex: 1, marginLeft: spacing.md }}>
                <Text style={typography.bodyM}>{item.businessName}</Text>
                <Text style={[typography.labelS, { color: colors.textSecondary }]}>{item.city}</Text>
              </View>
              <Text style={typography.labelS}>⭐ {(item as { rating?: number }).rating ?? 4.5}</Text>
              <Text style={[typography.monoS, { color: colors.accent }]}>
                {formatInr((item as { revenue?: number }).revenue ?? 0)}
              </Text>
            </Pressable>
          )}
        />
      )}

      <BottomSheet ref={sheetRef} index={rejectSheet ? 0 : -1} enablePanDownToClose onClose={() => setRejectSheet(false)} snapPoints={["35%"]}>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Reject application</Text>
          <Button
            label="Submit Rejection"
            onPress={() => {
              if (target) setApplications((a) => a.filter((p) => p.id !== target.id));
              setRejectSheet(false);
              sheetRef.current?.close();
            }}
            style={{ marginTop: spacing.lg }}
          />
        </BottomSheetScrollView>
      </BottomSheet>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  tabs: { flexDirection: "row", flexWrap: "wrap", paddingHorizontal: spacing.lg, marginTop: spacing.md, gap: spacing.sm },
  tab: {},
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabOn: { color: colors.primary, fontWeight: "600" },
  appCard: { backgroundColor: colors.surface, borderRadius: radii.lg, padding: spacing.lg, marginBottom: spacing.md, ...shadows.cardShadow },
  actions: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.lg },
  act: { flex: 1, padding: spacing.md, borderRadius: radii.md, alignItems: "center" },
  actText: { ...typography.labelM, color: colors.textInverse },
  compactRow: { flexDirection: "row", alignItems: "center", padding: spacing.lg, backgroundColor: colors.surface, borderRadius: radii.md, marginBottom: spacing.sm },
  empty: { textAlign: "center", color: colors.textMuted, marginTop: spacing.xxxl },
});
