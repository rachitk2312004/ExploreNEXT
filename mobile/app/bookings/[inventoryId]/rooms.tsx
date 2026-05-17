import { useEffect, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { getInventory, reserveBooking, type InventoryDetail } from "../../../src/lib/api/bookings";
import { formatInr } from "../../../src/lib/trips/format";
import { useBookingDraft } from "../../../src/store/booking-draft";
import { Button, ScreenHeader } from "../../../src/components/ui";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

const ROOM_VARIANTS = [
  { name: "Standard Double", beds: 1, guests: 2, priceMul: 1 },
  { name: "Deluxe Twin", beds: 2, guests: 2, priceMul: 1.2 },
  { name: "Mountain Suite", beds: 1, guests: 3, priceMul: 1.55 },
];

export default function RoomTypeSelectionScreen() {
  const insets = useSafeAreaInsets();
  const { inventoryId, checkIn, checkOut, guests, tripId } = useLocalSearchParams<{
    inventoryId: string;
    checkIn?: string;
    checkOut?: string;
    guests?: string;
    tripId?: string;
  }>();
  const draft = useBookingDraft();
  const [hotel, setHotel] = useState<InventoryDetail | null>(null);
  const [selected, setSelected] = useState(0);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!inventoryId) return;
    void getInventory(inventoryId).then(setHotel);
  }, [inventoryId]);

  const base = hotel?.basePrice ?? draft.unitPrice ?? 1800;
  const nights = draft.nights || 1;

  const reserve = async () => {
    if (!inventoryId || !checkIn || !checkOut) return;
    setLoading(true);
    try {
      const room = ROOM_VARIANTS[selected];
      const booking = await reserveBooking({
        inventoryId,
        checkIn,
        checkOut,
        guestCount: Number(guests) || 2,
        notes: room.name,
      });
      draft.setContext({
        bookingId: booking.id,
        roomName: room.name,
        unitPrice: Math.round(base * room.priceMul),
      });
      router.push({
        pathname: "/bookings/checkout",
        params: {
          bookingId: booking.id,
          amount: String(booking.totalAmount),
          title: `${hotel?.name ?? "Hotel"} · ${room.name}`,
          tripId: tripId ?? "",
        },
      } as never);
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <ScreenHeader title={hotel?.name ?? "Select room"} />
      <ScrollView contentContainerStyle={{ padding: spacing.lg, paddingBottom: 100 }}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginBottom: spacing.lg }}>
          {[hotel?.thumbnailUrl, hotel?.thumbnailUrl, hotel?.thumbnailUrl].map((uri, i) => (
            <Image
              key={i}
              source={{ uri: uri ?? "https://images.unsplash.com/photo-1566073771259-6a8506099945?w=400" }}
              style={styles.stripImg}
              contentFit="cover"
            />
          ))}
        </ScrollView>
        <Text style={[typography.bodyS, { color: colors.textSecondary }]}>⭐ 4.6 · {hotel?.city}</Text>

        {ROOM_VARIANTS.map((room, i) => {
          const price = Math.round(base * room.priceMul);
          const on = selected === i;
          return (
            <Pressable key={room.name} onPress={() => setSelected(i)} style={[styles.roomCard, on && styles.roomOn]}>
              <Image
                source={{ uri: hotel?.thumbnailUrl ?? "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?w=200" }}
                style={styles.roomImg}
                contentFit="cover"
              />
              <View style={{ flex: 1 }}>
                <Text style={typography.headingS}>{room.name}</Text>
                <Text style={[typography.bodyS, { color: colors.textSecondary }]}>
                  {room.beds} bed · up to {room.guests} guests
                </Text>
                <Text style={styles.amenities}>WiFi · AC · Geyser</Text>
                <Text style={[typography.monoM, { color: colors.accent, marginTop: spacing.sm }]}>
                  {formatInr(price)}/night
                </Text>
              </View>
              <Button
                label={on ? "Selected" : "Select"}
                variant={on ? "primary" : "ghost"}
                fullWidth={false}
                onPress={() => setSelected(i)}
                style={{ alignSelf: "center", minWidth: 88 }}
              />
            </Pressable>
          );
        })}
      </ScrollView>
      <View style={[styles.footer, { paddingBottom: insets.bottom + spacing.md }]}>
        <Button
          label={`Continue · ${formatInr(Math.round(base * ROOM_VARIANTS[selected].priceMul) * nights)}`}
          onPress={reserve}
          loading={loading}
        />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  stripImg: { width: 120, height: 80, borderRadius: radii.md, marginRight: spacing.sm },
  roomCard: {
    flexDirection: "row",
    gap: spacing.md,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    ...shadows.cardShadow,
  },
  roomOn: { borderColor: colors.accent, backgroundColor: colors.accentLight },
  roomImg: { width: 100, height: 100, borderRadius: radii.md },
  amenities: { ...typography.labelS, color: colors.textMuted, marginTop: spacing.xs },
  footer: { padding: spacing.lg, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border, backgroundColor: colors.surface },
});
