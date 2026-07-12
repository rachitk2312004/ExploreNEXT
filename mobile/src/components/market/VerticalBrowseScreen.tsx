import { FlashList } from "@shopify/flash-list";
import { useCallback, useMemo, useState } from "react";
import { Modal, Pressable, StyleSheet, Text, TextInput, View } from "react-native";
import { Image } from "expo-image";
import { router } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import Toast from "react-native-toast-message";
import { Ionicons } from "@expo/vector-icons";
import { Screen, ScreenHeader, Skeleton, EmptyState, Button } from "../ui";
import { searchHotels, type HotelSummary } from "../../lib/api/hotels";
import { searchBusTrips, type BusTrip } from "../../lib/api/buses";
import { searchVertical, type VerticalPath, type ListingSummary } from "../../lib/api/verticals";
import { cacheGetWithTtl, cacheSet, CacheKeys } from "../../lib/mmkv";
import { isPremiumUser } from "../../lib/premium";
import { PREMIUM_PRICE } from "../../constants/subscription";
import { useAuth } from "../../store/auth";
import { colors, radii, spacing, typography } from "../../theme";

export type BrowseVertical = "hotels" | VerticalPath;

const LABELS: Record<BrowseVertical, string> = {
  hotels: "Hotels",
  hostels: "Hostels",
  houses: "Homestays",
  taxis: "Taxis",
  buses: "Buses",
  bikes: "Bike Rentals",
  cars: "Car Rentals",
};

type Item = HotelSummary | ListingSummary | BusTrip;

type AdvancedFilters = {
  minPrice?: number;
  maxPrice?: number;
  minStars?: number;
  amenities?: string;
};

function tomorrowIsoDate() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return d.toISOString().slice(0, 10);
}

function cardTitle(item: Item): string {
  if ("operatorName" in item && item.operatorName) return item.operatorName;
  if ("name" in item && item.name) return item.name;
  return "Listing";
}

function cardMeta(item: Item): string {
  if ("origin" in item && item.origin && "destination" in item && item.destination) {
    return `${item.origin} → ${item.destination}`;
  }
  if ("city" in item && item.city) return item.city;
  if ("baseCity" in item && typeof (item as ListingSummary).baseCity === "string") {
    return (item as ListingSummary).baseCity!;
  }
  return "";
}

function cardPrice(item: Item): number | undefined {
  if ("startingPrice" in item && typeof item.startingPrice === "number") return item.startingPrice;
  if ("baseFare" in item && typeof item.baseFare === "number") return item.baseFare;
  if ("seaterFare" in item && typeof item.seaterFare === "number") return item.seaterFare;
  if ("sleeperFare" in item && typeof item.sleeperFare === "number") return item.sleeperFare;
  return undefined;
}

