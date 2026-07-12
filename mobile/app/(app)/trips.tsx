import { useCallback, useState } from "react";
import { Pressable, RefreshControl, ScrollView, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import { useFocusEffect } from "expo-router";
import { CompassLogo } from "../../src/components/icons/CompassLogo";
import { TripCard } from "../../src/components/trips/TripCard";
import { Button, EmptyState } from "../../src/components/ui";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { useAuth } from "../../src/store/auth";
import { listTripHistory, listTrips, type TripSummary } from "../../src/lib/api/trips";
import { isPremiumUser } from "../../src/lib/premium";
import { FREE_SAVED_TRIPS_LIMIT } from "../../src/constants/subscription";
import { colors, spacing, typography } from "../../src/theme";

type Tab = "upcoming" | "past" | "drafts";

export default function TripsHomeScreen() {
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const premium = isPremiumUser(user);
  const [tab, setTab] = useState<Tab>("upcoming");
  const [upcoming, setUpcoming] = useState<TripSummary[]>([]);
  const [past, setPast] = useState<TripSummary[]>([]);
  const [drafts, setDrafts] = useState<TripSummary[]>([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    if (!user) return;
    setLoading(true);
    try {
      const [active, history] = await Promise.all([listTrips(), listTripHistory()]);
      setUpcoming(active.filter((t) => t.status !== "DRAFT" && t.status !== "COMPLETED" && t.status !== "CANCELLED"));
      setDrafts(active.filter((t) => t.status === "DRAFT"));
      setPast(history.length ? history : active.filter((t) => t.status === "COMPLETED" || t.status === "CANCELLED"));
    } finally {
      setLoading(false);
    }
  }, [user]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load])
  );

  const data = tab === "upcoming" ? upcoming : tab === "past" ? past : drafts;
  const hasAny = upcoming.length + past.length + drafts.length > 0;
  const tripCount = upcoming.length + drafts.length + past.length;

  const openCreate = () => {
    if (!premium && tripCount >= FREE_SAVED_TRIPS_LIMIT) {
      router.push("/subscription" as never);
      return;
    }
    router.push("/trips/create?mode=manual" as never);
  };

  if (!user) {
    return (
      <View style={[styles.root, { paddingTop: insets.top }]}>
        <EmptyState
          title="Sign in to plan trips"
          subtitle="Smart itineraries in minutes"
          icon="map-outline"
          actionLabel="Sign in"
          onAction={() => router.push("/(auth)/login")}
        />
      </View>
    );
  }

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Text style={styles.title}>My Trips</Text>
        <AnimatedPressable onPress={openCreate} scaleTo={0.92}>
          <Ionicons name="add-circle" size={36} color={colors.accent} />
        </AnimatedPressable>
      </View>
      {!premium ? (
        <Text style={styles.limitHint}>
          Free plan: {Math.min(tripCount, FREE_SAVED_TRIPS_LIMIT)}/{FREE_SAVED_TRIPS_LIMIT} trips
        </Text>
      ) : null}

      {!hasAny && !loading ? (
        <ScrollView contentContainerStyle={styles.emptyWrap}>
          <CompassLogo size={72} color={colors.accent} />
          <Text style={styles.emptyTitle}>Plan your first adventure</Text>
          <Text style={styles.emptySub}>Manual trips on Free · AI Planner on Premium</Text>
          <View style={{ width: "100%", marginTop: spacing.xxl }}>
            <Button label="Create a Trip +" onPress={openCreate} />
          </View>
        </ScrollView>
      ) : (
        <>
          <View style={styles.tabs}>
            {(["upcoming", "past", "drafts"] as Tab[]).map((t) => (
              <Pressable key={t} onPress={() => setTab(t)} style={styles.tab}>
                <Text style={[styles.tabLabel, tab === t && styles.tabLabelOn]}>
                  {t.charAt(0).toUpperCase() + t.slice(1)}
                </Text>
                {tab === t ? <View style={styles.tabLine} /> : null}
              </Pressable>
            ))}
          </View>
          <FlashList
            data={data}
            refreshControl={<RefreshControl refreshing={loading} onRefresh={load} tintColor={colors.accent} />}
            contentContainerStyle={{ padding: spacing.lg, paddingBottom: spacing.giant }}
            keyExtractor={(t) => t.id}
            renderItem={({ item }) => (
              <TripCard trip={item} onPress={() => router.push(`/trips/${item.id}` as never)} />
            )}
            ListEmptyComponent={
              <Text style={styles.noTab}>No {tab} trips</Text>
            }
          />
        </>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  limitHint: {
    ...typography.bodyS,
    color: colors.textMuted,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.sm,
  },
  header: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.md,
  },
  title: { ...typography.displayM, color: colors.textPrimary },
  tabs: {
    flexDirection: "row",
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
    marginHorizontal: spacing.lg,
  },
  tab: { flex: 1, alignItems: "center", paddingVertical: spacing.md },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabLabelOn: { color: colors.primary },
  tabLine: { position: "absolute", bottom: 0, height: 2, width: "70%", backgroundColor: colors.accent },
  emptyWrap: { flexGrow: 1, alignItems: "center", justifyContent: "center", padding: spacing.xxl },
  emptyTitle: { ...typography.headingL, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary, marginTop: spacing.xl },
  emptySub: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.sm, textAlign: "center" },
  noTab: { ...typography.bodyM, color: colors.textMuted, textAlign: "center", marginTop: spacing.xxxl },
});
