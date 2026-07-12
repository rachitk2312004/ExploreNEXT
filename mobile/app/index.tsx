import { useEffect, useState } from "react";
import { StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { LinearGradient } from "expo-linear-gradient";
import { StatusBar } from "expo-status-bar";
import { router } from "expo-router";
import Animated, { FadeIn, FadeInDown, FadeInUp, ZoomIn } from "react-native-reanimated";
import * as SecureStore from "expo-secure-store";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { CompassLogo } from "../src/components/icons/CompassLogo";
import { Button } from "../src/components/ui/Button";
import { AnimatedPressable } from "../src/components/ui/AnimatedPressable";
import { SPLASH_BG } from "../src/constants/images";
import { useAuth } from "../src/store/auth";
import { getMe } from "../src/lib/api";
import { refreshAuthSession } from "../src/lib/api/refresh";
import { isPartnerRole } from "../src/constants/partner";
import { colors, spacing, typography } from "../src/theme";
import { registerForPushNotifications } from "../src/services/push-notifications";
import { useAppMode } from "../src/store/app-mode";
import { cacheSet, CacheKeys } from "../src/lib/mmkv";

export default function SplashScreen() {
  const insets = useSafeAreaInsets();
  const { setUser } = useAuth();
  const [bootstrapped, setBootstrapped] = useState(false);

  useEffect(() => {
    useAppMode.getState().hydrate();
    (async () => {
      const token = await SecureStore.getItemAsync("accessToken");
      if (token) {
        try {
          // Prefer refreshed JWT so SUBSCRIBED_USER matches backend entitlement
          const refreshed = await refreshAuthSession();
          const res = refreshed ? { data: refreshed } : await getMe();
          setUser(res.data);
          cacheSet(CacheKeys.profile, res.data);
          void registerForPushNotifications();
          // Soft prompt only — profile completion is optional
          if (isPartnerRole(res.data.roles)) {
            router.replace("/partner" as never);
            return;
          }
          router.replace("/(app)/explore");
          return;
        } catch {
          /* show splash CTAs */
        }
      }
      setBootstrapped(true);
    })();
  }, [setUser]);

  if (!bootstrapped) {
    return (
      <View style={styles.boot}>
        <Image source={{ uri: SPLASH_BG }} style={StyleSheet.absoluteFill} contentFit="cover" />
        <LinearGradient colors={["transparent", "rgba(26,60,94,0.85)"]} style={StyleSheet.absoluteFill} />
      </View>
    );
  }

  return (
    <View style={styles.root}>
      <StatusBar style="light" />
      <Image source={{ uri: SPLASH_BG }} style={StyleSheet.absoluteFill} contentFit="cover" />
      <LinearGradient
        colors={["rgba(26,60,94,0.15)", "rgba(26,60,94,0.85)"]}
        style={StyleSheet.absoluteFill}
      />

      <View style={[styles.center, { paddingTop: insets.top + spacing.huge }]}>
        <Animated.View entering={ZoomIn.duration(600).springify()}>
          <CompassLogo size={88} />
        </Animated.View>
        <Animated.Text entering={FadeIn.delay(200).duration(400)} style={styles.title}>
          Explore Next
        </Animated.Text>
        <Animated.Text entering={FadeIn.delay(350).duration(400)} style={styles.tagline}>
          Your next adventure, intelligently planned
        </Animated.Text>
      </View>

      <Animated.View
        entering={FadeInUp.delay(800).duration(400)}
        style={[styles.bottom, { paddingBottom: insets.bottom + spacing.xl }]}
      >
        <Button label="Start Exploring" onPress={() => router.push("/(auth)/register")} />
        <View style={{ marginTop: spacing.md }}>
          <Button label="Sign in" variant="ghost" onPress={() => router.push("/(auth)/login")} />
        </View>
        <AnimatedPressable
          onPress={() => router.push({ pathname: "/(auth)/register", params: { role: "PARTNER" } } as never)}
          scaleTo={0.98}
          style={{ marginTop: spacing.lg }}
        >
          <Text style={styles.partnerLink}>Partner with Us →</Text>
        </AnimatedPressable>
      </Animated.View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  boot: { flex: 1 },
  center: { flex: 1, alignItems: "center", paddingHorizontal: spacing.xxl },
  title: {
    ...typography.displayXL,
    color: colors.textInverse,
    textAlign: "center",
    marginTop: spacing.xl,
  },
  tagline: {
    ...typography.bodyL,
    color: "rgba(255,255,255,0.8)",
    textAlign: "center",
    marginTop: spacing.md,
    maxWidth: 300,
  },
  bottom: { paddingHorizontal: spacing.xxl },
  partnerLink: {
    ...typography.labelM,
    color: colors.textInverse,
    textAlign: "center",
  },
});
