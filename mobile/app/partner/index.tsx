import { useEffect, useState } from "react";
import { ActivityIndicator, View } from "react-native";
import { router } from "expo-router";
import { getPartnerProfile } from "../../src/lib/api/bookings";
import { useAuth } from "../../src/store/auth";
import { isPartnerRole } from "../../src/constants/partner";
import { colors } from "../../src/theme";

export default function PartnerIndex() {
  const user = useAuth((s) => s.user);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    (async () => {
      if (!user) {
        router.replace("/(auth)/login");
        return;
      }
      if (!isPartnerRole(user.roles)) {
        router.replace("/partner/onboard" as never);
        return;
      }
      try {
        const profile = await getPartnerProfile();
        if (!profile || profile.status === "REJECTED") {
          router.replace("/partner/onboard" as never);
        } else {
          router.replace("/partner/(tabs)/dashboard" as never);
        }
      } catch {
        router.replace("/partner/onboard" as never);
      } finally {
        setLoading(false);
      }
    })();
  }, [user]);

  return (
    <View style={{ flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: colors.bg }}>
      <ActivityIndicator color={colors.accent} />
    </View>
  );
}
