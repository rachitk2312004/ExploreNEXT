import { useEffect } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import Toast from "react-native-toast-message";
import { router } from "expo-router";
import { googleAuth, saveTokens } from "../../lib/api";
import { useGoogleAuthRequest } from "../../lib/auth/google-sign-in";
import { useAuth } from "../../store/auth";
import { isPartnerRole } from "../../constants/partner";
import { colors, radii, spacing, typography } from "../../theme";

export function GoogleSignInButton() {
  const setUser = useAuth((s) => s.setUser);
  const [request, response, promptAsync] = useGoogleAuthRequest();

  useEffect(() => {
    if (response?.type !== "success") return;
    const idToken = response.params.id_token;
    if (!idToken) return;

    (async () => {
      try {
        const res = await googleAuth(idToken);
        if (!res.success) throw new Error(res.message);
        await saveTokens(res.data.accessToken, res.data.refreshToken);
        setUser(res.data.user);
        if (!res.data.user.profileCompleted) {
          router.replace("/profile/onboarding" as never);
        } else if (isPartnerRole(res.data.user.roles)) {
          router.replace("/partner" as never);
        } else {
          router.replace("/(app)/explore");
        }
      } catch (e: unknown) {
        Toast.show({
          type: "error",
          text1: "Google sign-in failed",
          text2: e instanceof Error ? e.message : "Try again",
        });
      }
    })();
  }, [response, setUser]);

  const disabled = !request;

  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel="Continue with Google"
      disabled={disabled}
      onPress={() => void promptAsync()}
      style={[styles.btn, disabled && styles.disabled]}
    >
      <View style={styles.icon}>
        <Text style={styles.g}>G</Text>
      </View>
      <Text style={styles.label}>Continue with Google</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  btn: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: spacing.md,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.lg,
  },
  disabled: { opacity: 0.5 },
  icon: {
    width: 22,
    height: 22,
    borderRadius: 11,
    backgroundColor: "#fff",
    alignItems: "center",
    justifyContent: "center",
    borderWidth: 1,
    borderColor: colors.border,
  },
  g: { fontWeight: "700", color: "#4285F4", fontSize: 14 },
  label: { ...typography.labelM, color: colors.textPrimary },
});
