import { View, Text, Pressable } from "react-native";
import { router } from "expo-router";
import { useAuth } from "../../src/store/auth";
import { logoutCurrentSession } from "../../src/lib/api";

export default function HomeScreen() {
  const user = useAuth((s) => s.user);

  const logout = async () => {
    await logoutCurrentSession();
    useAuth.getState().setUser(null);
    router.replace("/(auth)/login");
  };

  return (
    <View style={{ flex: 1, backgroundColor: "#020617", padding: 24 }}>
      <Text style={{ color: "#fff", fontSize: 24, fontWeight: "700" }}>Hi, {user?.fullName}</Text>
      <Text style={{ color: "#94a3b8", marginTop: 8 }}>Plan your next adventure</Text>
      <Pressable onPress={() => router.push("/(app)/explore")} style={{ marginTop: 24, padding: 16, backgroundColor: "#1e293b", borderRadius: 12 }}>
        <Text style={{ color: "#22d3ee" }}>Explore places</Text>
      </Pressable>
      <Pressable onPress={() => router.push("/(app)/trips")} style={{ marginTop: 12, padding: 16, backgroundColor: "#1e293b", borderRadius: 12 }}>
        <Text style={{ color: "#22d3ee" }}>Plan a trip</Text>
      </Pressable>
      <Pressable onPress={() => router.push("/(app)/bookings")} style={{ marginTop: 12, padding: 16, backgroundColor: "#1e293b", borderRadius: 12 }}>
        <Text style={{ color: "#22d3ee" }}>Book stays & rentals</Text>
      </Pressable>
      <Pressable onPress={() => router.push("/(app)/feed")} style={{ marginTop: 12, padding: 16, backgroundColor: "#1e293b", borderRadius: 12 }}>
        <Text style={{ color: "#22d3ee" }}>Travel community feed</Text>
      </Pressable>
      <Pressable onPress={() => router.push("/(app)/profile")} style={{ marginTop: 12, padding: 16, backgroundColor: "#1e293b", borderRadius: 12 }}>
        <Text style={{ color: "#22d3ee" }}>Complete profile</Text>
      </Pressable>
      <Pressable onPress={logout} style={{ marginTop: 16 }}>
        <Text style={{ color: "#64748b" }}>Log out</Text>
      </Pressable>
    </View>
  );
}
