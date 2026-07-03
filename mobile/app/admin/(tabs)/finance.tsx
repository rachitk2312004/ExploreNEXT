import { ScrollView, StyleSheet, Text, View } from "react-native";
import { useQuery } from "@tanstack/react-query";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AdminKpiCard } from "../../../src/components/admin/AdminCharts";
import { getAdminFinanceDashboard } from "../../../src/lib/api/finance";
import { formatInr } from "../../../src/lib/trips/format";
import { colors, spacing, typography } from "../../../src/theme";

export default function AdminFinanceScreen() {
  const insets = useSafeAreaInsets();

  const { data, isLoading } = useQuery({
    queryKey: ["admin-finance"],
    queryFn: async () => {
      const res = await getAdminFinanceDashboard();
      return res.data;
    },
  });

  const metrics = data ?? {};

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{ paddingTop: insets.top + spacing.lg, paddingBottom: spacing.giant }}
    >
      <Text style={styles.title}>Finance</Text>
      {isLoading ? (
        <Text style={styles.muted}>Loading dashboard...</Text>
      ) : (
        <View style={styles.grid}>
          <AdminKpiCard
            emoji="💰"
            label="Gross revenue"
            value={formatInr(Number(metrics.grossRevenue ?? metrics.totalRevenue ?? 0))}
            trend="—"
          />
          <AdminKpiCard
            emoji="📊"
            label="Net revenue"
            value={formatInr(Number(metrics.netRevenue ?? 0))}
            trend="—"
          />
          <AdminKpiCard
            emoji="🧾"
            label="Invoices"
            value={String(metrics.invoiceCount ?? metrics.totalInvoices ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="💳"
            label="Payments"
            value={String(metrics.paymentCount ?? metrics.totalPayments ?? 0)}
            trend="—"
          />
          <AdminKpiCard
            emoji="🏦"
            label="Payouts"
            value={formatInr(Number(metrics.payoutVolume ?? metrics.totalPayouts ?? 0))}
            trend="—"
          />
          <AdminKpiCard
            emoji="📈"
            label="Commission"
            value={formatInr(Number(metrics.commissionEarned ?? 0))}
            trend="—"
          />
        </View>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: {
    ...typography.headingL,
    paddingHorizontal: spacing.lg,
    fontFamily: "CormorantGaramond_600SemiBold",
  },
  muted: { ...typography.bodyM, color: colors.textSecondary, padding: spacing.lg },
  grid: {
    flexDirection: "row",
    flexWrap: "wrap",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    marginTop: spacing.lg,
  },
});
