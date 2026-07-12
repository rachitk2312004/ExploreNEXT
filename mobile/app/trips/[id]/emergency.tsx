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
import { PREMIUM_FEATURES, PREMIUM_PRICE } from "../../../src/constants/subscription";
import {
  getEmergency,
  getTrip,
  type EmergencyHelpline,
  type EmergencyLocation,
  type EmergencyType,
} from "../../../src/lib/api/trips";
import { getApiErrorMessage } from "../../../src/lib/api/errors";
import { isPremiumUser } from "../../../src/lib/premium";
import { useAuth } from "../../../src/store/auth";
import { colors, radii, spacing, typography } from "../../../src/theme";

const CATEGORIES: { type: EmergencyType; label: string; emoji: string; bg: string }[] = [
  { type: "HOSPITAL", label: "Nearest Hospitals", emoji: "🏥", bg: colors.danger },
  { type: "POLICE", label: "Police Stations", emoji: "👮", bg: colors.primary },
  { type: "GARAGE", label: "Garages & Mechanics", emoji: "🔧", bg: colors.warning },
  { type: "PHARMACY", label: "Pharmacies", emoji: "💊", bg: colors.accent },
];

export default function EmergencyScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const isPremium = isPremiumUser(user);

  const [region, setRegion] = useState<{
    latitude: number;
    longitude: number;
    latitudeDelta: number;
    longitudeDelta: number;
  } | null>(null);
  const [category, setCategory] = useState<EmergencyType | null>(null);
  const [results, setResults] = useState<EmergencyLocation[]>([]);
  const [helplines, setHelplines] = useState<EmergencyHelpline[]>([]);
  const [notice, setNotice] = useState<string | undefined>();
  const [error, setError] = useState<string | undefined>();
  const [loading, setLoading] = useState(false);
  const [missingCoords, setMissingCoords] = useState(false);

  const loadCategory = useCallback(
    async (type: EmergencyType) => {
      if (!id || !isPremium) return;
      setCategory(type);
      setLoading(true);
      setError(undefined);
      setResults([]);
      setHelplines([]);
      setNotice(undefined);
      try {
        const trip = await getTrip(id);
        if (trip.destinationLat != null && trip.destinationLng != null) {
          setMissingCoords(false);
          setRegion({
            latitude: trip.destinationLat,
            longitude: trip.destinationLng,
            latitudeDelta: 0.06,
            longitudeDelta: 0.06,
          });
        } else {
          setMissingCoords(true);
          setRegion(null);
        }
        const search = await getEmergency(id, type);
        setResults(search.locations ?? []);
        setHelplines(search.helplines ?? []);
        setNotice(search.notice);
      } catch (err) {
        setError(getApiErrorMessage(err, "Could not load emergency locations."));
      } finally {
        setLoading(false);
      }
    },
    [id, isPremium]
  );

  const coord = (r: EmergencyLocation) => ({
    lat: r.latitude ?? r.lat,
    lng: r.longitude ?? r.lng,
  });

  return (
    <View style={styles.root}>
      {region ? (
        <MapView
          style={styles.map}
          region={region}
          onRegionChangeComplete={setRegion}
          userInterfaceStyle="dark"
        >
          {results.map((r, i) => {
            const c = coord(r);
            return c.lat != null && c.lng != null ? (
              <Marker
                key={`${r.name}-${i}`}
                coordinate={{ latitude: c.lat, longitude: c.lng }}
                title={r.name}
                description={`${Number(r.distanceKm ?? 0).toFixed(1)} km`}
              />
            ) : null;
          })}
        </MapView>
      ) : (
        <View style={[styles.map, styles.mapPlaceholder]}>
          <Text style={styles.mapPlaceholderText}>
            {missingCoords
              ? "Trip destination coordinates are required for the map."
              : "Select a category to search nearby facilities."}
          </Text>
        </View>
      )}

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
          <ScrollView style={{ maxHeight: 320 }}>
            {loading ? (
              <ActivityIndicator color={colors.accent} style={{ marginTop: spacing.xl }} />
            ) : error ? (
              <Text style={styles.errorText}>{error}</Text>
            ) : (
              <>
                {results.length === 0 ? (
                  <Text style={styles.emptyText}>No nearby results from the places provider.</Text>
                ) : (
                  results.map((r, i) => {
                    const c = coord(r);
                    return (
                      <View key={r.id ?? `${r.name}-${i}`} style={styles.result}>
                        <View style={styles.distBadge}>
                          <Text style={typography.labelS}>{Number(r.distanceKm ?? 0).toFixed(1)} km</Text>
                        </View>
                        <Text style={typography.headingS}>{r.name}</Text>
                        <Text style={typography.bodyS}>{r.locationType}</Text>
                        {!r.phone ? (
                          <Text style={styles.muted}>Phone not provided by places data</Text>
                        ) : null}
                        <View style={styles.resultActions}>
                          {r.phone ? (
                            <Pressable style={styles.callBtn} onPress={() => Linking.openURL(`tel:${r.phone}`)}>
                              <Ionicons name="call" size={18} color={colors.textInverse} />
                              <Text style={styles.actionLabel}>Call</Text>
                            </Pressable>
                          ) : null}
                          {c.lat != null && c.lng != null ? (
                            <Pressable
                              style={styles.dirBtn}
                              onPress={() => Linking.openURL(`https://maps.google.com/?q=${c.lat},${c.lng}`)}
                            >
                              <Text style={styles.actionLabel}>Directions</Text>
                            </Pressable>
                          ) : null}
                        </View>
                      </View>
                    );
                  })
                )}
                {helplines.length > 0 ? (
                  <View style={styles.helplineBox}>
                    <Text style={styles.helplineTitle}>Official helplines</Text>
                    {helplines.map((h) => (
                      <Pressable
                        key={`${h.name}-${h.number}`}
                        style={styles.helplineRow}
                        onPress={() => Linking.openURL(`tel:${h.number}`)}
                      >
                        <Text style={typography.bodyM}>{h.name}</Text>
                        <Text style={styles.helplineNumber}>{h.number}</Text>
                      </Pressable>
                    ))}
                    {notice ? <Text style={styles.muted}>{notice}</Text> : null}
                  </View>
                ) : null}
              </>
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
              label={`Upgrade — ₹${PREMIUM_PRICE}/mo`}
              onPress={() => router.push("/subscription" as never)}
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
  mapPlaceholder: {
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.primary,
    paddingHorizontal: spacing.xl,
  },
  mapPlaceholderText: { ...typography.bodyM, color: colors.textInverse, textAlign: "center" },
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
  errorText: { ...typography.bodyM, color: colors.danger, marginTop: spacing.md },
  emptyText: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.md },
  muted: { ...typography.bodyS, color: colors.textMuted, marginTop: spacing.xs },
  helplineBox: {
    marginTop: spacing.lg,
    padding: spacing.md,
    borderRadius: radii.md,
    backgroundColor: colors.surfaceAlt,
  },
  helplineTitle: { ...typography.labelS, color: colors.textMuted, marginBottom: spacing.sm },
  helplineRow: {
    flexDirection: "row",
    justifyContent: "space-between",
    paddingVertical: spacing.xs,
  },
  helplineNumber: { ...typography.labelM, color: colors.accent },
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
