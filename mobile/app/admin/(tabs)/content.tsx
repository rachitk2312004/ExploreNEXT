import { useCallback, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import {
  approveReview,
  getModerationQueue,
  getReportsQueue,
  rejectReview,
  removePost,
  type ContentReport,
  type VerifiedReview,
} from "../../../src/lib/api/social";
import { timeAgo } from "../../../src/lib/format";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

type Tab = "PENDING" | "APPROVED" | "REJECTED" | "FLAGGED";

export default function ReviewModerationScreen() {
  const insets = useSafeAreaInsets();
  const [tab, setTab] = useState<Tab>("PENDING");
  const [reviews, setReviews] = useState<VerifiedReview[]>([]);
  const [reports, setReports] = useState<ContentReport[]>([]);
  const [approved, setApproved] = useState<VerifiedReview[]>([]);
  const [rejected, setRejected] = useState<VerifiedReview[]>([]);

  const load = useCallback(async () => {
    try {
      const [q, r] = await Promise.all([getModerationQueue(), getReportsQueue()]);
      setReviews(q);
      setReports(r);
    } catch {
      setReviews([]);
      setReports([]);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const data =
    tab === "FLAGGED"
      ? reports
      : tab === "PENDING"
        ? reviews
        : tab === "APPROVED"
          ? approved
          : rejected;

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <Text style={styles.title}>Content</Text>
      <View style={styles.tabs}>
        {(["PENDING", "APPROVED", "REJECTED", "FLAGGED"] as Tab[]).map((t) => (
          <Pressable key={t} onPress={() => setTab(t)} style={styles.tab}>
            <Text style={[styles.tabLabel, tab === t && styles.tabOn]}>{t}</Text>
          </Pressable>
        ))}
      </View>

      <FlashList
        data={data as unknown[]}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(item, i) => ("id" in (item as object) ? (item as { id: string }).id : String(i))}
        renderItem={({ item }) => {
          if (tab === "FLAGGED") {
            const r = item as ContentReport;
            return (
              <View style={styles.card}>
                <Text style={typography.bodyM}>Reported {r.entityType}</Text>
                <Text style={[typography.labelS, { color: colors.textMuted }]}>{r.reason}</Text>
                <View style={[styles.warn, { marginTop: spacing.sm }]}>
                  <Text style={{ color: colors.warning }}>Flagged content</Text>
                </View>
                <Pressable
                  style={[styles.act, { backgroundColor: colors.danger, marginTop: spacing.md }]}
                  onPress={() => removePost(r.entityId).then(() => load())}
                >
                  <Text style={styles.actText}>Remove post</Text>
                </Pressable>
              </View>
            );
          }
          const rev = item as VerifiedReview;
          return (
            <View style={styles.card}>
              <Text style={typography.bodyM}>
                {rev.authorName ?? "Traveler"}
                {rev.verifiedTraveler ? (
                  <Text style={{ color: colors.success }}> · Verified Trip</Text>
                ) : null}
              </Text>
              {rev.placeName ? (
                <Text style={{ color: colors.accent, ...typography.labelS }}>📍 {rev.placeName}</Text>
              ) : null}
              <Text style={{ marginTop: spacing.sm }}>{"⭐".repeat(Math.min(5, rev.rating))}</Text>
              <Text style={[typography.bodyM, { marginTop: spacing.sm }]} numberOfLines={4}>
                {rev.body ?? rev.title}
              </Text>
              <Text style={[typography.labelS, { color: colors.textMuted }]}>
                {rev.createdAt ? timeAgo(rev.createdAt) : ""}
              </Text>
              {tab === "PENDING" ? (
                <View style={styles.actions}>
                  <Pressable
                    style={[styles.act, { backgroundColor: colors.success }]}
                    onPress={() => {
                      approveReview(rev.id).then(() => {
                        setReviews((r) => r.filter((x) => x.id !== rev.id));
                        setApproved((a) => [...a, rev]);
                      });
                    }}
                  >
                    <Text style={styles.actText}>✓ Approve</Text>
                  </Pressable>
                  <Pressable
                    style={[styles.act, { backgroundColor: colors.danger }]}
                    onPress={() => {
                      rejectReview(rev.id, "Policy").then(() => {
                        setReviews((r) => r.filter((x) => x.id !== rev.id));
                        setRejected((r) => [...r, rev]);
                      });
                    }}
                  >
                    <Text style={styles.actText}>✗ Reject</Text>
                  </Pressable>
                </View>
              ) : null}
              {tab === "REJECTED" && rev.rejectionReason ? (
                <Text style={{ color: colors.danger, marginTop: spacing.sm }}>{rev.rejectionReason}</Text>
              ) : null}
            </View>
          );
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  tabs: { flexDirection: "row", flexWrap: "wrap", paddingHorizontal: spacing.lg, marginTop: spacing.md, gap: spacing.md },
  tab: {},
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabOn: { color: colors.primary, fontWeight: "600" },
  card: { backgroundColor: colors.surface, borderRadius: radii.lg, padding: spacing.lg, marginBottom: spacing.md, ...shadows.cardShadow },
  actions: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.lg },
  act: { flex: 1, padding: spacing.md, borderRadius: radii.md, alignItems: "center" },
  actText: { ...typography.labelM, color: colors.textInverse },
  warn: { padding: spacing.sm, backgroundColor: colors.warning + "22", borderRadius: radii.sm },
});