export function VerticalBrowseScreen({
  vertical,
  city = "Manali",
}: {
  vertical: BrowseVertical;
  city?: string;
}) {
  const user = useAuth((s) => s.user);
  const premium = isPremiumUser(user);
  const [queryCity, setQueryCity] = useState(city);
  const [origin, setOrigin] = useState("");
  const [destination, setDestination] = useState("");
  const [travelDate, setTravelDate] = useState(tomorrowIsoDate);
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [draftMin, setDraftMin] = useState("");
  const [draftMax, setDraftMax] = useState("");
  const [draftStars, setDraftStars] = useState("");
  const [advanced, setAdvanced] = useState<AdvancedFilters>({});

  const openAdvanced = () => {
    if (!premium) {
      Toast.show({
        type: "info",
        text1: "Advanced filters are Premium",
        text2: `Upgrade for ₹${PREMIUM_PRICE}/mo`,
      });
      router.push("/subscription" as never);
      return;
    }
    setFiltersOpen(true);
  };

  const applyAdvanced = () => {
    setAdvanced({
      minPrice: draftMin ? Number(draftMin) : undefined,
      maxPrice: draftMax ? Number(draftMax) : undefined,
      minStars: draftStars ? Number(draftStars) : undefined,
    });
    setFiltersOpen(false);
  };

  const busSearchKey = useMemo(
    () => ({ origin, destination, travelDate }),
    [origin, destination, travelDate]
  );

  const { data, isLoading, refetch, isRefetching } = useQuery({
    queryKey: ["browse", vertical, queryCity, advanced, busSearchKey],
    queryFn: async () => {
      if (vertical === "buses") {
        const cacheKey = CacheKeys.search(vertical, JSON.stringify(busSearchKey));
        const cached = cacheGetWithTtl<Item[]>(cacheKey);
        if (cached) return cached;
        const res = await searchBusTrips({
          origin: origin.trim() || undefined,
          destination: destination.trim() || undefined,
          travelDate: travelDate || undefined,
          size: 30,
        });
        const content = res.data?.content ?? [];
        cacheSet(cacheKey, content);
        return content as Item[];
      }

      const cacheKey = CacheKeys.search(vertical, `${queryCity}:${JSON.stringify(advanced)}`);
      const cached = cacheGetWithTtl<Item[]>(cacheKey);
      if (cached) return cached;
      const res =
        vertical === "hotels"
          ? (
              await searchHotels({
                city: queryCity,
                size: 30,
                ...(premium
                  ? {
                      minPrice: advanced.minPrice,
                      maxPrice: advanced.maxPrice,
                      minStarRating: advanced.minStars,
                    }
                  : {}),
              })
            ).data?.content ?? []
          : (await searchVertical(vertical, { city: queryCity, size: 30 })).data?.content ?? [];
      cacheSet(cacheKey, res);
      return res as Item[];
    },
  });

  const items = data ?? [];

  const openDetail = useCallback(
    (id: string) => {
      router.push(`/${vertical}/${id}` as never);
    },
    [vertical]
  );

  const renderItem = useCallback(
    ({ item }: { item: Item }) => {
      const title = cardTitle(item);
      const meta = cardMeta(item);
      const price = cardPrice(item);
      const thumb = "thumbnailUrl" in item ? item.thumbnailUrl : undefined;
      const rating = "averageRating" in item ? item.averageRating : undefined;
      return (
        <Pressable style={styles.card} onPress={() => openDetail(item.id)}>
          {thumb ? (
            <Image source={{ uri: thumb }} style={styles.thumb} contentFit="cover" />
          ) : (
            <View style={[styles.thumb, styles.thumbPlaceholder]} />
          )}
          <View style={styles.cardBody}>
            <Text style={styles.cardTitle} numberOfLines={2}>
              {title}
            </Text>
            {meta ? <Text style={styles.cardMeta}>{meta}</Text> : null}
            <View style={styles.row}>
              {price != null ? <Text style={styles.price}>₹{price}</Text> : null}
              {rating != null ? (
                <Text style={styles.rating}>★ {rating.toFixed(1)}</Text>
              ) : null}
            </View>
          </View>
        </Pressable>
      );
    },
    [openDetail]
  );

  return (
    <Screen>
      <ScreenHeader title={LABELS[vertical]} onBack={() => router.back()} />
      {vertical === "buses" ? (
        <View style={styles.busSearch}>
          <TextInput
            value={origin}
            onChangeText={setOrigin}
            placeholder="Origin"
            placeholderTextColor={colors.textMuted}
            style={styles.cityInput}
          />
          <TextInput
            value={destination}
            onChangeText={setDestination}
            placeholder="Destination"
            placeholderTextColor={colors.textMuted}
            style={[styles.cityInput, { marginTop: spacing.sm }]}
          />
          <TextInput
            value={travelDate}
            onChangeText={setTravelDate}
            placeholder="Travel date (YYYY-MM-DD)"
            placeholderTextColor={colors.textMuted}
            style={[styles.cityInput, { marginTop: spacing.sm }]}
            autoCapitalize="none"
          />
        </View>
      ) : (
        <View style={styles.searchRow}>
          <TextInput
            value={queryCity}
            onChangeText={setQueryCity}
            placeholder="City"
            placeholderTextColor={colors.textMuted}
            style={[styles.cityInput, styles.cityInputFlex]}
          />
          {vertical === "hotels" ? (
            <Pressable onPress={openAdvanced} style={styles.filterBtn}>
              <Ionicons name="options-outline" size={22} color={premium ? colors.accent : colors.textMuted} />
              {!premium ? <Text style={styles.lockDot}>✦</Text> : null}
            </Pressable>
          ) : null}
        </View>
      )}
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={100} />
          <Skeleton width="100%" height={100} style={{ marginTop: spacing.md }} />
        </View>
      ) : items.length === 0 ? (
        <EmptyState
          title="No listings"
          subtitle={
            vertical === "buses"
              ? "Try another origin, destination, or date"
              : `Try another city for ${LABELS[vertical]}`
          }
        />
      ) : (
        <FlashList
          data={items}
          renderItem={renderItem}
          onRefresh={refetch}
          refreshing={isRefetching}
          contentContainerStyle={{ padding: spacing.lg, paddingBottom: spacing.giant }}
          keyExtractor={(item) => item.id}
        />
      )}

      <Modal visible={filtersOpen} animationType="slide" transparent>
        <View style={styles.modalBackdrop}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>Advanced filters</Text>
            <TextInput
              placeholder="Min price"
              keyboardType="numeric"
              value={draftMin}
              onChangeText={setDraftMin}
              style={styles.filterInput}
              placeholderTextColor={colors.textMuted}
            />
            <TextInput
              placeholder="Max price"
              keyboardType="numeric"
              value={draftMax}
              onChangeText={setDraftMax}
              style={styles.filterInput}
              placeholderTextColor={colors.textMuted}
            />
            <TextInput
              placeholder="Min star rating"
              keyboardType="numeric"
              value={draftStars}
              onChangeText={setDraftStars}
              style={styles.filterInput}
              placeholderTextColor={colors.textMuted}
            />
            <Button label="Apply" onPress={applyAdvanced} />
            <Button label="Cancel" variant="ghost" onPress={() => setFiltersOpen(false)} style={{ marginTop: spacing.sm }} />
          </View>
        </View>
      </Modal>
    </Screen>
  );
}

