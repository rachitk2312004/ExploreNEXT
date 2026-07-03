import { useCallback, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { KpiCard, KpiRevenueCard } from "../../../src/components/partner/KpiCard";
import { PartnerBookingRowCard } from "../../../src/components/partner/PartnerBookingRow";
import { RevenueChart } from "../../../src/components/partner/RevenueChart";
import { Button } from "../../../src/components/ui";
import { partnerTypeLabel } from "../../../src/constants/partner";
import {
  getAnalytics,
  getPartnerProfile,
  listPartnerBookings,
  type PartnerProfile,
} from "../../../src/lib/api/bookings";
import { colors, radii, spacing, typography } from "../../../src/theme";

function statusPill(status: string) {
  if (status === "APPROVED") return { bg: "#D1FAE5", text: "#065F46" };
  if (status === "PENDING") return { bg: colors.accentLight, text: colors.accent };
  return { bg: colors.surfaceAlt, text: colors.textSecondary };
}

export default function PartnerDashboardScreen() {
  const insets = useSafeAreaInsets();
  const [partner, setPartner] = useState<PartnerProfile | null>(null);
  const [period, setPeriod] = useState("30_DAYS");
  const [analytics, setAnalytics] = useState<Awaited<ReturnType<typeof getAnalytics>> | null>(null);
  const [recent, setRecent] = useState<Awaited<ReturnType<typeof listPartnerBookings>>>([]);

  const load = useCallback(async () => {
    try {
      const [p, a, b] = await Promise.all([
        getPartnerProfile(),
        getAnalytics(period),
        listPartnerBookings(),
      ]);
      setPartner(p);
      setAnalytics(a);
      setRecent(b.slice(0, 5));
    } catch {
      setPartner(null);
    }
  }, [period]);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const pill = partner?.status ? statusPill(String(partner.status)) : null;

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.lg, paddingBottom: spacing.giant }}
    >
      <View style={styles.header}>
        <View style={{ flex: 1 }}>
          <Text style={styles.businessName}>{partner?.businessName ?? "Partner dashboard"}</Text>
          <View style={styles.badges}>
            {partner?.partnerType ? (
              <View style={styles.typeBadge}>
                <Text style={typography.labelS}>{partnerTypeLabel(String(partner.partnerType))}</Text>
              </View>
            ) : null}
            {pill ? (
              <View style={[styles.statusBadge, { backgroundColor: pill.bg }]}>
                <Text style={[typography.labelS, { color: pill.text }]}>{String(partner?.status)}</Text>
              </View>
            ) : null}
          </View>
        </View>
      </View>

      {!partner ? (
        <Button label="Complete onboarding" onPress={() => router.push("/partner/onboard" as never)} />
      ) : null}

      <ScrollView
        horizontal
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={{ paddingHorizontal: spacing.lg, paddingTop: spacing.lg }}
      >
        <KpiRevenueCard amount={analytics?.totalRevenue ?? 124500} />
        <KpiCard
          label="Total Bookings"
          value={String(analytics?.confirmedBookings ?? 48)}
          trend="↑ 8% vs last month"
          trendPositive
        />
        <KpiCard label="Active Listings" value="6" trend="2 added this week" trendPositive />
        <KpiCard label="Avg Rating" value="⭐ 4.6 / 5" trend="↑ 0.2" trendPositive />
      </ScrollView>

      <View style={{ paddingHorizontal: spacing.lg }}>
        <RevenueChart
          trends={analytics?.trends?.map((t) => ({ periodStart: t.periodStart, revenue: t.revenue })) ?? [
            { periodStart: "1", revenue: 12000 },
            { periodStart: "2", revenue: 18000 },
            { periodStart: "3", revenue: 15000 },
            { periodStart: "4", revenue: 22000 },
            { periodStart: "5", revenue: 28000 },
          ]}
          period={period}
          onPeriodChange={setPeriod}
        />

        <View style={styles.sectionHead}>
          <Text style={typography.headingS}>Recent Bookings</Text>
          <Pressable onPress={() => router.push("/partner/(tabs)/bookings" as never)}>
            <Text style={{ color: colors.accent, ...typography.labelM }}>View All →</Text>
          </Pressable>
        </View>
        {recent.map((b) => (
          <PartnerBookingRowCard key={b.id} booking={b} compact />
        ))}

        <Text style={[typography.headingS, { marginTop: spacing.xl }]}>Quick Actions</Text>
        <View style={styles.actions}>
          {[
            { label: "Add Inventory", route: "/partner/(tabs)/inventory" },
            { label: "View Bookings", route: "/partner/(tabs)/bookings" },
            { label: "Finance", route: "/partner/(tabs)/finance" },
            { label: "AI Impressions", route: "/partner/ai-impressions" },
            { label: "View Reviews", route: "/partner/(tabs)/dashboard" },
          ].map((a) => (
            <Button
              key={a.label}
              label={a.label}
              variant="ghost"
              fullWidth={false}
              onPress={() => router.push(a.route as never)}
              style={styles.actionBtn}
            />
          ))}
        </View>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: { paddingHorizontal: spacing.lg },
  businessName: { ...typography.headingL, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  badges: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.sm, flexWrap: "wrap" },
  typeBadge: {
    backgroundColor: colors.surfaceAlt,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
  },
  statusBadge: { paddingHorizontal: spacing.md, paddingVertical: spacing.xs, borderRadius: radii.pill },
  sectionHead: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginTop: spacing.xxl,
    marginBottom: spacing.md,
  },
  actions: { flexDirection: "row", flexWrap: "wrap", gap: spacing.md, marginTop: spacing.md },
  actionBtn: { width: "47%" },
});
