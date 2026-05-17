import { useEffect } from "react";
import { ActivityIndicator, View } from "react-native";
import { router } from "expo-router";
import { useAuth } from "../../src/store/auth";
import { isAdminRole } from "../../src/constants/partner";
import { colors } from "../../src/theme";

export default function AdminIndex() {
  const user = useAuth((s) => s.user);

  useEffect(() => {
    if (!user) {
      router.replace("/(auth)/login");
      return;
    }
    if (!isAdminRole(user.roles)) {
      router.replace("/(app)/explore");
      return;
    }
    router.replace("/admin/(tabs)/dashboard" as never);
  }, [user]);

  return (
    <View style={{ flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: colors.bg }}>
      <ActivityIndicator color={colors.accent} />
    </View>
  );
}
