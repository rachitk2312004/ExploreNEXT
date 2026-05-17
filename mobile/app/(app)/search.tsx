import { useEffect } from "react";
import { ActivityIndicator, View } from "react-native";
import { router } from "expo-router";
import { usePlacesStore } from "../../src/store/places";
import { colors } from "../../src/theme";

/** Search tab redirects to the full place list experience. */
export default function SearchTabRedirect() {
  const city = usePlacesStore((s) => s.city);

  useEffect(() => {
    router.replace({
      pathname: "/places/list",
      params: { city },
    } as never);
  }, [city]);

  return (
    <View style={{ flex: 1, backgroundColor: colors.bg, alignItems: "center", justifyContent: "center" }}>
      <ActivityIndicator color={colors.accent} />
    </View>
  );
}
