import { useRef, useState } from "react";
import { Pressable, SectionList, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { Share } from "react-native";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import type { BudgetAnalysis, TripDetail } from "../../lib/api/trips";
import { formatDayHeader, formatInr } from "../../lib/trips/format";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { Button } from "../ui/Button";
import { Card } from "../ui/Card";
import { WeatherStrip } from "./WeatherStrip";
import { colors, radii, shadows, spacing, typography } from "../../theme";

const HERO_H = 220;
const HERO_IMG =
  "https://images.unsplash.com/photo-1626621347467-4bf5b2b2f42e?auto=format&fit=crop&w=1200&q=80";

type Props = {
  trip: TripDetail;
  budget?: BudgetAnalysis;
  onRefresh?: () => void;
};

export function ItineraryView({ trip, budget }: Props) {
  const insets = useSafeAreaInsets();
  const [weatherIndex, setWeatherIndex] = useState(0);
  const [budgetOpen, setBudgetOpen] = useState(false);
  const sheetRef = useRef<BottomSheet>(null);
  const days = trip.itinerary?.days ?? [];
  const weather = trip.weather ?? [];
  const placeCount = days.reduce((n, d) => n + d.places.length, 0);

  const sections = days.map((day) => ({
    title: formatDayHeader(day.planDate, day.dayNumber),
    data: day.places,
    day,
  }));

  const b = budget ?? trip.budget;
  const spent = b?.totalCost ?? 0;
  const planned = b?.budgetAmount ?? trip.budgetAmount ?? 0;
  const remaining = b?.budgetRemaining ?? planned - spent;

  return (
    <View style={styles.root}>
      <SectionList
        sections={sections}
        keyExtractor={(item, index) => item.placeName + index}
        stickySectionHeadersEnabled
        contentContainerStyle={{ paddingBottom: 140 }}
        ListHeaderComponent={
          <>
            <View style={{ height: HERO_H }}>
              <Image source={{ uri: HERO_IMG }} style={StyleSheet.absoluteFill} contentFit="cover" />
              <LinearGradient colors={["transparent", "rgba(26,60,94,0.7)"]} style={StyleSheet.absoluteFill} />
            </View>
            <View style={styles.infoChip}>
              <Text style={styles.tripName}>{trip.title ?? trip.destinationCity}</Text>
              <Text style={styles.meta}>
                {trip.destinationCity} · {trip.startDate}–{trip.endDate} · {trip.memberCount} members
              </Text>
              <View style={styles.pills}>
                <Text style={styles.pill}>{days.length} days</Text>
                <Text style={styles.pill}>{placeCount} places</Text>
                <Text style={styles.pill}>{formatInr(spent)}</Text>
              </View>
            </View>
            {weather.length > 0 ? (
              <WeatherStrip days={weather} activeIndex={weatherIndex} onSelectDay={setWeatherIndex} />
            ) : null}
          </>
        }
        renderSectionHeader={({ section }) => (
          <View style={styles.sectionHeader}>
            <Text style={styles.sectionTitle}>{section.title}</Text>
          </View>
        )}
        renderItem={({ item, index, section }) => (
          <View style={styles.stopRow}>
            <View style={styles.timeline}>
              <View style={styles.timelineDot}>
                <Text style={styles.dotNum}>{index + 1}</Text>
              </View>
              {index < section.data.length - 1 ? <View style={styles.timelineLine} /> : null}
            </View>
            <Card style={styles.stopCard}>
              <Text style={styles.time}>{item.arrivalTime ?? "09:00 AM"}</Text>
              <Text style={styles.placeName}>{item.placeName}</Text>
              <View style={styles.stopMeta}>
                <Text style={styles.metaText}>~{item.visitDurationMinutes ?? 120} min</Text>
                {item.entryFee != null ? (
                  <Text style={styles.metaText}>{formatInr(item.entryFee)}</Text>
                ) : null}
              </View>
            </Card>
          </View>
        )}
        ListFooterComponent={
          days.length > 0 ? (
            <Pressable
              style={[styles.stayCard, { marginHorizontal: spacing.lg, marginTop: spacing.lg }]}
              onPress={() =>
                router.push({
                  pathname: "/bookings/stays",
                  params: { city: trip.destinationCity, tripId: trip.id },
                } as never)
              }
            >
              <Text style={styles.stayLabel}>🏨 Book a stay</Text>
              <Text style={styles.stayName}>Find hotels & homestays in {trip.destinationCity}</Text>
              <Text style={styles.bookLink}>Browse stays →</Text>
            </Pressable>
          ) : null
        }
      />

      <View style={[styles.floatingTop, { paddingTop: insets.top }]}>
        <CircleBtn icon="chevron-back" onPress={() => router.back()} />
        <View style={{ flexDirection: "row", gap: spacing.sm }}>
          <CircleBtn
            icon="share-outline"
            onPress={() => {
              const token = trip.shareToken;
              if (!token) return;
              void Share.share({
                message: `Check out my ExploreNEXT trip: ${trip.title ?? trip.destinationCity}`,
                url: `explorenext://trips/shared/${token}`,
              });
            }}
          />
          <CircleBtn
            icon="create-outline"
            onPress={() => router.push(`/trips/${trip.id}/members` as never)}
          />
        </View>
      </View>

      <Pressable
        style={[styles.budgetPill, { bottom: insets.bottom + 72 }]}
        onPress={() => {
          setBudgetOpen(true);
          sheetRef.current?.expand();
        }}
      >
        <Text style={styles.budgetPillText}>
          {formatInr(spent)} / {formatInr(planned)} — Tap for details
        </Text>
      </Pressable>

      <View style={[styles.actionBar, { paddingBottom: insets.bottom + spacing.md }]}>
        <Button
          label="Book Stays & Transport"
          onPress={() =>
            router.push({
              pathname: "/bookings/stays",
              params: {
                city: trip.destinationCity,
                checkIn: trip.startDate,
                checkOut: trip.endDate,
                guests: String(trip.memberCount ?? 2),
                tripId: trip.id,
              },
            } as never)
          }
        />
      </View>

      <AnimatedPressable
        style={[styles.sos, { bottom: insets.bottom + 140 }]}
        onPress={() => router.push(`/trips/${trip.id}/emergency` as never)}
      >
        <Text style={styles.sosText}>SOS</Text>
      </AnimatedPressable>

      <BottomSheet
        ref={sheetRef}
        index={budgetOpen ? 0 : -1}
        snapPoints={["55%"]}
        enablePanDownToClose
        onClose={() => setBudgetOpen(false)}
      >
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Budget breakdown</Text>
          {[
            { icon: "🚗", label: "Transport", amount: b?.transportCost },
            { icon: "🏨", label: "Stay", amount: b?.stayCost },
            { icon: "🍽️", label: "Food", amount: b?.foodCost },
            { icon: "🎟️", label: "Activities", amount: b?.entryFees },
            { icon: "🔒", label: "Buffer", amount: b?.emergencyBuffer },
          ].map((row) => {
            const amt = Number(row.amount ?? 0);
            const pct = planned > 0 ? amt / planned : 0;
            return (
              <View key={row.label} style={{ marginTop: spacing.md }}>
                <View style={styles.budgetRow}>
                  <Text style={typography.bodyM}>
                    {row.icon} {row.label}
                  </Text>
                  <Text style={typography.monoM}>{formatInr(amt)}</Text>
                </View>
                <View style={styles.barTrack}>
                  <View style={[styles.barFill, { width: `${pct * 100}%` }]} />
                </View>
              </View>
            );
          })}
          <Text style={[typography.headingM, { marginTop: spacing.xl }]}>
            Total: {formatInr(spent)} of {formatInr(planned)}
          </Text>
          <Text style={{ color: remaining >= 0 ? colors.success : colors.danger, ...typography.bodyM }}>
            {remaining >= 0 ? `${formatInr(remaining)} remaining` : `Over by ${formatInr(-remaining)}`}
          </Text>
          {!b?.withinBudget && b?.optimizationOptions?.length ? (
            <View style={{ marginTop: spacing.lg }}>
              <Text style={[typography.bodyM, { color: colors.danger }]}>⚠️ Over budget</Text>
              {b.optimizationOptions.slice(0, 3).map((opt, i) => (
                <Card key={i} style={{ marginTop: spacing.md, width: 260 }}>
                  <Text style={typography.labelS}>Option {String.fromCharCode(65 + i)}</Text>
                  <Text style={typography.headingS}>{opt.title}</Text>
                  <Text style={typography.bodyS}>{opt.description}</Text>
                  <View style={styles.saveBadge}>
                    <Text style={typography.labelS}>Save {formatInr(opt.estimatedSavings)}</Text>
                  </View>
                  <Button label="Apply" variant="ghost" onPress={() => {}} />
                </Card>
              ))}
            </View>
          ) : null}
        </BottomSheetScrollView>
      </BottomSheet>
    </View>
  );
}

function CircleBtn({ icon, onPress }: { icon: keyof typeof Ionicons.glyphMap; onPress: () => void }) {
  return (
    <AnimatedPressable onPress={onPress} style={styles.circleBtn}>
      <Ionicons name={icon} size={22} color={colors.primary} />
    </AnimatedPressable>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  infoChip: {
    marginTop: -24,
    backgroundColor: colors.surface,
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    padding: spacing.lg,
  },
  tripName: { ...typography.headingL, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  meta: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  pills: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.md, flexWrap: "wrap" },
  pill: {
    ...typography.labelS,
    backgroundColor: colors.surfaceAlt,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
    color: colors.textSecondary,
  },
  sectionHeader: {
    backgroundColor: colors.bg,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  sectionTitle: { ...typography.headingS, color: colors.textPrimary },
  stopRow: { flexDirection: "row", paddingHorizontal: spacing.lg, marginTop: spacing.md },
  timeline: { width: 32, alignItems: "center" },
  timelineDot: {
    width: 28,
    height: 28,
    borderRadius: 14,
    backgroundColor: colors.accent,
    alignItems: "center",
    justifyContent: "center",
  },
  dotNum: { ...typography.labelS, color: colors.textInverse },
  timelineLine: { flex: 1, width: 2, backgroundColor: colors.border, marginVertical: spacing.xs },
  stopCard: { flex: 1, marginLeft: spacing.md },
  time: { ...typography.monoS, color: colors.textSecondary },
  placeName: { ...typography.headingS, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary, marginTop: spacing.xs },
  stopMeta: { flexDirection: "row", gap: spacing.lg, marginTop: spacing.sm },
  metaText: { ...typography.labelS, color: colors.textMuted },
  stayCard: {
    backgroundColor: colors.accentLight,
    borderLeftWidth: 4,
    borderLeftColor: colors.accent,
    padding: spacing.lg,
    borderRadius: radii.md,
  },
  stayLabel: { ...typography.labelS, color: colors.accent },
  stayName: { ...typography.headingS, marginTop: spacing.xs },
  bookLink: { ...typography.labelM, color: colors.accent, marginTop: spacing.sm },
  floatingTop: {
    position: "absolute",
    top: 0,
    left: spacing.lg,
    right: spacing.lg,
    flexDirection: "row",
    justifyContent: "space-between",
  },
  circleBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    ...shadows.cardShadow,
  },
  budgetPill: {
    position: "absolute",
    alignSelf: "center",
    backgroundColor: colors.primary,
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
  },
  budgetPillText: { ...typography.labelM, color: colors.textInverse },
  actionBar: {
    position: "absolute",
    bottom: 0,
    left: 0,
    right: 0,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  sos: {
    position: "absolute",
    right: spacing.lg,
    width: 52,
    height: 52,
    borderRadius: 26,
    backgroundColor: colors.danger,
    alignItems: "center",
    justifyContent: "center",
  },
  sosText: { ...typography.labelM, color: colors.textInverse, fontWeight: "700" },
  budgetRow: { flexDirection: "row", justifyContent: "space-between" },
  barTrack: { height: 6, backgroundColor: colors.border, borderRadius: 3, marginTop: spacing.xs },
  barFill: { height: 6, backgroundColor: colors.accent, borderRadius: 3 },
  saveBadge: {
    alignSelf: "flex-start",
    backgroundColor: colors.success,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
    borderRadius: radii.pill,
    marginTop: spacing.sm,
  },
});
