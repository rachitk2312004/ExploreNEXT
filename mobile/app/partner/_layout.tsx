import { Stack } from "expo-router";
import { colors } from "../../src/theme";

export default function PartnerRootLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: colors.bg } }}>
      <Stack.Screen name="index" />
      <Stack.Screen name="onboard" options={{ animation: "slide_from_bottom", presentation: "modal" }} />
      <Stack.Screen name="finance" />
      <Stack.Screen name="(tabs)" />
    </Stack>
  );
}
