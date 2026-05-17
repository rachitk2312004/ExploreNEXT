import { Stack } from "expo-router";
import { colors } from "../../../src/theme";

export default function TripDetailLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: colors.bg } }}>
      <Stack.Screen name="index" />
      <Stack.Screen name="emergency" options={{ animation: "slide_from_bottom" }} />
    </Stack>
  );
}
