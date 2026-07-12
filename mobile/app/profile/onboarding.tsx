import { useState } from "react";
import {
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { Image } from "expo-image";
import DateTimePicker from "@react-native-community/datetimepicker";
import * as ImagePicker from "expo-image-picker";
import { router } from "expo-router";
import * as Haptics from "expo-haptics";
import Animated, { FadeIn, ZoomIn } from "react-native-reanimated";
import Toast from "react-native-toast-message";
import { Ionicons } from "@expo/vector-icons";
import { useAuth } from "../../src/store/auth";
import {
  completeProfile,
  type Gender,
  type IdentityType,
  type TravelInterest,
} from "../../src/lib/api/users";
import { payForPremiumSubscription } from "../../src/lib/pay-subscription";
import { getApiErrorMessage } from "../../src/lib/api/errors";
import { OnboardingProgress } from "../../src/components/profile/OnboardingProgress";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { Button, Card, Input, Screen, ScreenHeader } from "../../src/components/ui";
import { INTEREST_CHIPS } from "../../src/constants/interests";
import { NATIONALITIES } from "../../src/constants/nationalities";
import { FREE_FEATURES, PREMIUM_FEATURES, PREMIUM_PRICE } from "../../src/constants/subscription";
import { colors, radii, spacing, typography } from "../../src/theme";

type Step = 0 | 1 | 2 | 3;

export default function ProfileOnboardingScreen() {
  const user = useAuth((s) => s.user);
  const setUser = useAuth((s) => s.setUser);
  const [step, setStep] = useState<Step>(0);
  const [submitting, setSubmitting] = useState(false);

  const [dob, setDob] = useState<Date | null>(null);
  const [showDatePicker, setShowDatePicker] = useState(false);
  const [gender, setGender] = useState<Gender | "">("");
  const [nationality, setNationality] = useState("");
  const [nationalityOpen, setNationalityOpen] = useState(false);
  const [nationalityQuery, setNationalityQuery] = useState("");

  const [identityType, setIdentityType] = useState<IdentityType | null>(null);
  const [idNumber, setIdNumber] = useState("");
  const [docUri, setDocUri] = useState<string | null>(null);
  const [docName, setDocName] = useState("");

  const [interests, setInterests] = useState<TravelInterest[]>([]);
  const [plan, setPlan] = useState<"FREE" | "PREMIUM">("FREE");

  const filteredNationalities = NATIONALITIES.filter((n) =>
    n.name.toLowerCase().includes(nationalityQuery.toLowerCase())
  );

  const toggleInterest = (id: TravelInterest) => {
    void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
    setInterests((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  };

  const pickDocument = async () => {
    const res = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ImagePicker.MediaTypeOptions.Images,
      quality: 0.8,
    });
    if (!res.canceled && res.assets[0]) {
      setDocUri(res.assets[0].uri);
      setDocName(res.assets[0].fileName ?? "document.jpg");
    }
  };

  const validate = (): boolean => {
    // Steps are optional — only soft-validate when user advances with partial data
    if (step === 2 && interests.length > 0 && interests.length < 3) {
      Toast.show({ type: "error", text1: "Select at least 3 interests (or skip)" });
      return false;
    }
    return true;
  };

  const skipStep = () => {
    if (step < 3) setStep((s) => (s + 1) as Step);
    else void finish(true);
  };

  const next = async () => {
    if (!validate()) return;

    if (step === 1 && docUri && identityType) {
      try {
        const { uploadDocument } = await import("../../src/lib/api/users");
        const docType = identityType === "INDIAN" ? "AADHAAR_FRONT" : "PASSPORT";
        await uploadDocument(docUri, docName, "image/jpeg", docType);
      } catch {
        Toast.show({ type: "error", text1: "Document upload failed — you can skip" });
      }
    }

    if (step < 3) setStep((s) => (s + 1) as Step);
    else await finish(false);
  };

  const finish = async (skipped = false) => {
    setSubmitting(true);
    try {
      const payload: Parameters<typeof completeProfile>[0] = {};
      if (dob) payload.dateOfBirth = dob.toISOString().slice(0, 10);
      if (gender) payload.gender = gender as Gender;
      if (nationality) payload.nationality = nationality;
      if (interests.length) payload.interests = interests;
      if (identityType) {
        payload.identityType = identityType;
        if (identityType === "INDIAN" && idNumber) payload.aadhaarNumber = idNumber;
        if (identityType === "FOREIGN" && idNumber) payload.passportNumber = idNumber;
      }

      const res = await completeProfile(payload);
      if (res.data) setUser(res.data);

      if (plan === "PREMIUM" && !skipped) {
        try {
          const refreshed = await payForPremiumSubscription();
          setUser(refreshed);
          Toast.show({ type: "success", text1: "Welcome to Premium!" });
        } catch (e) {
          const msg = getApiErrorMessage(e, "Payment failed");
          if (!msg.toLowerCase().includes("cancel")) {
            Toast.show({ type: "error", text1: msg, text2: "You can upgrade later from Subscription" });
          }
        }
      }

      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      router.replace("/(app)/explore");
    } catch {
      Toast.show({ type: "error", text1: "Could not save profile" });
    } finally {
      setSubmitting(false);
    }
  };

  const dobLabel = dob
    ? dob.toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" })
    : "Select date of birth";

  return (
    <View style={styles.root}>
      <ScreenHeader title="Complete profile" />
      <Screen scroll padded edges={["bottom"]} animate={false}>
        <OnboardingProgress step={step} />

        {step === 0 && (
          <Animated.View entering={FadeIn}>
            <Text style={styles.title}>Tell us about yourself</Text>
            <Pressable style={styles.field} onPress={() => setShowDatePicker(true)}>
              <Ionicons name="calendar-outline" size={20} color={colors.textMuted} />
              <Text style={[typography.bodyM, { marginLeft: spacing.sm, color: colors.textPrimary }]}>
                {dobLabel}
              </Text>
            </Pressable>
            {showDatePicker && (
              <DateTimePicker
                value={dob ?? new Date(2000, 0, 1)}
                mode="date"
                display={Platform.OS === "ios" ? "spinner" : "default"}
                maximumDate={new Date()}
                onChange={(_, date) => {
                  setShowDatePicker(Platform.OS === "ios");
                  if (date) setDob(date);
                }}
              />
            )}
            <Text style={[typography.labelM, { color: colors.textSecondary, marginTop: spacing.lg }]}>Gender</Text>
            <View style={styles.chips}>
              {[
                { v: "MALE" as Gender, l: "Male" },
                { v: "FEMALE" as Gender, l: "Female" },
                { v: "OTHER" as Gender, l: "Prefer not to say" },
              ].map((g) => (
                <Pressable
                  key={g.v}
                  onPress={() => setGender(g.v)}
                  style={[styles.genderChip, gender === g.v && styles.genderChipOn]}
                >
                  <Text style={[typography.labelM, { color: gender === g.v ? colors.textInverse : colors.textPrimary }]}>
                    {g.l}
                  </Text>
                </Pressable>
              ))}
            </View>
            <Pressable style={[styles.field, { marginTop: spacing.lg }]} onPress={() => setNationalityOpen(true)}>
              <Ionicons name="globe-outline" size={20} color={colors.textMuted} />
              <Text style={[typography.bodyM, { marginLeft: spacing.sm, color: nationality ? colors.textPrimary : colors.textMuted }]}>
                {nationality || "Select nationality"}
              </Text>
            </Pressable>
          </Animated.View>
        )}

        {step === 1 && (
          <Animated.View entering={FadeIn}>
            <Text style={styles.title}>Verify your identity</Text>
            <Text style={styles.sub}>Optional — helps with booking and trip safety</Text>
            <IdentityCard
              emoji="🇮🇳"
              title="Indian Citizen"
              expanded={identityType === "INDIAN"}
              onPress={() => setIdentityType("INDIAN")}
              idLabel="Aadhaar number"
              idNumber={idNumber}
              onIdChange={setIdNumber}
              docUri={identityType === "INDIAN" ? docUri : null}
              docName={docName}
              onPick={pickDocument}
              onRemove={() => { setDocUri(null); setDocName(""); }}
            />
            <IdentityCard
              emoji="🌏"
              title="Foreign National"
              expanded={identityType === "FOREIGN"}
              onPress={() => setIdentityType("FOREIGN")}
              idLabel="Passport number"
              idNumber={idNumber}
              onIdChange={setIdNumber}
              docUri={identityType === "FOREIGN" ? docUri : null}
              docName={docName}
              onPick={pickDocument}
              onRemove={() => { setDocUri(null); setDocName(""); }}
            />
            <Text style={styles.secure}>🔒 Encrypted & never shared</Text>
          </Animated.View>
        )}

        {step === 2 && (
          <Animated.View entering={FadeIn}>
            <Text style={styles.title}>What excites you?</Text>
            <Text style={styles.sub}>Select at least 3 interests</Text>
            <View style={styles.interestGrid}>
              {INTEREST_CHIPS.map((chip) => {
                const on = interests.includes(chip.id);
                return (
                  <AnimatedPressable
                    key={chip.id}
                    onPress={() => toggleInterest(chip.id)}
                    scaleTo={on ? 1.05 : 0.97}
                    style={[styles.interestChip, on && styles.interestChipOn]}
                  >
                    <Text style={styles.interestEmoji}>{chip.emoji}</Text>
                    <Text style={[typography.labelM, { color: on ? colors.textInverse : colors.textPrimary }]}>
                      {chip.label}
                    </Text>
                  </AnimatedPressable>
                );
              })}
            </View>
            <Text style={styles.counter}>
              {interests.length} selected {interests.length >= 3 ? "✓" : ""}
            </Text>
          </Animated.View>
        )}

        {step === 3 && (
          <Animated.View entering={FadeIn}>
            <Text style={styles.title}>Pick your plan</Text>
            <Card style={styles.planCard}>
              <Text style={typography.headingM}>Free</Text>
              <Text style={[typography.monoM, { color: colors.textSecondary }]}>₹0 / forever</Text>
              {FREE_FEATURES.map((f) => (
                <Text key={f.text} style={styles.feature}>
                  {f.included ? "✓" : "🔒"} {f.text}
                </Text>
              ))}
              <Button label="Start with Free" variant="ghost" onPress={() => { setPlan("FREE"); void finish(false); }} style={{ marginTop: spacing.md }} />
            </Card>
            <Card style={styles.premiumCard}>
              <View style={styles.popular}>
                <Text style={[typography.labelS, { color: colors.textInverse }]}>Most Popular</Text>
              </View>
              <Text style={[typography.headingM, { color: colors.accent }]}>✦ Premium</Text>
              <Text style={[typography.monoM, { color: colors.textInverse }]}>₹{PREMIUM_PRICE} / month</Text>
              {PREMIUM_FEATURES.map((f) => (
                <Text key={f} style={[styles.feature, { color: colors.textInverse }]}>
                  ✓ {f}
                </Text>
              ))}
              <Button
                label={`Go Premium — ₹${PREMIUM_PRICE}/mo`}
                onPress={() => { setPlan("PREMIUM"); void finish(false); }}
                loading={submitting}
                style={{ marginTop: spacing.md }}
              />
            </Card>
          </Animated.View>
        )}

        {step < 3 && (
          <View style={{ marginTop: spacing.xxl, gap: spacing.sm }}>
            <Button label={step === 2 ? "Continue" : "Next"} onPress={next} loading={submitting} />
            <Button label="Skip for now" variant="ghost" onPress={skipStep} disabled={submitting} />
          </View>
        )}
      </Screen>

      {nationalityOpen ? (
        <View style={styles.nationalityOverlay}>
          <ScreenHeader title="Nationality" onBack={() => setNationalityOpen(false)} />
          <TextInput
            placeholder="Search countries…"
            value={nationalityQuery}
            onChangeText={setNationalityQuery}
            style={styles.search}
            placeholderTextColor={colors.textMuted}
          />
          <ScrollView>
            {filteredNationalities.map((n) => (
              <Pressable
                key={n.name}
                style={styles.countryRow}
                onPress={() => {
                  setNationality(n.name);
                  setNationalityOpen(false);
                  setNationalityQuery("");
                }}
              >
                <Text style={styles.flag}>{n.flag}</Text>
                <Text style={typography.bodyM}>{n.name}</Text>
              </Pressable>
            ))}
          </ScrollView>
        </View>
      ) : null}
    </View>
  );
}

function IdentityCard({
  emoji,
  title,
  expanded,
  onPress,
  idLabel,
  idNumber,
  onIdChange,
  docUri,
  docName,
  onPick,
  onRemove,
}: {
  emoji: string;
  title: string;
  expanded: boolean;
  onPress: () => void;
  idLabel: string;
  idNumber: string;
  onIdChange: (v: string) => void;
  docUri: string | null;
  docName: string;
  onPick: () => void;
  onRemove: () => void;
}) {
  return (
    <Card style={{ marginBottom: spacing.md }} onPress={onPress}>
      <Text style={typography.headingS}>
        {emoji} {title}
      </Text>
      {expanded ? (
        <View style={{ marginTop: spacing.lg }}>
          <Input label={idLabel} value={idNumber} onChangeText={onIdChange} keyboardType="numeric" />
          <Pressable style={styles.upload} onPress={onPick}>
            {docUri ? (
              <>
                <Image source={{ uri: docUri }} style={styles.thumb} />
                <View style={{ flex: 1, marginLeft: spacing.md }}>
                  <Text style={typography.bodyS} numberOfLines={1}>{docName}</Text>
                  <Pressable onPress={onRemove}>
                    <Text style={[typography.labelM, { color: colors.danger }]}>Remove</Text>
                  </Pressable>
                </View>
              </>
            ) : (
              <>
                <Ionicons name="camera-outline" size={28} color={colors.textMuted} />
                <Text style={[typography.bodyS, { color: colors.textSecondary, marginLeft: spacing.sm }]}>
                  Tap to upload or take photo
                </Text>
              </>
            )}
          </Pressable>
        </View>
      ) : null}
    </Card>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  title: { ...typography.displayM, color: colors.primary, marginBottom: spacing.lg },
  sub: { ...typography.bodyM, color: colors.textSecondary, marginBottom: spacing.lg, marginTop: -spacing.sm },
  field: {
    flexDirection: "row",
    alignItems: "center",
    height: 56,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.border,
    borderRadius: 14,
    paddingHorizontal: spacing.lg,
  },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.sm },
  genderChip: {
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    backgroundColor: colors.surface,
    borderWidth: 1.5,
    borderColor: colors.border,
  },
  genderChipOn: { backgroundColor: colors.primary, borderColor: colors.primary },
  secure: { ...typography.labelS, color: colors.success, marginTop: spacing.md },
  interestGrid: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm },
  interestChip: {
    width: "31%",
    height: 44,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 4,
    borderRadius: 22,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    paddingHorizontal: 8,
  },
  interestChipOn: { backgroundColor: colors.accent, borderColor: colors.accent },
  interestEmoji: { fontSize: 14 },
  counter: { ...typography.labelM, color: colors.accent, marginTop: spacing.lg },
  planCard: { marginBottom: spacing.lg },
  premiumCard: { backgroundColor: colors.primary, marginBottom: spacing.lg },
  popular: {
    position: "absolute",
    top: spacing.md,
    right: spacing.md,
    backgroundColor: colors.accent,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
  },
  feature: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  upload: {
    marginTop: spacing.lg,
    minHeight: 100,
    borderWidth: 1.5,
    borderStyle: "dashed",
    borderColor: colors.border,
    borderRadius: radii.md,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    padding: spacing.lg,
  },
  thumb: { width: 56, height: 56, borderRadius: 8 },
  nationalityOverlay: {
    ...StyleSheet.absoluteFillObject,
    backgroundColor: colors.bg,
    zIndex: 100,
  },
  search: {
    margin: spacing.lg,
    height: 48,
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    paddingHorizontal: spacing.lg,
    borderWidth: 1.5,
    borderColor: colors.border,
    ...typography.bodyM,
    color: colors.textPrimary,
  },
  countryRow: {
    flexDirection: "row",
    alignItems: "center",
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.lg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  flag: { fontSize: 24, marginRight: spacing.md },
});
