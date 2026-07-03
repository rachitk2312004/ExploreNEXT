import { useState } from "react";
import { Alert, ScrollView, StyleSheet, Text, View } from "react-native";
import { useQuery } from "@tanstack/react-query";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import {
  getPartnerSettlements,
  getPartnerWallet,
  requestPayout,
} from "../../lib/api/finance";
import { formatInr } from "../../lib/trips/format";
import { Button, Card, EmptyState, Skeleton } from "../ui";
import { colors, spacing, typography } from "../../theme";

export function PartnerFinancePanel({ embedded = false }: { embedded?: boolean }) {
  const insets = useSafeAreaInsets();
  const [payoutLoading, setPayoutLoading] = useState(false);

  const walletQuery = useQuery({
    queryKey: ["partner-wallet"],
    queryFn: async () => {
      const res = await getPartnerWallet();
      return res.data;
    },
  });

  const settlementsQuery = useQuery({
    queryKey: ["partner-settlements"],
    queryFn: async () => {
      const res = await getPartnerSettlements();
      return res.data.content ?? [];
    },
  });

  const wallet = walletQuery.data;
  const settlements = settlementsQuery.data ?? [];
  const loading = walletQuery.isLoading || settlementsQuery.isLoading;

  const onPayout = async () => {
    const amount = wallet?.withdrawableBalance ?? 0;
    if (amount <= 0) {
      Alert.alert("No balance", "Nothing available to withdraw right now.");
      return;
    }
    setPayoutLoading(true);
    try {
      await requestPayout(amount);
      Alert.alert("Payout requested", "Your payout request has been submitted.");
      await walletQuery.refetch();
    } catch {
      Alert.alert("Request failed", "Could not request payout. Try again later.");
    } finally {
      setPayoutLoading(false);
    }
  };

  return (
    <ScrollView
      style={styles.root}
      contentContainerStyle={{
        paddingTop: embedded ? insets.top + spacing.lg : spacing.lg,
        paddingBottom: insets.bottom + spacing.giant,
        paddingHorizontal: spacing.lg,
      }}
    >
      {embedded ? <Text style={styles.title}>Finance</Text> : null}
      {loading ? (
        <>
          <Skeleton width="100%" height={120} />
          <Skeleton width="100%" height={80} style={{ marginTop: spacing.md }} />
        </>
      ) : (
        <>
          {wallet ? (
            <Card>
              <Text style={styles.sectionTitle}>Wallet</Text>
              <Text style={styles.balance}>{formatInr(wallet.availableBalance)}</Text>
              <Text style={styles.meta}>Available balance</Text>
              <Text style={styles.line}>Pending: {formatInr(wallet.pendingBalance)}</Text>
              <Text style={styles.line}>Withdrawable: {formatInr(wallet.withdrawableBalance)}</Text>
              <Button
                label="Request payout"
                onPress={() => void onPayout()}
                loading={payoutLoading}
                style={{ marginTop: spacing.lg }}
              />
            </Card>
          ) : (
            <EmptyState title="Wallet unavailable" subtitle="Complete partner onboarding first" />
          )}

          <Text style={[styles.sectionTitle, { marginTop: spacing.xl }]}>Settlements</Text>
          {settlements.length === 0 ? (
            <Text style={styles.meta}>No settlements yet</Text>
          ) : (
            settlements.map((s, i) => (
              <Card key={String(s.id ?? i)} style={{ marginBottom: spacing.sm }}>
                <Text style={styles.line}>
                  {typeof s.amount === "number" ? formatInr(s.amount) : "Settlement"} ·{" "}
                  {String(s.status ?? "PENDING")}
                </Text>
              </Card>
            ))
          )}
        </>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.headingL, marginBottom: spacing.lg },
  sectionTitle: { ...typography.headingS, color: colors.textPrimary, marginBottom: spacing.sm },
  balance: { ...typography.displayM, color: colors.accent },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  line: { ...typography.bodyM, color: colors.textPrimary, marginTop: spacing.xs },
});
