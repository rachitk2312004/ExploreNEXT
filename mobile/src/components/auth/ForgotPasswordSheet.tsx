import { useCallback, useEffect, useMemo, useRef, useState, type ComponentProps } from "react";
import { StyleSheet, Text, View } from "react-native";
import BottomSheet, { BottomSheetBackdrop, BottomSheetView } from "@gorhom/bottom-sheet";
import LottieView from "lottie-react-native";
import Toast from "react-native-toast-message";
import * as Haptics from "expo-haptics";
import { forgotPassword, resetPassword } from "../../lib/api/auth";
import { Button } from "../ui/Button";
import { Input } from "../ui/Input";
import { PasswordInput } from "./PasswordInput";
import { OtpInput } from "./OtpInput";
import { PasswordStrength } from "./PasswordStrength";
import { colors, spacing, typography } from "../../theme";

type Step = "email" | "code" | "password" | "success";

type Props = {
  visible: boolean;
  onClose: () => void;
  onSuccess: () => void;
};

export function ForgotPasswordSheet({ visible, onClose, onSuccess }: Props) {
  const sheetRef = useRef<BottomSheet>(null);
  const snapPoints = useMemo(() => ["70%"], []);
  const [step, setStep] = useState<Step>("email");
  const [email, setEmail] = useState("");
  const [token, setToken] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [loading, setLoading] = useState(false);
  const [otpError, setOtpError] = useState(false);

  useEffect(() => {
    if (visible) {
      sheetRef.current?.expand();
    } else {
      sheetRef.current?.close();
      setTimeout(() => {
        setStep("email");
        setEmail("");
        setToken("");
        setPassword("");
        setConfirm("");
      }, 300);
    }
  }, [visible]);

  const renderBackdrop = useCallback(
    (props: ComponentProps<typeof BottomSheetBackdrop>) => (
      <BottomSheetBackdrop {...props} disappearsOnIndex={-1} appearsOnIndex={0} opacity={0.5} />
    ),
    []
  );

  const sendEmail = async () => {
    if (!email.includes("@")) {
      Toast.show({ type: "error", text1: "Enter a valid email" });
      return;
    }
    setLoading(true);
    try {
      await forgotPassword(email);
      setStep("code");
    } catch {
      Toast.show({ type: "error", text1: "Could not send reset email" });
    } finally {
      setLoading(false);
    }
  };

  const continueCode = () => {
    if (token.trim().length < 6) {
      setOtpError(true);
      return;
    }
    setOtpError(false);
    setStep("password");
  };

  const submitPassword = async () => {
    if (password.length < 8 || password !== confirm) {
      Toast.show({ type: "error", text1: "Passwords must match (min 8 chars)" });
      return;
    }
    setLoading(true);
    try {
      await resetPassword(token.trim(), password);
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      setStep("success");
    } catch {
      Toast.show({ type: "error", text1: "Reset failed", text2: "Code may have expired" });
    } finally {
      setLoading(false);
    }
  };

  return (
    <BottomSheet
      ref={sheetRef}
      index={visible ? 0 : -1}
      snapPoints={snapPoints}
      enablePanDownToClose
      onClose={onClose}
      backdropComponent={renderBackdrop}
      handleIndicatorStyle={styles.handle}
      backgroundStyle={styles.sheet}
    >
      <BottomSheetView style={styles.content}>
        {step === "email" && (
          <>
            <Text style={styles.title}>Forgot password?</Text>
            <Text style={styles.subtitle}>We&apos;ll email you a reset code</Text>
            <Input label="Email" leftIcon="mail-outline" value={email} onChangeText={setEmail} autoCapitalize="none" keyboardType="email-address" style={{ marginTop: spacing.xl }} />
            <View style={{ marginTop: spacing.xxl }}>
              <Button label="Send OTP" onPress={sendEmail} loading={loading} />
            </View>
          </>
        )}
        {step === "code" && (
          <>
            <Text style={styles.title}>Enter reset code</Text>
            <Text style={styles.subtitle}>From the email sent to {email}</Text>
            <View style={{ marginTop: spacing.xl }}>
              <OtpInput
                value={token.length <= 6 ? token : token.slice(0, 6)}
                onChange={(v) => {
                  if (token.length <= 6) setToken(v);
                }}
                error={otpError}
              />
            </View>
            <Input
              label="Or paste full code from email link"
              value={token}
              onChangeText={setToken}
              style={{ marginTop: spacing.lg }}
            />
            <View style={{ marginTop: spacing.xl }}>
              <Button label="Continue" onPress={continueCode} />
            </View>
          </>
        )}
        {step === "password" && (
          <>
            <Text style={styles.title}>New password</Text>
            <PasswordInput label="New password" value={password} onChangeText={setPassword} style={{ marginTop: spacing.lg }} />
            <PasswordStrength password={password} />
            <PasswordInput label="Confirm password" value={confirm} onChangeText={setConfirm} style={{ marginTop: spacing.md }} />
            <View style={{ marginTop: spacing.xxl }}>
              <Button label="Reset Password" onPress={submitPassword} loading={loading} />
            </View>
          </>
        )}
        {step === "success" && (
          <View style={styles.success}>
            <LottieView
              autoPlay
              loop={false}
              style={{ width: 120, height: 120 }}
              source={{
                uri: "https://assets10.lottiefiles.com/packages/lf20_jbrw3hcz.json",
              }}
            />
            <Text style={styles.title}>Password updated!</Text>
            <View style={{ marginTop: spacing.xl, width: "100%" }}>
              <Button
                label="Back to Sign In"
                variant="ghost"
                onPress={() => {
                  onSuccess();
                  onClose();
                }}
              />
            </View>
          </View>
        )}
      </BottomSheetView>
    </BottomSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { backgroundColor: colors.surface, borderTopLeftRadius: 20, borderTopRightRadius: 20 },
  handle: { backgroundColor: colors.borderStrong, width: 40 },
  content: { padding: spacing.xxl, paddingBottom: spacing.giant },
  title: { ...typography.headingL, color: colors.textPrimary },
  subtitle: { ...typography.bodyM, color: colors.textSecondary, marginTop: spacing.xs },
  success: { alignItems: "center" },
});
