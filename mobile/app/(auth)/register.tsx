import { useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useForm, Controller } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import Toast from "react-native-toast-message";
import { Ionicons } from "@expo/vector-icons";
import { register as registerApi, type RegistrationRole } from "../../src/lib/api/auth";
import { PasswordInput } from "../../src/components/auth/PasswordInput";
import { PasswordStrength } from "../../src/components/auth/PasswordStrength";
import { PhoneInput } from "../../src/components/auth/PhoneInput";
import { RoleSelector } from "../../src/components/auth/RoleSelector";
import { VerifyEmailSheet } from "../../src/components/auth/VerifyEmailSheet";
import { Button, Card, Input } from "../../src/components/ui";
import { ScreenHeader } from "../../src/components/ui/ScreenHeader";
import { colors, spacing, typography } from "../../src/theme";

const schema = z
  .object({
    fullName: z.string().min(2, "Enter your full name"),
    email: z.string().email("Enter a valid email"),
    phoneNumber: z.string().regex(/^[0-9]{10}$/, "Enter a 10-digit phone number"),
    password: z.string().min(8, "At least 8 characters"),
    role: z.enum(["USER", "PARTNER"]),
    businessName: z.string().optional(),
    businessAddress: z.string().optional(),
    contactNumber: z.string().optional(),
  })
  .superRefine((data, ctx) => {
    if (data.role === "PARTNER") {
      if (!data.businessName) ctx.addIssue({ code: "custom", message: "Business name required", path: ["businessName"] });
      if (!data.businessAddress) ctx.addIssue({ code: "custom", message: "Address required", path: ["businessAddress"] });
      if (!data.contactNumber) ctx.addIssue({ code: "custom", message: "Contact required", path: ["contactNumber"] });
    }
  });

type FormValues = z.infer<typeof schema>;

export default function RegisterScreen() {
  const params = useLocalSearchParams<{ role?: string }>();
  const [loading, setLoading] = useState(false);
  const [verifyOpen, setVerifyOpen] = useState(false);
  const [registeredEmail, setRegisteredEmail] = useState("");

  const {
    control,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      fullName: "",
      email: "",
      phoneNumber: "",
      password: "",
      role: (params.role === "PARTNER" ? "PARTNER" : "USER") as RegistrationRole,
      businessName: "",
      businessAddress: "",
      contactNumber: "",
    },
  });

  const password = watch("password");
  const role = watch("role");

  const onSubmit = async (values: FormValues) => {
    setLoading(true);
    try {
      const res = await registerApi({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        phoneNumber: values.phoneNumber,
        countryCode: "+91",
        role: values.role,
        businessName: values.role === "PARTNER" ? values.businessName : undefined,
        businessType: values.role === "PARTNER" ? "HOTEL" : undefined,
        businessAddress: values.role === "PARTNER" ? values.businessAddress : undefined,
        contactNumber: values.role === "PARTNER" ? values.contactNumber : undefined,
      });
      if (!res.success) throw new Error(res.message);
      setRegisteredEmail(values.email);
      setVerifyOpen(true);
    } catch (e: unknown) {
      Toast.show({
        type: "error",
        text1: "Registration failed",
        text2: e instanceof Error ? e.message : "Try again",
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.flex}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
    >
      <View style={styles.headerWrap}>
        <ScreenHeader title="Create Account" />
        <Text style={styles.subtitle}>Join 50,000+ explorers</Text>
      </View>
      <ScrollView
        contentContainerStyle={styles.scroll}
        keyboardShouldPersistTaps="handled"
        showsVerticalScrollIndicator={false}
      >

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>Personal Info</Text>
          <Controller
            control={control}
            name="fullName"
            render={({ field: { onChange, onBlur, value } }) => (
              <Input label="Full Name" leftIcon="person-outline" value={value} onChangeText={onChange} onBlur={onBlur} error={errors.fullName?.message} />
            )}
          />
          <Controller
            control={control}
            name="email"
            render={({ field: { onChange, onBlur, value } }) => (
              <Input label="Email" leftIcon="mail-outline" autoCapitalize="none" keyboardType="email-address" value={value} onChangeText={onChange} onBlur={onBlur} error={errors.email?.message} style={{ marginTop: spacing.md }} />
            )}
          />
          <Controller
            control={control}
            name="phoneNumber"
            render={({ field: { onChange, value } }) => (
              <View style={{ marginTop: spacing.md }}>
                <PhoneInput value={value} onChangeText={onChange} error={errors.phoneNumber?.message} />
              </View>
            )}
          />
          <Controller
            control={control}
            name="password"
            render={({ field: { onChange, onBlur, value } }) => (
              <View style={{ marginTop: spacing.md }}>
                <PasswordInput label="Password" value={value} onChangeText={onChange} onBlur={onBlur} error={errors.password?.message} />
                <PasswordStrength password={value} />
              </View>
            )}
          />
        </Card>

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>You are a...</Text>
          <Controller
            control={control}
            name="role"
            render={({ field: { onChange, value } }) => (
              <RoleSelector value={value} onChange={onChange} />
            )}
          />
        </Card>

        {role === "PARTNER" ? (
          <Card style={styles.card}>
            <Text style={styles.cardTitle}>Business details</Text>
            <Controller
              control={control}
              name="businessName"
              render={({ field: { onChange, value } }) => (
                <Input label="Business name" value={value} onChangeText={onChange} error={errors.businessName?.message} />
              )}
            />
            <Controller
              control={control}
              name="businessAddress"
              render={({ field: { onChange, value } }) => (
                <Input label="Business address" value={value} onChangeText={onChange} error={errors.businessAddress?.message} style={{ marginTop: spacing.md }} />
              )}
            />
            <Controller
              control={control}
              name="contactNumber"
              render={({ field: { onChange, value } }) => (
                <Input label="Contact number" keyboardType="phone-pad" value={value} onChangeText={onChange} error={errors.contactNumber?.message} style={{ marginTop: spacing.md }} />
              )}
            />
          </Card>
        ) : null}

        <View style={{ marginTop: spacing.lg }}>
          <Button label="Create My Account" onPress={handleSubmit(onSubmit)} loading={loading} />
        </View>

        <Pressable onPress={() => router.push("/(auth)/login")} style={styles.signIn}>
          <Text style={styles.signInText}>
            Already have an account? <Text style={{ color: colors.accent }}>Sign In</Text>
          </Text>
        </Pressable>
      </ScrollView>

      <VerifyEmailSheet
        email={registeredEmail}
        visible={verifyOpen}
        onClose={() => setVerifyOpen(false)}
        onVerified={() => {
          Toast.show({ type: "success", text1: "Email verified!", text2: "Sign in to continue" });
          router.replace("/(auth)/login");
        }}
      />
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: colors.bg },
  scroll: { paddingHorizontal: spacing.lg, paddingBottom: spacing.giant },
  headerWrap: { marginBottom: spacing.sm },
  subtitle: { ...typography.bodyS, color: colors.textSecondary, textAlign: "center", marginTop: -spacing.md, marginBottom: spacing.lg },
  card: { marginBottom: spacing.lg },
  cardTitle: { ...typography.headingS, color: colors.primary, marginBottom: spacing.lg },
  signIn: { marginTop: spacing.xl, alignItems: "center" },
  signInText: { ...typography.labelM, color: colors.textSecondary },
});
