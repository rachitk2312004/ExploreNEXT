import { useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { getMyInvoices, getMyPayments, getMyRefunds } from "../../src/lib/api/finance";
import { formatInr } from "../../src/lib/trips/format";
import { Card, EmptyState, ScreenHeader, Skeleton } from "../../src/components/ui";
import { colors, radii, spacing, typography } from "../../src/theme";

type FinanceTab = "payments" | "invoices" | "refunds";

export default function ProfileFinanceScreen() {
  const [tab, setTab] = useState<FinanceTab>("payments");

  const paymentsQuery = useQuery({
    queryKey: ["my-payments"],
    queryFn: async () => {
      const res = await getMyPayments();
      return res.data.content ?? [];
    },
    enabled: tab === "payments",
  });

  const invoicesQuery = useQuery({
    queryKey: ["my-invoices"],
    queryFn: async () => {
      const res = await getMyInvoices();
      return res.data.content ?? [];
    },
    enabled: tab === "invoices",
  });

  const refundsQuery = useQuery({
    queryKey: ["my-refunds"],
    queryFn: async () => {
      const res = await getMyRefunds();
      return res.data.content ?? [];
    },
    enabled: tab === "refunds",
  });

  const loading =
    tab === "payments"
      ? paymentsQuery.isLoading
      : tab === "invoices"
        ? invoicesQuery.isLoading
        : refundsQuery.isLoading;
  const payments = paymentsQuery.data ?? [];
  const invoices = invoicesQuery.data ?? [];
  const refunds = refundsQuery.data ?? [];

  return (
    <View style={styles.root}>
      <ScreenHeader title="Payments & Invoices" onBack={() => router.back()} />
      <View style={styles.tabs}>
        {(["payments", "invoices", "refunds"] as const).map((t) => (
          <Pressable
            key={t}
            onPress={() => setTab(t)}
            style={[styles.tab, tab === t && styles.tabActive]}
          >
            <Text style={[styles.tabLabel, tab === t && styles.tabLabelActive]}>
              {t === "payments" ? "Payments" : t === "invoices" ? "Invoices" : "Refunds"}
            </Text>
          </Pressable>
        ))}
      </View>
      {loading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={72} />
          <Skeleton width="100%" height={72} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.scroll}>
          {tab === "payments" ? (
            payments.length === 0 ? (
              <EmptyState title="No payments" subtitle="Payments for bookings appear here" icon="card-outline" />
            ) : (
              payments.map((p) => (
                <Card key={p.id} style={styles.row}>
                  <Text style={styles.amount}>{formatInr(p.amount)}</Text>
                  <Text style={styles.meta}>
                    {p.status} · {p.provider} · {new Date(p.createdAt).toLocaleDateString()}
                  </Text>
                </Card>
              ))
            )
          ) : tab === "invoices" ? (
            invoices.length === 0 ? (
              <EmptyState title="No invoices" subtitle="GST invoices for completed bookings" icon="receipt-outline" />
            ) : (
              invoices.map((inv) => (
                <Card key={inv.id} style={styles.row}>
                  <Text style={styles.amount}>{formatInr(inv.totalAmount)}</Text>
                  <Text style={styles.meta}>
                    #{inv.invoiceNumber} · GST {inv.gstPercent}% ·{" "}
                    {new Date(inv.issuedAt).toLocaleDateString()}
                  </Text>
                </Card>
              ))
            )
          ) : refunds.length === 0 ? (
            <EmptyState title="No refunds" subtitle="Refund requests for cancelled bookings appear here" icon="return-down-back-outline" />
          ) : (
            refunds.map((r) => (
              <Card key={r.id} style={styles.row}>
                <Text style={styles.amount}>{formatInr(r.amount)}</Text>
                <Text style={styles.meta}>
                  {r.status} · {new Date(r.createdAt).toLocaleDateString()}
                  {r.reason ? ` · ${r.reason}` : ""}
                </Text>
              </Card>
            ))
          )}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  tabs: {
    flexDirection: "row",
    marginHorizontal: spacing.lg,
    marginBottom: spacing.md,
    backgroundColor: colors.surfaceAlt,
    borderRadius: radii.pill,
    padding: 4,
  },
  tab: { flex: 1, paddingVertical: spacing.sm, alignItems: "center", borderRadius: radii.pill },
  tabActive: { backgroundColor: colors.surface },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabLabelActive: { color: colors.primary },
  pad: { padding: spacing.lg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.giant },
  row: { marginBottom: spacing.md },
  amount: { ...typography.headingS, color: colors.textPrimary },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
});
