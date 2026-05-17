import { useCallback, useMemo, useRef, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { Image } from "expo-image";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useFocusEffect } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import Toast from "react-native-toast-message";
import { AnimatedPressable } from "../../../src/components/ui/AnimatedPressable";
import { Button, Input } from "../../../src/components/ui";
import {
  AMENITY_CHIPS,
  ROOM_TYPES,
  inventoryTypeForPartner,
  isStayPartner,
  isVehiclePartner,
  partnerTypeLabel,
} from "../../../src/constants/partner";
import {
  createInventory,
  getPartnerProfile,
  listPartnerInventories,
  updateInventory,
  type InventoryCard,
  type PartnerType,
} from "../../../src/lib/api/bookings";
import { formatInr } from "../../../src/lib/trips/format";
import { colors, radii, shadows, spacing, typography } from "../../../src/theme";

const PLACEHOLDER = "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=400&q=80";

export default function InventoryManagementScreen() {
  const insets = useSafeAreaInsets();
  const sheetRef = useRef<BottomSheet>(null);
  const [items, setItems] = useState<InventoryCard[]>([]);
  const [partnerType, setPartnerType] = useState<string>("HOTEL_OWNER");
  const [city, setCity] = useState("Manali");
  const [sheetOpen, setSheetOpen] = useState(false);
  const [roomType, setRoomType] = useState<string>("Double");
  const [name, setName] = useState("");
  const [price, setPrice] = useState("1800");
  const [beds, setBeds] = useState("2");
  const [capacity, setCapacity] = useState("2");
  const [amenities, setAmenities] = useState<string[]>(["WiFi", "AC"]);
  const [vehicleStatuses, setVehicleStatuses] = useState<Record<string, string>>({});

  const isStay = isStayPartner(partnerType);
  const isVehicle = isVehiclePartner(partnerType);

  const load = useCallback(async () => {
    try {
      const [p, list] = await Promise.all([getPartnerProfile(), listPartnerInventories()]);
      setPartnerType(String(p.partnerType));
      setCity(p.city ?? "Manali");
      setItems(list);
    } catch {
      setItems([]);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load])
  );

  const toggleStatus = async (item: InventoryCard) => {
    const next = item.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    setItems((prev) => prev.map((i) => (i.id === item.id ? { ...i, status: next } : i)));
    try {
      await updateInventory(item.id, { status: next });
    } catch {
      void load();
    }
  };

  const openAdd = () => {
    setName("");
    setPrice("1800");
    setSheetOpen(true);
    sheetRef.current?.expand();
  };

  const saveInventory = async () => {
    if (!name.trim()) {
      Toast.show({ type: "error", text1: "Enter a name" });
      return;
    }
    try {
      await createInventory({
        name: name.trim(),
        city,
        basePrice: Number(price) || 0,
        capacity: Number(capacity) || 2,
        inventoryType: inventoryTypeForPartner(partnerType as PartnerType),
        currency: "INR",
        amenities: amenities.join(","),
        description: `${roomType} · ${beds} beds`,
        status: "ACTIVE",
      });
      sheetRef.current?.close();
      setSheetOpen(false);
      void load();
      Toast.show({ type: "success", text1: "Inventory added" });
    } catch {
      Toast.show({ type: "error", text1: "Could not create listing" });
    }
  };

  const calendarDays = useMemo(() => Array.from({ length: 28 }, (_, i) => i + 1), []);

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Text style={styles.title}>My Inventory</Text>
        <AnimatedPressable onPress={openAdd}>
          <Text style={styles.add}>Add +</Text>
        </AnimatedPressable>
      </View>
      <Text style={[typography.bodyS, { color: colors.textSecondary, paddingHorizontal: spacing.lg }]}>
        {partnerTypeLabel(partnerType)} · {city}
      </Text>

      <FlashList
        data={items}
        contentContainerStyle={{ padding: spacing.lg, paddingBottom: 120 }}
        keyExtractor={(i) => i.id}
        ListEmptyComponent={<Text style={styles.empty}>No listings yet — tap Add +</Text>}
        renderItem={({ item }) =>
          isStay ? (
            <View style={styles.roomCard}>
              <Image source={{ uri: item.thumbnailUrl ?? PLACEHOLDER }} style={styles.thumb} contentFit="cover" />
              <View style={{ flex: 1 }}>
                <Text style={typography.headingS}>{item.name}</Text>
                <Text style={[typography.bodyS, { color: colors.textSecondary }]}>
                  Max {item.capacity} guests
                </Text>
                <Text style={[typography.monoM, { color: colors.accent, marginTop: spacing.xs }]}>
                  {formatInr(item.basePrice)}/night
                </Text>
                <Pressable onPress={() => toggleStatus(item)} style={{ marginTop: spacing.sm }}>
                  <Text style={{ color: item.status === "ACTIVE" ? colors.success : colors.textMuted }}>
                    {item.status === "ACTIVE" ? "● Available" : "○ Unavailable"}
                  </Text>
                </Pressable>
                <Button label="Edit" variant="ghost" fullWidth={false} onPress={() => {}} style={{ marginTop: spacing.xs, alignSelf: "flex-start" }} />
              </View>
            </View>
          ) : (
            <View style={[styles.vehicleCard, { width: "48%" }]}>
              <Image source={{ uri: item.thumbnailUrl ?? PLACEHOLDER }} style={styles.vehicleImg} contentFit="cover" />
              <Text style={typography.headingS}>{item.name}</Text>
              <Text style={[typography.monoS, { color: colors.textMuted }]}>MH-12-AB-1234</Text>
              <View style={[styles.pill, { backgroundColor: (vehicleStatuses[item.id] === "ON_TRIP" ? colors.warning : colors.success) + "33" }]}>
                <Text style={typography.labelS}>{vehicleStatuses[item.id] ?? "AVAILABLE"}</Text>
              </View>
              <Text style={[typography.monoM, { color: colors.accent }]}>{formatInr(item.basePrice)}/day</Text>
            </View>
          )
        }
      />

      {isStay ? (
        <View style={styles.calendar}>
          <Text style={typography.headingS}>Availability</Text>
          <View style={styles.calGrid}>
            {calendarDays.map((d) => (
              <Pressable key={d} style={[styles.calDay, d % 7 === 0 && styles.calBooked]}>
                <Text style={typography.labelS}>{d}</Text>
              </Pressable>
            ))}
          </View>
        </View>
      ) : null}

      <BottomSheet ref={sheetRef} index={sheetOpen ? 0 : -1} snapPoints={["75%"]} enablePanDownToClose onClose={() => setSheetOpen(false)}>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>{isVehicle ? "Add Vehicle" : "Add Room"}</Text>
          {isStay ? (
            <>
              <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.md }}>
                {ROOM_TYPES.map((r) => (
                  <Pressable key={r} onPress={() => setRoomType(r)} style={[styles.chip, roomType === r && styles.chipOn]}>
                    <Text style={typography.labelM}>{r}</Text>
                  </Pressable>
                ))}
              </ScrollView>
              <Input label="Room name" value={name} onChangeText={setName} style={{ marginTop: spacing.md }} />
              <Input label="Beds" value={beds} onChangeText={setBeds} keyboardType="number-pad" />
              <Input label="Max guests" value={capacity} onChangeText={setCapacity} keyboardType="number-pad" />
            </>
          ) : (
            <>
              <Input label="Type / Model" value={name} onChangeText={setName} style={{ marginTop: spacing.md }} />
              <Input label="Plate number" placeholder="MH-12-XX-0000" />
            </>
          )}
          <Input label={isVehicle ? "Price per day" : "Price per night"} value={price} onChangeText={setPrice} keyboardType="number-pad" />
          {isStay ? (
            <View style={styles.amenityWrap}>
              {AMENITY_CHIPS.map((a) => {
                const on = amenities.includes(a);
                return (
                  <Pressable
                    key={a}
                    onPress={() => setAmenities((prev) => (on ? prev.filter((x) => x !== a) : [...prev, a]))}
                    style={[styles.chip, on && styles.chipOn]}
                  >
                    <Text style={typography.labelS}>{a}</Text>
                  </Pressable>
                );
              })}
            </View>
          ) : null}
          <Button label="Save" onPress={saveInventory} style={{ marginTop: spacing.xl }} />
        </BottomSheetScrollView>
      </BottomSheet>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.sm,
  },
  title: { ...typography.headingL, fontFamily: "CormorantGaramond_600SemiBold" },
  add: { ...typography.headingS, color: colors.accent },
  empty: { ...typography.bodyM, color: colors.textMuted, textAlign: "center", marginTop: spacing.xxxl },
  roomCard: {
    flexDirection: "row",
    gap: spacing.md,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    ...shadows.cardShadow,
  },
  thumb: { width: 80, height: 80, borderRadius: radii.md },
  vehicleCard: {
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    marginHorizontal: "1%",
    ...shadows.cardShadow,
  },
  vehicleImg: { height: 120, borderRadius: radii.md, marginBottom: spacing.sm },
  pill: { alignSelf: "flex-start", paddingHorizontal: spacing.sm, borderRadius: radii.pill, marginVertical: spacing.xs },
  calendar: { padding: spacing.lg, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border },
  calGrid: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.md },
  calDay: {
    width: 36,
    height: 36,
    borderRadius: 18,
    borderWidth: 1.5,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
  },
  calBooked: { backgroundColor: colors.accent, borderColor: colors.accent },
  chip: { paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: radii.pill, borderWidth: 1, borderColor: colors.border, marginRight: spacing.sm },
  chipOn: { backgroundColor: colors.accentLight, borderColor: colors.accent },
  amenityWrap: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.md },
});
