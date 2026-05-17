import { useState } from "react";
import {
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import { router } from "expo-router";
import Animated, { SlideInRight, SlideOutLeft } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import Toast from "react-native-toast-message";
import { BusinessTypeGrid } from "../../src/components/partner/BusinessTypeGrid";
import { DocumentUploadCard, type PickedDoc } from "../../src/components/partner/DocumentUploadCard";
import { PartnerStatusTimeline } from "../../src/components/partner/PartnerStatusTimeline";
import { PartnerWizardProgress } from "../../src/components/partner/PartnerWizardProgress";
import { Button, Input } from "../../src/components/ui";
import { INDIAN_STATES, PARTNER_CITIES, partnerTypeLabel } from "../../src/constants/partner";
import {
  registerPartner,
  uploadPartnerDocument,
  type PartnerType,
} from "../../src/lib/api/bookings";
import { useAuth } from "../../src/store/auth";
import { colors, radii, spacing, typography } from "../../src/theme";

export default function PartnerOnboardingFlow() {
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const [step, setStep] = useState(0);
  const [submitted, setSubmitted] = useState(false);
  const [loading, setLoading] = useState(false);
  const [declared, setDeclared] = useState(false);
  const [partnerType, setPartnerType] = useState<PartnerType>("HOTEL_OWNER");
  const [form, setForm] = useState({
    businessName: "",
    ownerName: "",
    contactPhone: user?.phoneNumber ?? "",
    contactEmail: user?.email ?? "",
    city: "Manali",
    state: "Himachal Pradesh",
    addressLine1: "",
    taxId: "",
    licenseNumber: "",
  });
  const [idFiles, setIdFiles] = useState<PickedDoc[]>([]);
  const [licenseFiles, setLicenseFiles] = useState<PickedDoc[]>([]);

  const set = (key: keyof typeof form, val: string) => setForm((f) => ({ ...f, [key]: val }));

  const submit = async () => {
    if (!declared) {
      Toast.show({ type: "error", text1: "Please confirm the declaration" });
      return;
    }
    setLoading(true);
    try {
      const profile = await registerPartner({
        businessName: form.businessName,
        partnerType,
        contactEmail: form.contactEmail,
        contactPhone: form.contactPhone,
        addressLine1: form.addressLine1,
        city: form.city,
        state: form.state,
        country: "India",
        taxId: form.taxId || undefined,
      });
      for (const f of idFiles) {
        await uploadPartnerDocument(profile.id, f.uri, f.name, f.mimeType ?? "image/jpeg", "ID_PROOF").catch(
          () => undefined
        );
      }
      for (const f of licenseFiles) {
        await uploadPartnerDocument(
          profile.id,
          f.uri,
          f.name,
          f.mimeType ?? "image/jpeg",
          "BUSINESS_LICENSE"
        ).catch(() => undefined);
      }
      setSubmitted(true);
    } catch {
      Toast.show({ type: "error", text1: "Registration failed", text2: "You may already have a partner profile" });
    } finally {
      setLoading(false);
    }
  };

  if (submitted) {
    return (
      <View style={[styles.root, { paddingTop: insets.top + spacing.xl }]}>
        <Text style={styles.display}>Application submitted</Text>
        <PartnerStatusTimeline />
        <Button label="Go to Dashboard" onPress={() => router.replace("/partner/(tabs)/dashboard" as never)} />
      </View>
    );
  }

  return (
    <KeyboardAvoidingView
      style={[styles.root, { paddingTop: insets.top }]}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
    >
      <View style={styles.topBar}>
        <Pressable onPress={() => (step > 0 ? setStep((s) => s - 1) : router.back())}>
          <Ionicons name="chevron-back" size={28} color={colors.primary} />
        </Pressable>
        <Text style={typography.headingM}>Partner onboarding</Text>
        <Pressable onPress={() => router.back()}>
          <Text style={{ color: colors.accent, ...typography.labelM }}>Cancel</Text>
        </Pressable>
      </View>
      <PartnerWizardProgress step={step} />

      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <Animated.View key={step} entering={SlideInRight.duration(280)} exiting={SlideOutLeft.duration(200)}>
          {step === 0 && (
            <>
              <Text style={styles.display}>What&apos;s your business?</Text>
              <BusinessTypeGrid value={partnerType} onChange={setPartnerType} />
            </>
          )}
          {step === 1 && (
            <>
              <Text style={styles.display}>Business details</Text>
              <View style={styles.formCard}>
                <Input label="Business Name" value={form.businessName} onChangeText={(t) => set("businessName", t)} />
                <Input label="Owner Name" value={form.ownerName} onChangeText={(t) => set("ownerName", t)} />
                <Input label="Phone" value={form.contactPhone} onChangeText={(t) => set("contactPhone", t)} keyboardType="phone-pad" />
                <Input label="Email" value={form.contactEmail} onChangeText={(t) => set("contactEmail", t)} autoCapitalize="none" />
                <Text style={[typography.labelM, { marginTop: spacing.md }]}>City</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.sm }}>
                  {PARTNER_CITIES.map((c) => (
                    <Pressable key={c} onPress={() => set("city", c)} style={[styles.cityChip, form.city === c && styles.cityOn]}>
                      <Text style={typography.labelM}>{c}</Text>
                    </Pressable>
                  ))}
                </ScrollView>
                <Text style={[typography.labelM, { marginTop: spacing.md }]}>State</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.sm }}>
                  {INDIAN_STATES.map((s) => (
                    <Pressable key={s} onPress={() => set("state", s)} style={[styles.cityChip, form.state === s && styles.cityOn]}>
                      <Text style={typography.labelM}>{s}</Text>
                    </Pressable>
                  ))}
                </ScrollView>
                <Input label="Full Address" value={form.addressLine1} onChangeText={(t) => set("addressLine1", t)} multiline style={{ minHeight: 72 }} />
                <Input label="GST Number (optional)" value={form.taxId} onChangeText={(t) => set("taxId", t)} />
                <Input label="License Number" value={form.licenseNumber} onChangeText={(t) => set("licenseNumber", t)} />
              </View>
            </>
          )}
          {step === 2 && (
            <>
              <Text style={styles.display}>Upload Documents</Text>
              <DocumentUploadCard
                title="Identity Proof"
                subtitle="Aadhaar / PAN / Passport"
                files={idFiles}
                onAdd={(f) => setIdFiles((p) => [...p, f])}
                onRemove={(id) => setIdFiles((p) => p.filter((x) => x.id !== id))}
              />
              <DocumentUploadCard
                title="Business License / Registration"
                subtitle="Shop act, FSSAI, or trade license"
                files={licenseFiles}
                onAdd={(f) => setLicenseFiles((p) => [...p, f])}
                onRemove={(id) => setLicenseFiles((p) => p.filter((x) => x.id !== id))}
              />
            </>
          )}
          {step === 3 && (
            <>
              <Text style={styles.display}>Review & Submit</Text>
              <View style={styles.summary}>
                <SummaryRow label="Business" value={`${partnerTypeLabel(partnerType)} — ${form.businessName}`} />
                <SummaryRow label="Owner" value={form.ownerName} />
                <SummaryRow label="Contact" value={`${form.contactPhone} · ${form.contactEmail}`} />
                <SummaryRow label="Location" value={`${form.city}, ${form.state}`} />
                <SummaryRow label="Documents" value={`${idFiles.length + licenseFiles.length} uploaded`} />
              </View>
              <Pressable style={styles.declare} onPress={() => setDeclared((d) => !d)}>
                <Ionicons name={declared ? "checkbox" : "square-outline"} size={24} color={colors.accent} />
                <Text style={[typography.bodyM, { flex: 1, marginLeft: spacing.sm }]}>
                  I confirm all information is accurate
                </Text>
              </Pressable>
            </>
          )}
        </Animated.View>
      </ScrollView>

      <View style={[styles.footer, { paddingBottom: insets.bottom + spacing.md }]}>
        {step < 3 ? (
          <Button label="Continue →" onPress={() => setStep((s) => s + 1)} />
        ) : (
          <Button label="Submit Application" onPress={submit} loading={loading} />
        )}
      </View>
    </KeyboardAvoidingView>
  );
}

function SummaryRow({ label, value }: { label: string; value: string }) {
  return (
    <View style={{ marginTop: spacing.md }}>
      <Text style={[typography.labelS, { color: colors.textMuted }]}>{label}</Text>
      <Text style={typography.bodyM}>{value}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  topBar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
  },
  scroll: { padding: spacing.lg, paddingBottom: 120 },
  display: { ...typography.displayM, color: colors.primary, fontFamily: "CormorantGaramond_600SemiBold" },
  formCard: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    borderWidth: 1,
    borderColor: colors.border,
    gap: spacing.sm,
  },
  cityChip: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    borderWidth: 1,
    borderColor: colors.border,
    marginRight: spacing.sm,
  },
  cityOn: { backgroundColor: colors.accentLight, borderColor: colors.accent },
  summary: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
  },
  declare: { flexDirection: "row", alignItems: "center", marginTop: spacing.xl },
  footer: { padding: spacing.lg, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border, backgroundColor: colors.surface },
});
