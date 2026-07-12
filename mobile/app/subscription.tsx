import { useCallback, useState } from "react";
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from "react-native";
import { router, useFocusEffect } from "expo-router";
import Toast from "react-native-toast-message";
import { Ionicons } from "@expo/vector-icons";
import { Button, Card, Screen, ScreenHeader } from "../src/components/ui";
import {
  cancelSubscription,
  getSubscriptionDetail,
  type SubscriptionDetail,
} from "../src/lib/api/users";
import { getApiErrorMessage } from "../src/lib/api/errors";
import { refreshAuthSession } from "../src/lib/api/refresh";
import { payForPremiumSubscription } from "../src/lib/pay-subscription";
import { isPremiumUser } from "../src/lib/premium";
import { FREE_FEATURES, PREMIUM_FEATURES, PREMIUM_PRICE } from "../src/constants/subscription";
import { useAuth } from "../src/store/auth";
import { colors, radii, spacing, typography } from "../src/theme";

function formatDate(iso?: string) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, {
      year: "numeric",
      month: "short",
      day: "numeric",
    });
  } catch {
    return "—";
  }
}

function statusLabel(detail: SubscriptionDetail | null, premium: boolean): string {
  if (!detail) return premium ? "Premium active" : "Free";
  switch (detail.status) {
    case "ACTIVE":
      return "Premium active";
    case "CANCEL_AT_PERIOD_END":
      return "Cancellation scheduled";
    case "PENDING":
      return "Payment processing";
    case "PAST_DUE":
      return "Payment issue";
    case "CANCELLED":
    case "EXPIRED":
      return "Subscription ended";
    default:
      return premium ? "Premium active" : "Free";
  }
}

export default function SubscriptionScreen() {
  const user = useAuth((s) => s.user);
  const setUser = useAuth((s) => s.setUser);
  const [detail, setDetail] = useState<SubscriptionDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [cancelling, setCancelling] = useState(false);

  const premium = isPremiumUser(user, detail);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await getSubscriptionDetail();
      if (res.data) setDetail(res.data);
    } catch {
      /* detail optional — fall back to user fields */
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const upgrade = async () => {
    if (busy) return;
    setBusy(true);
    try {
      const refreshed = await payForPremiumSubscription();
      setUser(refreshed);
      Toast.show({ type: "success", text1: "Welcome to Premium!" });
      await load();
    } catch (e) {
      const msg = getApiErrorMessage(e, "Payment failed");
      if (!msg.toLowerCase().includes("cancel")) {
        Toast.show({ type: "error", text1: msg });
      }
    } finally {
      setBusy(false);
    }
  };

  const cancel = async () => {
    if (cancelling) return;
    setCancelling(true);
    try {
      const res = await cancelSubscription();
      if (res.data) setUser(res.data);
      const refreshed = await refreshAuthSession();
      if (refreshed) setUser(refreshed);
      Toast.show({
        type: "success",
        text1: "Cancellation scheduled",
        text2: "Premium stays active until period end",
      });
      await load();
    } catch (e) {
      Toast.show({
        type: "error",
        text1: getApiErrorMessage(e, "Could not cancel subscription"),
      });
    } finally {
      setCancelling(false);
    }
  };

  return (
    <Screen scroll padded>
      <ScreenHeader title="Subscription" onBack={() => router.back()} />

      {loading ? (
        <ActivityIndicator color={colors.accent} style={{ marginTop: spacing.xxl }} />
      ) : (
        <>
          <Card style={styles.planCard}>
            <Text style={styles.eyebrow}>Current plan</Text>
            <Text style={styles.planName}>
              {premium ? "ExploreNEXT Premium" : "Free"}
            </Text>
            <Text style={[styles.status, premium && { color: colors.success }]}>
              {statusLabel(detail, premium)}
            </Text>
            <Text style={styles.price}>
              {premium ? `₹${PREMIUM_PRICE}/month` : "₹0"}
            </Text>
            {premium && detail?.currentPeriodEnd ? (
              <Text style={styles.meta}>
                Period ends: {formatDate(detail.currentPeriodEnd)}
                {detail.cancelAtPeriodEnd ? " · Access until period end" : ""}
              </Text>
            ) : null}

            {!premium ? (
              <Button
                label={busy ? "Processing…" : `Go Premium — ₹${PREMIUM_PRICE}/mo`}
                onPress={upgrade}
                disabled={busy}
                style={{ marginTop: spacing.lg }}
              />
            ) : detail?.cancelAtPeriodEnd !== true && detail?.razorpaySubscriptionId ? (
              <Button
                label={cancelling ? "Cancelling…" : "Cancel at period end"}
                variant="ghost"
                onPress={cancel}
                disabled={cancelling}
                style={{ marginTop: spacing.lg }}
              />
            ) : null}
          </Card>

          <Text style={styles.sectionTitle}>Free includes</Text>
          {FREE_FEATURES.map((f) => (
            <View key={f.text} style={styles.row}>
              <Ionicons
                name={f.included ? "checkmark-circle" : "close-circle"}
                size={18}
                color={f.included ? colors.success : colors.textMuted}
              />
              <Text style={styles.rowText}>{f.text}</Text>
            </View>
          ))}

          <Text style={[styles.sectionTitle, { marginTop: spacing.xl }]}>
            Premium — ₹{PREMIUM_PRICE}/month
          </Text>
          {PREMIUM_FEATURES.map((f) => (
            <View key={f} style={styles.row}>
              <Ionicons name="checkmark-circle" size={18} color={colors.accent} />
              <Text style={styles.rowText}>{f}</Text>
            </View>
          ))}

          {!premium ? (
            <Pressable onPress={upgrade} disabled={busy} style={styles.footerCta}>
              <Text style={styles.footerCtaText}>
                {busy ? "Opening Razorpay…" : `Upgrade — ₹${PREMIUM_PRICE}/mo`}
              </Text>
            </Pressable>
          ) : null}
        </>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  planCard: { marginTop: spacing.md },
  eyebrow: { ...typography.labelS, color: colors.textSecondary, textTransform: "uppercase" },
  planName: { ...typography.headingL, color: colors.textPrimary, marginTop: spacing.xs },
  status: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  price: { ...typography.monoM, color: colors.accent, marginTop: spacing.sm },
  meta: { ...typography.bodyS, color: colors.textMuted, marginTop: spacing.sm },
  sectionTitle: {
    ...typography.headingS,
    color: colors.textPrimary,
    marginTop: spacing.xxl,
    marginBottom: spacing.md,
  },
  row: { flexDirection: "row", alignItems: "center", gap: spacing.sm, marginBottom: spacing.sm },
  rowText: { ...typography.bodyM, color: colors.textPrimary, flex: 1 },
  footerCta: {
    marginTop: spacing.xxl,
    marginBottom: spacing.giant,
    backgroundColor: colors.accent,
    borderRadius: radii.md,
    paddingVertical: spacing.md,
    alignItems: "center",
  },
  footerCtaText: { ...typography.labelM, color: colors.textInverse },
});
