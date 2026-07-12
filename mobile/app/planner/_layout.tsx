import { useEffect, useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import { Stack, router } from "expo-router";
import { Button, Screen, ScreenHeader } from "../../src/components/ui";
import { getSubscriptionDetail, type SubscriptionDetail } from "../../src/lib/api/users";
import { isPremiumUser } from "../../src/lib/premium";
import { PREMIUM_PRICE } from "../../src/constants/subscription";
import { useAuth } from "../../src/store/auth";
import { colors, spacing, typography } from "../../src/theme";

export default function PlannerLayout() {
  const user = useAuth((s) => s.user);
  const [detail, setDetail] = useState<SubscriptionDetail | null>(null);
  const [ready, setReady] = useState(false);
  const premium = isPremiumUser(user, detail);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const res = await getSubscriptionDetail();
        if (!cancelled && res.data) setDetail(res.data);
      } catch {
        /* fall back to user fields */
      } finally {
        if (!cancelled) setReady(true);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [user?.id]);

  if (!ready) {
    return (
      <View style={styles.boot}>
        <Text style={typography.bodyM}>Checking Premium access…</Text>
      </View>
    );
  }

  if (!premium) {
    return (
      <Screen padded>
        <ScreenHeader title="AI Planner" onBack={() => router.back()} />
        <Text style={styles.lockTitle}>AI Planner is Premium</Text>
        <Text style={styles.lockSub}>
          Free members can create manual trips (up to 3). Upgrade for natural-language planning with AI-assisted intent.
        </Text>
        <Button
          label={`Go Premium — ₹${PREMIUM_PRICE}/mo`}
          onPress={() => router.push("/subscription" as never)}
          style={{ marginTop: spacing.xl }}
        />
        <Button
          label="Create a manual trip"
          variant="ghost"
          onPress={() => router.push("/trips/create?mode=manual" as never)}
          style={{ marginTop: spacing.sm }}
        />
      </Screen>
    );
  }

  return (
    <Stack
      screenOptions={{
        headerShown: false,
        contentStyle: { backgroundColor: colors.bg },
      }}
    />
  );
}

const styles = StyleSheet.create({
  boot: { flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: colors.bg },
  lockTitle: { ...typography.headingL, color: colors.textPrimary, marginTop: spacing.xl },
  lockSub: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.sm },
});
