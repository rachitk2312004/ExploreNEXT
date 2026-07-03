import { Stack } from "expo-router";
import { colors } from "../../src/theme";

export default function BookingsLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: colors.bg } }}>
      <Stack.Screen name="stays" />
      <Stack.Screen name="[inventoryId]/rooms" />
      <Stack.Screen name="checkout" />
      <Stack.Screen name="success" options={{ animation: "fade" }} />
      <Stack.Screen name="history" />
      <Stack.Screen name="my/index" />
      <Stack.Screen name="[id]" />
    </Stack>
  );
}
