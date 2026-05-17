import { Stack } from "expo-router";
import { colors } from "../../src/theme";

export default function FeedStackLayout() {
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: colors.bg } }}>
      <Stack.Screen name="create" options={{ presentation: "modal", animation: "slide_from_bottom" }} />
      <Stack.Screen name="detail" options={{ presentation: "fullScreenModal", animation: "slide_from_bottom" }} />
    </Stack>
  );
}
