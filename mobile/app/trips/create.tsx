import { useEffect, useMemo, useState } from "react";
import {
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import DateTimePicker from "@react-native-community/datetimepicker";
import { router, useLocalSearchParams } from "expo-router";
import Animated, {
  SlideInRight,
  SlideOutLeft,
  useAnimatedStyle,
  useSharedValue,
  withRepeat,
  withSequence,
  withTiming,
} from "react-native-reanimated";
import * as Haptics from "expo-haptics";
import Toast from "react-native-toast-message";
import { Ionicons } from "@expo/vector-icons";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { AiGenerationLoader } from "../../src/components/trips/AiGenerationLoader";
import { BudgetDonut } from "../../src/components/trips/BudgetDonut";
import { WizardProgress } from "../../src/components/trips/WizardProgress";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { Button, Input } from "../../src/components/ui";
import {
  COMFORT_OPTIONS,
  POPULAR_DESTINATIONS,
  PREFERENCE_OPTIONS,
  TRANSPORT_OPTIONS,
} from "../../src/constants/trip-transport";
import {
  addMember,
  createTrip,
  generateItinerary,
  listTrips,
  saveTransport,
  type BudgetType,
  type IdProofType,
  type TransportType,
} from "../../src/lib/api/trips";
import { getApiErrorMessage } from "../../src/lib/api/errors";
import { isPremiumUser } from "../../src/lib/premium";
import { FREE_SAVED_TRIPS_LIMIT, PREMIUM_PRICE } from "../../src/constants/subscription";
import { useAuth } from "../../src/store/auth";
import {
  formatInr,
  formatInrInput,
  parseInrInput,
  tripDurationLabel,
} from "../../src/lib/trips/format";
import { colors, radii, spacing, typography } from "../../src/theme";

type MemberDraft = {
  fullName: string;
  idProofType: IdProofType;
  idNumber: string;
  expanded: boolean;
};

export default function CreateTripWizard() {
  const insets = useSafeAreaInsets();
  const params = useLocalSearchParams<{ mode?: string }>();
  const user = useAuth((s) => s.user);
  const premium = isPremiumUser(user);
  const wantAi = params.mode === "ai" || (!params.mode && premium);
  const [useAi, setUseAi] = useState(wantAi && premium);
  const glow = useSharedValue(0.4);
  const [step, setStep] = useState(0);
  const [generating, setGenerating] = useState(false);
  const [city, setCity] = useState("Manali");
  const [state, setState] = useState("Himachal Pradesh");
  const [startDate, setStartDate] = useState<Date | null>(null);
  const [endDate, setEndDate] = useState<Date | null>(null);
  const [showStart, setShowStart] = useState(false);
  const [showEnd, setShowEnd] = useState(false);
  const [memberCount, setMemberCount] = useState(2);
  const [members, setMembers] = useState<MemberDraft[]>([
    { fullName: "", idProofType: "AADHAAR", idNumber: "", expanded: true },
    { fullName: "", idProofType: "AADHAAR", idNumber: "", expanded: false },
  ]);
  const [budgetStr, setBudgetStr] = useState("15,000");
  const [budgetType, setBudgetType] = useState<BudgetType>("MEDIUM");
  const [prefs, setPrefs] = useState<string[]>(["treks", "snow-activities"]);
  const [transports, setTransports] = useState<TransportType[]>(["CAR_RENTAL"]);
  const [personalVehicle, setPersonalVehicle] = useState(false);
  const [tripId, setTripId] = useState<string | null>(null);
  const [destQuery, setDestQuery] = useState("");

  const budgetNum = parseInrInput(budgetStr);
  const duration = useMemo(() => {
    if (!startDate || !endDate) return null;
    return tripDurationLabel(startDate.toISOString().slice(0, 10), endDate.toISOString().slice(0, 10));
  }, [startDate, endDate]);

  const destResults = POPULAR_DESTINATIONS.filter(
    (d) =>
      !destQuery ||
      d.city.toLowerCase().includes(destQuery.toLowerCase()) ||
      d.state.toLowerCase().includes(destQuery.toLowerCase())
  );

  useEffect(() => {
    glow.value = withRepeat(
      withSequence(withTiming(1, { duration: 900 }), withTiming(0.35, { duration: 900 })),
      -1,
      true
    );
  }, [glow]);

  const glowStyle = useAnimatedStyle(() => ({
    shadowOpacity: glow.value,
    shadowRadius: 12 + glow.value * 8,
  }));

  useEffect(() => {
    setMembers((prev) => {
      const next = [...prev];
      while (next.length < memberCount) {
        next.push({ fullName: "", idProofType: "AADHAAR", idNumber: "", expanded: false });
      }
      return next.slice(0, memberCount);
    });
  }, [memberCount]);

  const validate = (): boolean => {
    if (step === 0 && (!city || !startDate || !endDate)) {
      Toast.show({ type: "error", text1: "Select destination and dates" });
      return false;
    }
    if (step === 1 && members.every((m) => !m.fullName.trim())) {
      Toast.show({ type: "error", text1: "Add at least one traveler" });
      return false;
    }
    if (step === 2 && budgetNum <= 0) {
      Toast.show({ type: "error", text1: "Enter a valid budget" });
      return false;
    }
    if (step === 3 && transports.length === 0) {
      Toast.show({ type: "error", text1: "Select transport" });
      return false;
    }
    return true;
  };

  const next = () => {
    if (!validate()) return;
    if (step < 4) setStep((s) => s + 1);
    else void finish();
  };

  const finish = async () => {
    setGenerating(true);
    try {
      if (!premium) {
        const existing = await listTrips();
        if (existing.length >= FREE_SAVED_TRIPS_LIMIT) {
          Toast.show({
            type: "info",
            text1: `Free plan allows ${FREE_SAVED_TRIPS_LIMIT} trips`,
            text2: "Upgrade to Premium for unlimited trips",
          });
          router.push("/subscription" as never);
          return;
        }
      }

      if (useAi && !premium) {
        Toast.show({
          type: "info",
          text1: "AI itineraries require Premium",
          text2: "Save as a manual trip or upgrade",
        });
        setUseAi(false);
        return;
      }

      let id = tripId;
      if (!id) {
        const created = await createTrip({
          title: `${city} trip`,
          destinationCity: city,
          destinationState: state,
          startDate: startDate!.toISOString().slice(0, 10),
          endDate: endDate!.toISOString().slice(0, 10),
          budgetAmount: budgetNum,
          budgetType,
          memberCount,
          preferenceSlugs: prefs,
        });
        id = created.id;
        setTripId(id);
        for (const m of members.filter((x) => x.fullName.trim())) {
          await addMember(id, {
            fullName: m.fullName,
            idProofType: m.idProofType,
            idNumber: m.idNumber || undefined,
          });
        }
        await saveTransport(id, transports[0]);
      }
      if (useAi && premium) {
        await generateItinerary(id);
      }
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      router.replace(`/trips/${id}` as never);
    } catch (e: unknown) {
      Toast.show({
        type: "error",
        text1: useAi ? "Could not generate itinerary" : "Could not save trip",
        text2: getApiErrorMessage(e, "Try again"),
      });
    } finally {
      setGenerating(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={[styles.flex, { paddingTop: insets.top }]}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
    >
      <View style={styles.topBar}>
        <Pressable onPress={() => (step > 0 ? setStep((s) => s - 1) : router.back())}>
          <Ionicons name="chevron-back" size={28} color={colors.primary} />
        </Pressable>
        <Text style={styles.topTitle}>Plan Your Trip</Text>
        <Pressable onPress={() => router.back()}>
          <Text style={styles.cancel}>Cancel</Text>
        </Pressable>
      </View>
      <WizardProgress step={step} />

      <View style={styles.modeRow}>
        <Pressable
          style={[styles.modeChip, !useAi && styles.modeChipOn]}
          onPress={() => setUseAi(false)}
        >
          <Text style={[styles.modeText, !useAi && styles.modeTextOn]}>Manual</Text>
        </Pressable>
        <Pressable
          style={[styles.modeChip, useAi && styles.modeChipOn]}
          onPress={() => {
            if (!premium) {
              Toast.show({
                type: "info",
                text1: "AI itineraries are Premium",
                text2: `Upgrade for ₹${PREMIUM_PRICE}/mo`,
              });
              router.push("/subscription" as never);
              return;
            }
            setUseAi(true);
          }}
        >
          <Text style={[styles.modeText, useAi && styles.modeTextOn]}>AI Planner</Text>
        </Pressable>
      </View>
      {!premium ? (
        <Text style={styles.limitHint}>
          Free: up to {FREE_SAVED_TRIPS_LIMIT} saved trips · AI locked
        </Text>
      ) : null}

      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <Animated.View key={step} entering={SlideInRight.duration(280)} exiting={SlideOutLeft.duration(200)}>
          {step === 0 && (
            <>
              <Text style={styles.display}>Where are you headed?</Text>
              <Input
                label="Destination"
                value={destQuery || city}
                onChangeText={(t) => {
                  setDestQuery(t);
                  setCity(t);
                }}
                style={{ height: 60, marginTop: spacing.lg }}
                leftIcon="search-outline"
              />
              {destResults.map((d) => (
                <Pressable
                  key={d.city}
                  style={styles.destRow}
                  onPress={() => {
                    setCity(d.city);
                    setState(d.state);
                    setDestQuery(d.city);
                  }}
                >
                  <Text style={typography.bodyM}>
                    <Text style={{ color: colors.accent }}>{d.city}</Text>
                    {`, ${d.state}`}
                  </Text>
                </Pressable>
              ))}
              <Pressable style={styles.dateField} onPress={() => setShowStart(true)}>
                <Ionicons name="calendar-outline" size={20} color={colors.textMuted} />
                <Text style={styles.dateText}>
                  Departure: {startDate ? startDate.toLocaleDateString() : "Select"}
                </Text>
              </Pressable>
              {showStart && (
                <DateTimePicker
                  value={startDate ?? new Date()}
                  mode="date"
                  onChange={(_, d) => {
                    setShowStart(false);
                    if (d) setStartDate(d);
                  }}
                />
              )}
              <Pressable style={styles.dateField} onPress={() => setShowEnd(true)}>
                <Ionicons name="calendar-outline" size={20} color={colors.textMuted} />
                <Text style={styles.dateText}>
                  Return: {endDate ? endDate.toLocaleDateString() : "Select"}
                </Text>
              </Pressable>
              {showEnd && (
                <DateTimePicker
                  value={endDate ?? startDate ?? new Date()}
                  mode="date"
                  minimumDate={startDate ?? undefined}
                  onChange={(_, d) => {
                    setShowEnd(false);
                    if (d) setEndDate(d);
                  }}
                />
              )}
              {duration ? (
                <View style={styles.durationPill}>
                  <Text style={styles.durationText}>{duration}</Text>
                </View>
              ) : null}
            </>
          )}

          {step === 1 && (
            <>
              <Text style={styles.display}>Who&apos;s joining?</Text>
              <View style={styles.stepperRow}>
                <Text style={typography.bodyM}>Number of travelers</Text>
                <View style={styles.stepper}>
                  <AnimatedPressable
                    onPress={() => setMemberCount((c) => Math.max(1, c - 1))}
                    style={styles.stepperBtn}
                  >
                    <Text style={styles.stepperSign}>−</Text>
                  </AnimatedPressable>
                  <Text style={typography.headingM}>{memberCount}</Text>
                  <AnimatedPressable
                    onPress={() => setMemberCount((c) => Math.min(8, c + 1))}
                    style={styles.stepperBtn}
                  >
                    <Text style={styles.stepperSign}>+</Text>
                  </AnimatedPressable>
                </View>
              </View>
              {members.map((m, i) => (
                <View key={i} style={styles.memberCard}>
                  <Pressable
                    onPress={() =>
                      setMembers((arr) =>
                        arr.map((x, j) => ({ ...x, expanded: j === i ? !x.expanded : x.expanded }))
                      )
                    }
                  >
                    <Text style={typography.headingS}>
                      Member {i + 1}
                      {i === 0 ? " (You)" : ""}
                    </Text>
                  </Pressable>
                  {m.expanded ? (
                    <>
                      <Input label="Name" value={m.fullName} onChangeText={(t) => {
                        const copy = [...members];
                        copy[i] = { ...copy[i], fullName: t };
                        setMembers(copy);
                      }} style={{ marginTop: spacing.sm }} />
                      <View style={styles.idChips}>
                        {(["AADHAAR", "PASSPORT"] as IdProofType[]).map((t) => (
                          <Pressable
                            key={t}
                            onPress={() => {
                              const copy = [...members];
                              copy[i] = { ...copy[i], idProofType: t };
                              setMembers(copy);
                            }}
                            style={[styles.idChip, m.idProofType === t && styles.idChipOn]}
                          >
                            <Text style={typography.labelM}>{t}</Text>
                          </Pressable>
                        ))}
                      </View>
                      <Input label="ID Number" value={m.idNumber} onChangeText={(t) => {
                        const copy = [...members];
                        copy[i] = { ...copy[i], idNumber: t };
                        setMembers(copy);
                      }} />
                    </>
                  ) : null}
                </View>
              ))}
            </>
          )}

          {step === 2 && (
            <>
              <Text style={styles.display}>What&apos;s your budget?</Text>
              <View style={styles.budgetInputWrap}>
                <Text style={styles.rupee}>₹</Text>
                <Input
                  value={budgetStr}
                  onChangeText={(t) => setBudgetStr(formatInrInput(t))}
                  keyboardType="numeric"
                  style={styles.budgetInput}
                  label=""
                />
              </View>
              <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.lg }}>
                {COMFORT_OPTIONS.map((c) => (
                  <AnimatedPressable
                    key={c.value}
                    onPress={() => setBudgetType(c.value)}
                    style={[styles.comfortCard, budgetType === c.value && styles.comfortOn]}
                  >
                    <Text style={styles.comfortEmoji}>{c.emoji}</Text>
                    <Text style={[typography.headingS, { color: budgetType === c.value ? colors.textInverse : colors.textPrimary }]}>
                      {c.label}
                    </Text>
                    <Text style={[typography.bodyS, { color: budgetType === c.value ? "rgba(255,255,255,0.8)" : colors.textSecondary }]}>
                      {c.desc}
                    </Text>
                  </AnimatedPressable>
                ))}
              </ScrollView>
              <BudgetDonut total={budgetNum} />
              <Text style={typography.labelM}>Interests</Text>
              <View style={styles.prefWrap}>
                {PREFERENCE_OPTIONS.map((p) => {
                  const on = prefs.includes(p.slug);
                  return (
                    <AnimatedPressable
                      key={p.slug}
                      onPress={() =>
                        setPrefs((prev) =>
                          prev.includes(p.slug) ? prev.filter((s) => s !== p.slug) : [...prev, p.slug]
                        )
                      }
                      style={[styles.prefChip, on && styles.prefOn]}
                    >
                      <Text>{p.emoji} {p.label}</Text>
                    </AnimatedPressable>
                  );
                })}
              </View>
            </>
          )}

          {step === 3 && (
            <>
              <Text style={styles.display}>How will you travel?</Text>
              <Text style={styles.sub}>Select all that apply</Text>
              <View style={styles.transportGrid}>
                {TRANSPORT_OPTIONS.map((t) => {
                  const on = transports.includes(t.value);
                  return (
                    <AnimatedPressable
                      key={t.value}
                      onPress={() =>
                        setTransports((prev) =>
                          prev.includes(t.value)
                            ? prev.filter((x) => x !== t.value)
                            : [...prev, t.value]
                        )
                      }
                      style={[styles.transportCard, on && styles.transportOn]}
                    >
                      {on ? (
                        <Ionicons name="checkmark-circle" size={20} color={colors.accent} style={styles.check} />
                      ) : null}
                      <Text style={styles.transportEmoji}>{t.emoji}</Text>
                      <Text style={typography.headingS}>{t.label}</Text>
                      <Text style={typography.monoS}>{t.costRange}</Text>
                    </AnimatedPressable>
                  );
                })}
              </View>
              <View style={styles.toggleRow}>
                <Text style={typography.bodyM}>Using personal vehicle?</Text>
                <Pressable onPress={() => setPersonalVehicle((v) => !v)}>
                  <Ionicons
                    name={personalVehicle ? "toggle" : "toggle-outline"}
                    size={40}
                    color={colors.accent}
                  />
                </Pressable>
              </View>
            </>
          )}

          {step === 4 && (
            <>
              <Text style={styles.display}>Ready to plan!</Text>
              <View style={styles.summary}>
                {[
                  { icon: "📍", label: city },
                  { icon: "📅", label: duration ?? "Dates" },
                  { icon: "👥", label: `${memberCount} travelers` },
                  { icon: "💰", label: `${formatInr(budgetNum)} · ${budgetType}` },
                  { icon: "🚗", label: transports.join(", ") },
                ].map((row) => (
                  <View key={row.icon} style={styles.summaryRow}>
                    <Text>{row.icon}</Text>
                    <Text style={typography.bodyM}>{row.label}</Text>
                  </View>
                ))}
              </View>
              <AnimatedPressable onPress={finish} scaleTo={0.98}>
                <Animated.View style={[styles.generateBtn, glowStyle]}>
                  <Text style={styles.generateLabel}>
                    {useAi ? "Generate My Itinerary ✦" : "Save Manual Trip"}
                  </Text>
                </Animated.View>
              </AnimatedPressable>
            </>
          )}
        </Animated.View>
      </ScrollView>

      {step < 4 ? (
        <View style={[styles.footer, { paddingBottom: insets.bottom + spacing.md }]}>
          <Button label="Continue →" onPress={next} />
        </View>
      ) : null}

      <AiGenerationLoader visible={generating} />
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: colors.bg },
  modeRow: {
    flexDirection: "row",
    gap: spacing.sm,
    paddingHorizontal: spacing.lg,
    marginTop: spacing.sm,
  },
  modeChip: {
    flex: 1,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    borderWidth: 1.5,
    borderColor: colors.border,
    alignItems: "center",
    backgroundColor: colors.surface,
  },
  modeChipOn: { borderColor: colors.accent, backgroundColor: colors.accent },
  modeText: { ...typography.labelM, color: colors.textPrimary },
  modeTextOn: { color: colors.textInverse },
  limitHint: {
    ...typography.bodyS,
    color: colors.textMuted,
    paddingHorizontal: spacing.lg,
    marginTop: spacing.xs,
  },
  topBar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
  },
  topTitle: { ...typography.headingM, color: colors.textPrimary },
  cancel: { ...typography.labelM, color: colors.accent },
  scroll: { padding: spacing.lg, paddingBottom: 120 },
  display: { ...typography.displayM, color: colors.primary },
  sub: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  destRow: {
    padding: spacing.md,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  dateField: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.sm,
    marginTop: spacing.md,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
  },
  dateText: { ...typography.bodyM, color: colors.textPrimary },
  durationPill: {
    alignSelf: "flex-start",
    backgroundColor: colors.accent,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    marginTop: spacing.lg,
  },
  durationText: { ...typography.labelM, color: colors.textInverse },
  stepperRow: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginTop: spacing.xl,
  },
  stepper: { flexDirection: "row", alignItems: "center", gap: spacing.md },
  stepperBtn: {
    width: 44,
    height: 44,
    borderRadius: radii.md,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1.5,
    borderColor: colors.border,
  },
  stepperSign: { ...typography.headingM, color: colors.accent },
  memberCard: {
    marginTop: spacing.md,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    borderWidth: 1.5,
    borderColor: colors.border,
  },
  idChips: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.sm },
  idChip: { padding: spacing.sm, borderRadius: radii.pill, borderWidth: 1, borderColor: colors.border },
  idChipOn: { backgroundColor: colors.accentLight, borderColor: colors.accent },
  budgetInputWrap: { flexDirection: "row", alignItems: "center", marginTop: spacing.xl },
  rupee: { ...typography.displayM, color: colors.accent, marginRight: spacing.sm },
  budgetInput: { flex: 1, fontSize: 28 },
  comfortCard: {
    width: 160,
    padding: spacing.lg,
    marginRight: spacing.md,
    borderRadius: radii.lg,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  comfortOn: { backgroundColor: colors.primary, borderColor: colors.primary },
  comfortEmoji: { fontSize: 28 },
  prefWrap: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.sm },
  prefChip: { paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: 22, borderWidth: 1.5, borderColor: colors.border },
  prefOn: { backgroundColor: colors.accent, borderColor: colors.accent },
  transportGrid: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.lg },
  transportCard: {
    width: "31%",
    padding: spacing.md,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    alignItems: "center",
  },
  transportOn: { borderColor: colors.accent, backgroundColor: colors.accentLight },
  check: { position: "absolute", top: 4, right: 4 },
  transportEmoji: { fontSize: 32 },
  toggleRow: { flexDirection: "row", justifyContent: "space-between", marginTop: spacing.xl, alignItems: "center" },
  summary: {
    marginTop: spacing.xl,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
  },
  summaryRow: { flexDirection: "row", gap: spacing.md, marginTop: spacing.md },
  generateBtn: {
    marginTop: spacing.xxl,
    height: 60,
    backgroundColor: colors.accent,
    borderRadius: 30,
    alignItems: "center",
    justifyContent: "center",
    shadowColor: colors.accent,
    shadowOffset: { width: 0, height: 0 },
    elevation: 8,
  },
  generateLabel: { ...typography.headingS, color: colors.textInverse },
  footer: { padding: spacing.lg, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border, backgroundColor: colors.surface },
});
