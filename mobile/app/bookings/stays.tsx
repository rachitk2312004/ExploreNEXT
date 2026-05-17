import { useCallback, useEffect, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { StayCard } from "../../src/components/bookings/StayCard";
import { ScreenHeader } from "../../src/components/ui";
import { searchInventories, type InventoryCard } from "../../src/lib/api/bookings";
import { useBookingDraft } from "../../src/store/booking-draft";
import { colors, radii, spacing, typography } from "../../src/theme";

const FILTERS = ["Budget", "Mid-range", "Luxury", "⭐ Rating", "Distance"];

export default function StaySelectionScreen() {
  const insets = useSafeAreaInsets();
  const params = useLocalSearchParams<{
    city?: string;
    checkIn?: string;
    checkOut?: string;
    guests?: string;
    tripId?: string;
  }>();
  const draft = useBookingDraft();
  const city = params.city ?? draft.city;
  const checkIn = params.checkIn ?? draft.checkIn;
  const checkOut = params.checkOut ?? draft.checkOut;
  const guests = Number(params.guests ?? draft.guests) || 2;
  const nights = Math.max(
    1,
    checkIn && checkOut
      ? Math.round((new Date(checkOut).getTime() - new Date(checkIn).getTime()) / 86400000)
      : draft.nights
  );

  const [items, setItems] = useState<InventoryCard[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const minPrice = filter === "Budget" ? undefined : filter === "Mid-range" ? 1500 : filter === "Luxury" ? 4000 : undefined;
      const maxPrice = filter === "Budget" ? 2000 : filter === "Mid-range" ? 5000 : undefined;
      const list = await searchInventories({ city, minPrice, maxPrice });
      setItems(list);
    } finally {
      setLoading(false);
    }
  }, [city, filter]);

  useEffect(() => {
    draft.setContext({ city, checkIn, checkOut, guests, nights, tripId: params.tripId });
  }, [city, checkIn, checkOut, guests, nights, params.tripId, draft]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <ScreenHeader title="Book a stay" />
      <View style={styles.contextPill}>
        <Text style={typography.labelM}>
          {city} · {checkIn || "—"}–{checkOut || "—"} · {nights} nights · {guests} guests
        </Text>
      </View>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.filters}>
        {FILTERS.map((f) => (
          <Pressable
            key={f}
            onPress={() => {
              setFilter((cur) => (cur === f ? null : f));
              void load();
            }}
            style={[styles.filterChip, filter === f && styles.filterOn]}
          >
            <Text style={[typography.labelM, filter === f && { color: colors.textInverse }]}>{f}</Text>
          </Pressable>
        ))}
      </ScrollView>
      <FlashList
        data={items}
        refreshing={loading}
        onRefresh={load}
        contentContainerStyle={{ padding: spacing.lg }}
        keyExtractor={(i) => i.id}
        ListEmptyComponent={
          <Text style={[typography.bodyM, { color: colors.textMuted, textAlign: "center", marginTop: spacing.xxxl }]}>
            {loading ? "Searching…" : "No stays found"}
          </Text>
        }
        renderItem={({ item }) => (
          <StayCard
            item={item}
            nights={nights}
            onSelect={() => {
              draft.setContext({ inventoryId: item.id, hotelName: item.name, unitPrice: item.basePrice });
              router.push({
                pathname: `/bookings/${item.id}/rooms`,
                params: { checkIn, checkOut, guests: String(guests), tripId: params.tripId },
              } as never);
            }}
          />
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  contextPill: {
    marginHorizontal: spacing.lg,
    marginTop: spacing.sm,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radii.pill,
    borderWidth: 1,
    borderColor: colors.border,
  },
  filters: { paddingHorizontal: spacing.lg, paddingVertical: spacing.md, gap: spacing.sm },
  filterChip: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
    borderWidth: 1,
    borderColor: colors.border,
    marginRight: spacing.sm,
    backgroundColor: colors.surface,
  },
  filterOn: { backgroundColor: colors.primary, borderColor: colors.primary },
});
