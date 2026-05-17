import { useState, useEffect } from "react";
import { View, Text, TextInput, Pressable, ActivityIndicator, Alert } from "react-native";
import { useLocalSearchParams, router } from "expo-router";
import axios from "axios";
import { getAccessToken } from "../../src/lib/api";

const API = process.env.EXPO_PUBLIC_BOOKING_API_URL ?? "http://localhost:8083";

export default function BookingDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [item, setItem] = useState<Record<string, unknown> | null>(null);
  const [checkIn, setCheckIn] = useState("2026-06-01T10:00:00");
  const [checkOut, setCheckOut] = useState("2026-06-03T10:00:00");
  const [loading, setLoading] = useState(true);

  const load = async () => {
    const { data } = await axios.get(`${API}/api/v1/inventories/${id}`);
    setItem(data.data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, [id]);

  const book = async () => {
    const token = await getAccessToken();
    if (!token) {
      Alert.alert("Log in required");
      return;
    }
    const headers = { Authorization: `Bearer ${token}` };
    const { data: reserved } = await axios.post(
      `${API}/api/v1/bookings/reserve`,
      { inventoryId: id, checkIn: new Date(checkIn).toISOString(), checkOut: new Date(checkOut).toISOString(), guestCount: 2 },
      { headers }
    );
    await axios.post(
      `${API}/api/v1/bookings/${reserved.data.id}/confirm`,
      { paymentMethod: "MOCK", transactionRef: `MOB-${Date.now()}` },
      { headers }
    );
    router.push("/bookings/history" as never);
  };

  if (loading || !item) {
    return (
      <View style={{ flex: 1, backgroundColor: "#020617", justifyContent: "center" }}>
        <ActivityIndicator color="#06b6d4" />
      </View>
    );
  }

  return (
    <View style={{ flex: 1, backgroundColor: "#020617", padding: 16, paddingTop: 48 }}>
      <Text style={{ color: "#fff", fontSize: 22, fontWeight: "700" }}>{item.name as string}</Text>
      <Text style={{ color: "#94a3b8", marginTop: 8 }}>{item.city as string}</Text>
      <Text style={{ color: "#22d3ee", marginTop: 8, fontSize: 20 }}>₹{item.basePrice as number}</Text>
      <TextInput
        value={checkIn}
        onChangeText={setCheckIn}
        placeholder="Check-in ISO"
        placeholderTextColor="#64748b"
        style={{ marginTop: 20, borderWidth: 1, borderColor: "#334155", borderRadius: 12, padding: 12, color: "#fff" }}
      />
      <TextInput
        value={checkOut}
        onChangeText={setCheckOut}
        placeholder="Check-out ISO"
        placeholderTextColor="#64748b"
        style={{ marginTop: 12, borderWidth: 1, borderColor: "#334155", borderRadius: 12, padding: 12, color: "#fff" }}
      />
      <Pressable onPress={book} style={{ marginTop: 24, backgroundColor: "#06b6d4", padding: 16, borderRadius: 12 }}>
        <Text style={{ color: "#fff", textAlign: "center", fontWeight: "600" }}>Reserve & confirm</Text>
      </Pressable>
    </View>
  );
}
