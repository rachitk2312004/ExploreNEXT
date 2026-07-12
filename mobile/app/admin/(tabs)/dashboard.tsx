import { useCallback, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AdminKpiCard, BookingDonut, DualLineChart, PeriodChips } from "../../../src/components/admin/AdminCharts";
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

  const today = formatDateShort(new Date().toISOString());
  const hasMetrics = Object.keys(metrics).length > 0;

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.lg, paddingBottom: spacing.giant }}
    >
      <Text style={styles.title}>Admin Panel</Text>
      <Text style={[typography.labelS, { color: colors.textSecondary }]}>{today}</Text>
      <PeriodChips period={period} onChange={setPeriod} />

      <View style={styles.kpiGrid}>
        <AdminKpiCard emoji="👥" label="Total Users" value={hasMetrics && metrics.totalUsers != null ? String(metrics.totalUsers) : "—"} />
        <AdminKpiCard emoji="💳" label="Subscriptions" value={hasMetrics && metrics.activeSubscriptions != null ? String(metrics.activeSubscriptions) : "—"} />
        <AdminKpiCard emoji="🗺️" label="Trips Planned" value={hasMetrics && metrics.tripsPlanned != null ? String(metrics.tripsPlanned) : "—"} />
        <AdminKpiCard emoji="💰" label="Revenue" value={hasMetrics && metrics.totalRevenue != null ? formatInr(Number(metrics.totalRevenue)) : "—"} />
      </View>

      <View style={{ paddingHorizontal: spacing.lg }}>
        <DualLineChart labels={[]} revenue={[]} users={[]} />
        <BookingDonut segments={[]} />

        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.xl }}>
          {[
            { label: "Places", route: "/admin/(tabs)/places", bg: colors.warning },
            { label: "Reviews", route: "/admin/(tabs)/content", bg: colors.accent },
            { label: "Partners", route: "/admin/(tabs)/partners", bg: colors.primary },
          ].map((c) => (
            <Pressable
              key={c.label}
              style={[styles.pendingCard, { backgroundColor: c.bg }]}
              onPress={() => router.push(c.route as never)}
            >
              <Text style={[typography.labelS, { color: colors.textInverse }]}>{c.label}</Text>
            </Pressable>
          ))}
        </ScrollView>

        <Pressable onPress={() => router.push("/admin/messages" as never)} style={{ marginTop: spacing.lg }}>
          <Text style={{ color: colors.accent, ...typography.labelM }}>Open admin messages →</Text>
        </Pressable>

        <Text style={[typography.headingS, { marginTop: spacing.xxl, marginBottom: spacing.md }]}>Recent activity</Text>
        <Text style={[typography.bodyS, { color: colors.textMuted }]}>Activity feed unavailable.</Text>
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
});
