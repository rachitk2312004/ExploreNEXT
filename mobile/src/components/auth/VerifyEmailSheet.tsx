import { useCallback, useEffect, useMemo, useRef, useState, type ComponentProps } from "react";
import { StyleSheet, Text, View } from "react-native";
import BottomSheet, { BottomSheetBackdrop, BottomSheetView } from "@gorhom/bottom-sheet";
import Toast from "react-native-toast-message";
import * as Haptics from "expo-haptics";
import { verifyEmail, resendVerification } from "../../lib/api/auth";
import { Button } from "../ui/Button";
import { OtpInput } from "./OtpInput";
import { colors, spacing, typography } from "../../theme";

type Props = {
  email: string;
  visible: boolean;
  onClose: () => void;
  onVerified: () => void;
};

export function VerifyEmailSheet({ email, visible, onClose, onVerified }: Props) {
  const sheetRef = useRef<BottomSheet>(null);
  const snapPoints = useMemo(() => ["58%"], []);
  const [otp, setOtp] = useState("");
  const [error, setError] = useState(false);
  const [loading, setLoading] = useState(false);
  const [seconds, setSeconds] = useState(45);

  useEffect(() => {
    if (visible) {
      sheetRef.current?.expand();
      setOtp("");
      setError(false);
      setSeconds(45);
    } else {
      sheetRef.current?.close();
    }
  }, [visible]);

  useEffect(() => {
    if (!visible || seconds <= 0) return;
    const t = setInterval(() => setSeconds((s) => s - 1), 1000);
    return () => clearInterval(t);
  }, [visible, seconds]);

  const renderBackdrop = useCallback(
    (props: ComponentProps<typeof BottomSheetBackdrop>) => (
      <BottomSheetBackdrop {...props} disappearsOnIndex={-1} appearsOnIndex={0} opacity={0.5} />
    ),
    []
  );

  const confirm = async () => {
    if (otp.length !== 6) {
      setError(true);
      return;
    }
    setLoading(true);
    setError(false);
    try {
      await verifyEmail(email, otp);
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      onVerified();
      onClose();
    } catch {
      setError(true);
      Toast.show({ type: "error", text1: "Invalid code", text2: "Check the code and try again" });
    } finally {
      setLoading(false);
    }
  };

  const resend = async () => {
    if (seconds > 0) return;
    try {
      await resendVerification(email);
      setSeconds(45);
      Toast.show({ type: "success", text1: "Code sent", text2: "Check your inbox" });
    } catch {
      Toast.show({ type: "error", text1: "Could not resend code" });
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
        <Text style={styles.title}>Verify your email</Text>
        <Text style={styles.subtitle}>
          We sent a 6-digit code to {email}
        </Text>
        <View style={{ marginTop: spacing.xxl }}>
          <OtpInput value={otp} onChange={(v) => { setOtp(v); setError(false); }} error={error} />
        </View>
        <Text style={styles.resend} onPress={resend}>
          {seconds > 0 ? `Resend code in 0:${String(seconds).padStart(2, "0")}` : "Resend Code"}
        </Text>
        <View style={{ marginTop: spacing.xl }}>
          <Button label="Confirm" onPress={confirm} loading={loading} />
        </View>
      </BottomSheetView>
    </BottomSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { backgroundColor: colors.surface, borderTopLeftRadius: 20, borderTopRightRadius: 20 },
  handle: { backgroundColor: colors.borderStrong, width: 40 },
  content: { padding: spacing.xxl, paddingBottom: spacing.giant },
  title: { ...typography.headingL, color: colors.textPrimary, textAlign: "center" },
  subtitle: { ...typography.bodyM, color: colors.textSecondary, textAlign: "center", marginTop: spacing.sm },
  resend: {
    ...typography.labelM,
    color: colors.accent,
    textAlign: "center",
    marginTop: spacing.xl,
  },
});
