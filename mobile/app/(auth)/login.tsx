import { useEffect, useState } from "react";
import {
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Switch,
  Text,
  View,
} from "react-native";
import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { Link, router } from "expo-router";
import { useForm, Controller } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import AsyncStorage from "@react-native-async-storage/async-storage";
import Toast from "react-native-toast-message";
import * as Haptics from "expo-haptics";
import { login, saveTokens } from "../../src/lib/api";
import { registerForPushNotifications } from "../../src/services/push-notifications";
import { useAuth } from "../../src/store/auth";
import { isPartnerRole } from "../../src/constants/partner";
import { ForgotPasswordSheet } from "../../src/components/auth/ForgotPasswordSheet";
import { GoogleSignInButton } from "../../src/components/auth/GoogleSignInButton";
import { PasswordInput } from "../../src/components/auth/PasswordInput";
import { Button, Input } from "../../src/components/ui";
import { LOGIN_HERO } from "../../src/constants/images";
import { colors, radii, spacing, typography } from "../../src/theme";

const REMEMBER_KEY = "explorenext_remember_email";

const schema = z.object({
  email: z.string().email("Enter a valid email"),
  password: z.string().min(6, "Password required"),
});

type FormValues = z.infer<typeof schema>;

export default function LoginScreen() {
  const setUser = useAuth((s) => s.setUser);
  const rememberEmail = useAuth((s) => s.rememberEmail);
  const setRememberEmail = useAuth((s) => s.setRememberEmail);
  const [loading, setLoading] = useState(false);
  const [remember, setRemember] = useState(true);
  const [forgotOpen, setForgotOpen] = useState(false);

  const { control, handleSubmit, setValue } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { email: rememberEmail ?? "", password: "" },
  });

  useEffect(() => {
    (async () => {
      const saved = await AsyncStorage.getItem(REMEMBER_KEY);
      if (saved) {
        setValue("email", saved);
        setRememberEmail(saved);
      }
    })();
  }, [setValue, setRememberEmail]);

  const onLogin = async (values: FormValues) => {
    setLoading(true);
    try {
      const res = await login(values.email, values.password);
      if (!res.success) throw new Error(res.message);
      await saveTokens(res.data.accessToken, res.data.refreshToken);
      setUser(res.data.user);
      void registerForPushNotifications();
      if (remember) {
        await AsyncStorage.setItem(REMEMBER_KEY, values.email);
        setRememberEmail(values.email);
      } else {
        await AsyncStorage.removeItem(REMEMBER_KEY);
        setRememberEmail(null);
      }
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      if (!res.data.user.profileCompleted) {
        router.replace("/profile/onboarding" as never);
      } else if (isPartnerRole(res.data.user.roles)) {
        // PARTNER users land on /partner which checks onboarding status and redirects
        // to /partner/onboard (not yet started) or /partner/(tabs)/dashboard (approved)
        router.replace("/partner" as never);
      } else {
        router.replace("/(app)/explore");
      }
    } catch (e: unknown) {
      Toast.show({
        type: "error",
        text1: "Sign in failed",
        text2: e instanceof Error ? e.message : "Check credentials",
      });
    } finally {
      setLoading(false);
    }
  };

  const heroHeight = 240;

  return (
    <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined}>
      <ScrollView bounces={false} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
        <View style={{ height: heroHeight }}>
          <Image source={{ uri: LOGIN_HERO }} style={StyleSheet.absoluteFill} contentFit="cover" />
          <LinearGradient
            colors={["transparent", "rgba(26,60,94,0.75)"]}
            style={StyleSheet.absoluteFill}
          />
          <Text style={[styles.heroTitle, { bottom: spacing.xl }]}>Welcome back</Text>
        </View>

        <View style={styles.formSheet}>
          <Text style={styles.heading}>Sign In</Text>

          <Controller
            control={control}
            name="email"
            render={({ field: { onChange, onBlur, value } }) => (
              <Input label="Email" leftIcon="mail-outline" autoCapitalize="none" keyboardType="email-address" value={value} onChangeText={onChange} onBlur={onBlur} />
            )}
          />
          <Controller
            control={control}
            name="password"
            render={({ field: { onChange, onBlur, value } }) => (
              <PasswordInput label="Password" value={value} onChangeText={onChange} onBlur={onBlur} style={{ marginTop: spacing.md }} />
            )}
          />

          <View style={styles.row}>
            <View style={styles.remember}>
              <Switch
                value={remember}
                onValueChange={setRemember}
                trackColor={{ false: colors.border, true: colors.accent }}
                thumbColor={colors.surface}
              />
              <Text style={styles.rememberLabel}>Remember Me</Text>
            </View>
            <Pressable onPress={() => setForgotOpen(true)}>
              <Text style={styles.forgot}>Forgot Password?</Text>
            </Pressable>
          </View>

          <View style={{ marginTop: spacing.xxl }}>
            <Button label="Sign In" onPress={handleSubmit(onLogin)} loading={loading} />
          </View>

          <View style={{ marginTop: spacing.lg }}>
            <GoogleSignInButton />
          </View>

          <Link href="/(auth)/register" style={styles.link}>
            Create account
          </Link>
        </View>
      </ScrollView>

      <ForgotPasswordSheet
        visible={forgotOpen}
        onClose={() => setForgotOpen(false)}
        onSuccess={() => setForgotOpen(false)}
      />
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: colors.bg },
  heroTitle: {
    position: "absolute",
    left: spacing.lg,
    ...typography.displayL,
    color: colors.textInverse,
  },
  formSheet: {
    marginTop: -radii.xxl,
    backgroundColor: colors.bg,
    borderTopLeftRadius: radii.xxl,
    borderTopRightRadius: radii.xxl,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.xxl,
    paddingBottom: spacing.giant,
  },
  heading: { ...typography.headingL, color: colors.textPrimary, marginBottom: spacing.lg },
  row: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    marginTop: spacing.lg,
  },
  remember: { flexDirection: "row", alignItems: "center", gap: spacing.sm },
  rememberLabel: { ...typography.bodyS, color: colors.textSecondary },
  forgot: { ...typography.labelM, color: colors.accent },
  link: {
    ...typography.bodyM,
    color: colors.accent,
    textAlign: "center",
    marginTop: spacing.xl,
  },
});
