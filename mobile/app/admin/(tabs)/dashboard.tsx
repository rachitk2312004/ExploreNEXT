import { useCallback, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AdminKpiCard, BookingDonut, DualLineChart, PeriodChips } from "../../../src/components/admin/AdminCharts";
import { demoActivityFeed } from "../../../src/lib/admin/demo-data";
import { formatDateShort } from "../../../src/lib/format";
import { getAdminAnalytics } from "../../../src/lib/api/social";
import { formatInr } from "../../../src/lib/trips/format";
import { colors, radii, spacing, typography } from "../../../src/theme";

export default function AdminDashboardScreen() {
  const insets = useSafeAreaInsets();
  const [period, setPeriod] = useState("DAYS_30");
  const [metrics, setMetrics] = useState<Record<string, number>>({});

  const load = useCallback(async () => {
    try {
      const data = await getAdminAnalytics(period);
      setMetrics(data.metrics ?? {});
    } catch {
      setMetrics({});
    }
  }, [period]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const activity = demoActivityFeed();
  const today = formatDateShort(new Date().toISOString());

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.lg, paddingBottom: spacing.giant }}
    >
      <Text style={styles.title}>Admin Panel</Text>
      <Text style={[typography.labelS, { color: colors.textSecondary }]}>{today}</Text>
      <PeriodChips period={period} onChange={setPeriod} />

      <View style={styles.kpiGrid}>
        <AdminKpiCard emoji="👥" label="Total Users" value={String(metrics.totalUsers ?? "12,450")} trend="↑ 12%" trendUp />
        <AdminKpiCard emoji="💳" label="Subscriptions" value={String(metrics.activeSubscriptions ?? "3,240")} trend="↑ 5%" trendUp />
        <AdminKpiCard emoji="🗺️" label="Trips Planned" value={String(metrics.tripsPlanned ?? "8,920")} trend="↑ 12%" trendUp />
        <AdminKpiCard emoji="💰" label="Revenue" value={formatInr(Number(metrics.totalRevenue ?? 972000))} trend="↑ 15%" trendUp />
      </View>

      <View style={{ paddingHorizontal: spacing.lg }}>
        <DualLineChart labels={["W1", "W2", "W3", "W4"]} revenue={[40, 52, 48, 65]} users={[120, 145, 160, 190]} />
        <BookingDonut
          segments={[
            { label: "Hotels", value: 420, color: colors.accent },
            { label: "Vehicles", value: 280, color: colors.primary },
            { label: "Local Stays", value: 190, color: colors.success },
          ]}
        />

        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.xl }}>
          {[
            { label: "Places", count: 12, route: "/admin/(tabs)/places", bg: colors.warning },
            { label: "Reviews", count: 8, route: "/admin/(tabs)/content", bg: colors.accent },
            { label: "Partners", count: 5, route: "/admin/(tabs)/partners", bg: colors.primary },
          ].map((c) => (
            <Pressable
              key={c.label}
              style={[styles.pendingCard, { backgroundColor: c.bg }]}
              onPress={() => router.push(c.route as never)}
            >
              <Text style={[typography.headingL, { color: colors.textInverse }]}>{c.count}</Text>
              <Text style={[typography.labelS, { color: colors.textInverse }]}>{c.label}</Text>
            </Pressable>
          ))}
        </ScrollView>

        <Pressable onPress={() => router.push("/admin/messages" as never)} style={{ marginTop: spacing.lg }}>
          <Text style={{ color: colors.accent, ...typography.labelM }}>Open admin messages →</Text>
        </Pressable>

        <Text style={[typography.headingS, { marginTop: spacing.xxl, marginBottom: spacing.md }]}>Recent activity</Text>
        {activity.map((a) => (
          <View key={a.id} style={styles.activityRow}>
            <View
              style={[
                styles.activityDot,
                {
                  backgroundColor:
                    a.type === "success" ? colors.success : a.type === "warning" ? colors.warning : colors.accent,
                },
              ]}
            />
            <View style={{ flex: 1 }}>
              <Text
                style={[
                  typography.bodyM,
                  a.type === "success" && { color: colors.success },
                  a.type === "warning" && { color: colors.warning },
                ]}
              >
                {a.message}
              </Text>
              <Text style={[typography.labelS, { color: colors.textMuted }]}>{a.time}</Text>
            </View>
          </View>
        ))}
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, paddingHorizontal: spacing.lg, fontFamily: "CormorantGaramond_600SemiBold" },
  kpiGrid: {
    flexDirection: "row",
    flexWrap: "wrap",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    marginTop: spacing.lg,
  },
  pendingCard: {
    width: 120,
    padding: spacing.lg,
    borderRadius: radii.lg,
    marginRight: spacing.md,
  },
  activityRow: { flexDirection: "row", gap: spacing.md, marginBottom: spacing.md },
  activityDot: { width: 10, height: 10, borderRadius: 5, marginTop: 6 },
});