const styles = StyleSheet.create({
  searchRow: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.sm,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.md,
  },
  busSearch: {
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.md,
  },
  cityInput: {
    ...typography.bodyM,
    borderWidth: 1.5,
    borderColor: colors.border,
    borderRadius: radii.md,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    color: colors.textPrimary,
    backgroundColor: colors.surface,
  },
  cityInputFlex: {
    flex: 1,
  },
  filterBtn: {
    width: 44,
    height: 44,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
  },
  lockDot: { position: "absolute", top: 2, right: 4, fontSize: 10, color: colors.accent },
  pad: { padding: spacing.lg },
  card: {
    flexDirection: "row",
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    overflow: "hidden",
    borderWidth: 1,
    borderColor: colors.border,
  },
  thumb: { width: 100, height: 100 },
  thumbPlaceholder: { backgroundColor: colors.border },
  cardBody: { flex: 1, padding: spacing.md, justifyContent: "center" },
  cardTitle: { ...typography.headingS, color: colors.textPrimary },
  cardMeta: { ...typography.bodyS, color: colors.textSecondary, marginTop: 2 },
  row: { flexDirection: "row", gap: spacing.md, marginTop: spacing.sm },
  price: { ...typography.bodyS, fontWeight: "600", color: colors.accent },
  rating: { ...typography.bodyS, color: colors.textSecondary },
  modalBackdrop: {
    flex: 1,
    backgroundColor: "rgba(0,0,0,0.4)",
    justifyContent: "flex-end",
  },
  modalCard: {
    backgroundColor: colors.surface,
    borderTopLeftRadius: radii.xl,
    borderTopRightRadius: radii.xl,
    padding: spacing.xl,
    paddingBottom: spacing.giant,
  },
  modalTitle: { ...typography.headingM, marginBottom: spacing.lg },
  filterInput: {
    ...typography.bodyM,
    borderWidth: 1.5,
    borderColor: colors.border,
    borderRadius: radii.md,
    padding: spacing.md,
    marginBottom: spacing.md,
    color: colors.textPrimary,
  },
});
