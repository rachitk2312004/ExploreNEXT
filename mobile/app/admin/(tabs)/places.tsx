import { useCallback, useRef, useState } from "react";
import { Image } from "expo-image";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { getPendingPlaces, moderatePlace, type PlaceCard } from "../../../src/lib/api/places";
import { timeAgo } from "../../../src/lib/format";
import { Button, Input } from "../../../src/components/ui";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

type Tab = "PENDING" | "APPROVED" | "REJECTED";

const REJECT_REASONS = [
  "Duplicate place",
  "Low quality images",
  "Incorrect info",
  "Inappropriate content",
  "Custom...",
];

export default function PlaceModerationScreen() {
  const insets = useSafeAreaInsets();
  const [tab, setTab] = useState<Tab>("PENDING");
  const [pending, setPending] = useState<PlaceCard[]>([]);
  const [approved, setApproved] = useState<PlaceCard[]>([]);
  const [rejected, setRejected] = useState<PlaceCard[]>([]);
  const [rejectTarget, setRejectTarget] = useState<PlaceCard | null>(null);
  const [customReason, setCustomReason] = useState("");
  const sheetRef = useRef<BottomSheet>(null);

  const load = useCallback(async () => {
    try {
      const list = await getPendingPlaces();
      setPending(list);
    } catch {
      setPending([]);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const data = tab === "PENDING" ? pending : tab === "APPROVED" ? approved : rejected;

  const approve = async (place: PlaceCard) => {
    try {
      await moderatePlace(place.id, true);
      setPending((p) => p.filter((x) => x.id !== place.id));
      setApproved((a) => [...a, { ...place, verified: true }]);
    } catch {
      /* */
    }
  };

  const reject = async (reason: string) => {
    if (!rejectTarget) return;
    try {
      await moderatePlace(rejectTarget.id, false, reason);
      setPending((p) => p.filter((x) => x.id !== rejectTarget.id));
      setRejected((r) => [...r, rejectTarget]);
    } finally {
      setRejectTarget(null);
      sheetRef.current?.close();
    }
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Places</Text>
      <View style={styles.tabs}>
        {(["PENDING", "APPROVED", "REJECTED"] as Tab[]).map((t) => (
          <Pressable key={t} onPress={() => setTab(t)} style={styles.tab}>
            <Text style={[styles.tabLabel, tab === t && styles.tabOn]}>{t}</Text>
            {t === "PENDING" && pending.length > 0 ? (
              <View style={styles.badge}>
                <Text style={styles.badgeText}>{pending.length}</Text>
              </View>
            ) : null}
          </Pressable>
        ))}
      </View>

      <FlashList
        data={data}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(p) => p.id}
        ListEmptyComponent={<Text style={styles.empty}>No {tab.toLowerCase()} places</Text>}
        renderItem={({ item }) => (
          <View style={styles.card}>
            <ScrollView horizontal showsHorizontalScrollIndicator={false}>
              {(item.coverImageUrl ? [item.coverImageUrl] : []).map((url) => (
                <Image key={url} source={{ uri: url }} style={styles.thumb} contentFit="cover" />
              ))}
              {!item.coverImageUrl ? <View style={[styles.thumb, styles.thumbPh]}><Text>📍</Text></View> : null}
            </ScrollView>
            <Text style={[typography.headingS, { fontFamily: "CormorantGaramond_600SemiBold", marginTop: spacing.sm }]}>
              {item.name}
            </Text>
            {item.categoryNames?.[0] ? <Text style={styles.cat}>{item.categoryNames[0]}</Text> : null}
            <Text style={[typography.bodyS, { color: colors.textSecondary }]} numberOfLines={3}>
              {item.shortDescription ?? "No description"}
            </Text>
            <Text style={[typography.labelS, { color: colors.textMuted, marginTop: spacing.sm }]}>
              📍 {item.city} · Submitted {timeAgo(new Date().toISOString())}
            </Text>
            {tab === "PENDING" ? (
              <View style={styles.actions}>
                <Pressable style={[styles.actBtn, { backgroundColor: colors.success }]} onPress={() => approve(item)}>
                  <Text style={styles.actText}>✓ Approve</Text>
                </Pressable>
                <Pressable
                  style={[styles.actBtn, { backgroundColor: colors.danger }]}
                  onPress={() => {
                    setRejectTarget(item);
                    sheetRef.current?.expand();
                  }}
                >
                  <Text style={styles.actText}>✗ Reject</Text>
                </Pressable>
              </View>
            ) : null}
            {tab === "APPROVED" ? <Text style={{ color: colors.success, marginTop: spacing.sm }}>✓ Verified</Text> : null}
          </View>
        )}
      />

      <BottomSheet ref={sheetRef} index={-1} snapPoints={["45%"]} enablePanDownToClose>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Reason for rejection</Text>
          {REJECT_REASONS.map((r) => (
            <Pressable key={r} style={styles.reasonChip} onPress={() => (r.includes("Custom") ? null : reject(r))}>
              <Text style={typography.labelM}>{r}</Text>
            </Pressable>
          ))}
          <Input label="Custom reason" value={customReason} onChangeText={setCustomReason} />
          <Button label="Submit Rejection" onPress={() => reject(customReason || "Other")} style={{ marginTop: spacing.lg }} />
        </BottomSheetScrollView>
      </BottomSheet>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  tabs: { flexDirection: "row", paddingHorizontal: spacing.lg, marginTop: spacing.md, gap: spacing.lg },
  tab: { flexDirection: "row", alignItems: "center" },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabOn: { color: colors.primary, fontWeight: "600" },
  badge: { marginLeft: 4, backgroundColor: colors.danger, borderRadius: 10, paddingHorizontal: 6, minWidth: 18, alignItems: "center" },
  badgeText: { ...typography.labelS, color: colors.textInverse, fontSize: 10 },
  card: { backgroundColor: colors.surface, borderRadius: radii.lg, padding: spacing.lg, marginBottom: spacing.md, ...shadows.cardShadow },
  thumb: { width: 80, height: 80, borderRadius: radii.sm, marginRight: spacing.sm },
  thumbPh: { backgroundColor: colors.surfaceAlt, alignItems: "center", justifyContent: "center" },
  cat: { ...typography.labelS, color: colors.accent, marginTop: 2 },
  actions: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.lg },
  actBtn: { flex: 1, padding: spacing.md, borderRadius: radii.md, alignItems: "center" },
  actText: { ...typography.labelM, color: colors.textInverse, fontWeight: "600" },
  empty: { textAlign: "center", color: colors.textMuted, marginTop: spacing.xxxl },
  reasonChip: { padding: spacing.md, borderWidth: 1, borderColor: colors.border, borderRadius: radii.pill, marginTop: spacing.sm },
});
