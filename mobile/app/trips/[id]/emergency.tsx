import { useCallback, useState } from "react";
import {
  ActivityIndicator,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import MapView, { Marker } from "react-native-maps";
import { BlurView } from "expo-blur";
import { router, useLocalSearchParams } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AnimatedPressable } from "../../../src/components/ui/AnimatedPressable";
import { Button } from "../../../src/components/ui/Button";
import { PREMIUM_FEATURES } from "../../../src/constants/subscription";
import { getEmergency, getTrip, type EmergencyLocation, type EmergencyType } from "../../../src/lib/api/trips";
import { useAuth } from "../../../src/store/auth";
import { colors, radii, spacing, typography } from "../../../src/theme";

const CATEGORIES: { type: EmergencyType; label: string; emoji: string; bg: string }[] = [
  { type: "HOSPITAL", label: "Nearest Hospitals", emoji: "🏥", bg: colors.danger },
  { type: "POLICE", label: "Police Stations", emoji: "👮", bg: colors.primary },
  { type: "GARAGE", label: "Garages & Mechanics", emoji: "🔧", bg: colors.warning },
];

const DEFAULT_REGION = {
  latitude: 32.2396,
  longitude: 77.1887,
  latitudeDelta: 0.08,
  longitudeDelta: 0.08,
};

export default function EmergencyScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const isPremium =
    user?.subscriptionType === "PREMIUM" ||
    user?.roles?.some((r) => r === "PREMIUM" || r === "SUBSCRIBED_USER");

  const [region, setRegion] = useState(DEFAULT_REGION);
  const [category, setCategory] = useState<EmergencyType | null>(null);
  const [results, setResults] = useState<EmergencyLocation[]>([]);
  const [loading, setLoading] = useState(false);

  const loadCategory = useCallback(
    async (type: EmergencyType) => {
      if (!id || !isPremium) return;
      setCategory(type);
      setLoading(true);
      try {
        const trip = await getTrip(id);
        if (trip.destinationLat && trip.destinationLng) {
          setRegion({
            latitude: trip.destinationLat,
            longitude: trip.destinationLng,
            latitudeDelta: 0.06,
            longitudeDelta: 0.06,
          });
        }
        const list = await getEmergency(id, type);
        setResults(list);
      } finally {
        setLoading(false);
      }
    },
    [id, isPremium]
  );

  return (
    <View style={styles.root}>
      <MapView
        style={styles.map}
        region={region}
        onRegionChangeComplete={setRegion}
        userInterfaceStyle="dark"
      >
        {results.map((r, i) =>
          r.lat != null && r.lng != null ? (
            <Marker
              key={`${r.name}-${i}`}
              coordinate={{ latitude: r.lat, longitude: r.lng }}
              title={r.name}
              description={`${r.distanceKm.toFixed(1)} km`}
            />
          ) : null
        )}
      </MapView>

      <AnimatedPressable style={[styles.back, { top: insets.top + spacing.sm }]} onPress={() => router.back()}>
        <Ionicons name="chevron-back" size={24} color={colors.textInverse} />
      </AnimatedPressable>

      <View style={[styles.panel, { paddingBottom: insets.bottom + spacing.lg }]}>
        <Text style={styles.title}>Emergency Support</Text>

        {!category ? (
          CATEGORIES.map((c) => (
            <Pressable key={c.type} style={[styles.catBtn, { backgroundColor: c.bg }]} onPress={() => loadCategory(c.type)}>
              <Text style={styles.catEmoji}>{c.emoji}</Text>
              <Text style={styles.catLabel}>{c.label}</Text>
              <Ionicons name="chevron-forward" size={22} color={colors.textInverse} />
            </Pressable>
          ))
        ) : (
          <ScrollView style={{ maxHeight: 280 }}>
            {loading ? (
              <ActivityIndicator color={colors.accent} style={{ marginTop: spacing.xl }} />
            ) : (
              results.map((r, i) => (
                <View key={i} style={styles.result}>
                  <View style={styles.distBadge}>
                    <Text style={typography.labelS}>{r.distanceKm.toFixed(1)} km</Text>
                  </View>
                  <Text style={typography.headingS}>{r.name}</Text>
                  <Text style={typography.bodyS}>{r.locationType}</Text>
                  <View style={styles.resultActions}>
                    {r.phone ? (
                      <Pressable style={styles.callBtn} onPress={() => Linking.openURL(`tel:${r.phone}`)}>
                        <Ionicons name="call" size={18} color={colors.textInverse} />
                        <Text style={styles.actionLabel}>Call</Text>
                      </Pressable>
                    ) : null}
                    {r.lat != null && r.lng != null ? (
                      <Pressable
                        style={styles.dirBtn}
                        onPress={() =>
                          Linking.openURL(`https://maps.google.com/?q=${r.lat},${r.lng}`)
                        }
                      >
                        <Text style={styles.actionLabel}>Directions</Text>
                      </Pressable>
                    ) : null}
                  </View>
                </View>
              ))
            )}
            <Pressable onPress={() => setCategory(null)} style={{ marginTop: spacing.md }}>
              <Text style={{ color: colors.accent, ...typography.labelM }}>← Back to categories</Text>
            </Pressable>
          </ScrollView>
        )}
      </View>

      {!isPremium ? (
        <BlurView intensity={20} tint="dark" style={StyleSheet.absoluteFill}>
          <View style={styles.gate}>
            <Ionicons name="lock-closed" size={64} color={colors.textMuted} />
            <Text style={styles.gateTitle}>Emergency Support</Text>
            <Text style={styles.gateSub}>Available for Premium members only</Text>
            {PREMIUM_FEATURES.slice(0, 3).map((f) => (
              <Text key={f} style={styles.feature}>
                ✓ {f}
              </Text>
            ))}
            <Button
              label="Upgrade to Premium"
              onPress={() => router.push("/profile/onboarding" as never)}
              style={{ marginTop: spacing.xl, width: "100%" }}
            />
          </View>
        </BlurView>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.primary },
  map: { height: "55%", width: "100%" },
  back: {
    position: "absolute",
    left: spacing.lg,
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: "rgba(0,0,0,0.4)",
    alignItems: "center",
    justifyContent: "center",
  },
  panel: {
    flex: 1,
    backgroundColor: colors.surface,
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    marginTop: -spacing.lg,
    padding: spacing.lg,
  },
  title: { ...typography.headingL, color: colors.danger, marginBottom: spacing.lg },
  catBtn: {
    flexDirection: "row",
    alignItems: "center",
    height: 64,
    borderRadius: radii.lg,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.md,
  },
  catEmoji: { fontSize: 24, marginRight: spacing.md },
  catLabel: { ...typography.headingS, color: colors.textInverse, flex: 1 },
  result: {
    padding: spacing.md,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  distBadge: {
    alignSelf: "flex-start",
    backgroundColor: colors.surfaceAlt,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
    borderRadius: radii.pill,
    marginBottom: spacing.xs,
  },
  resultActions: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.sm },
  callBtn: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.xs,
    backgroundColor: colors.success,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.md,
  },
  dirBtn: {
    backgroundColor: colors.primary,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.md,
  },
  actionLabel: { ...typography.labelM, color: colors.textInverse },
  gate: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    padding: spacing.xxl,
  },
  gateTitle: {
    ...typography.headingL,
    fontFamily: "CormorantGaramond_600SemiBold",
    color: colors.textPrimary,
    marginTop: spacing.lg,
  },
  gateSub: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.sm, textAlign: "center" },
  feature: { ...typography.bodyM, color: colors.textPrimary, marginTop: spacing.sm },
});
