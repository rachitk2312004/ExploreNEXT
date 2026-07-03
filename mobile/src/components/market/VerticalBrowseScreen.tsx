import { FlashList } from "@shopify/flash-list";
import { useCallback, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { router } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { Screen, ScreenHeader, Skeleton, EmptyState } from "../ui";
import { searchHotels, type HotelSummary } from "../../lib/api/hotels";
import { searchVertical, type VerticalPath, type ListingSummary } from "../../lib/api/verticals";
import { cacheGetWithTtl, cacheSet, CacheKeys } from "../../lib/mmkv";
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

type Item = HotelSummary | ListingSummary;

export function VerticalBrowseScreen({
  vertical,
  city = "Manali",
}: {
  vertical: BrowseVertical;
  city?: string;
}) {
  const [queryCity, setQueryCity] = useState(city);

  const { data, isLoading, refetch, isRefetching } = useQuery({
    queryKey: ["browse", vertical, queryCity],
    queryFn: async () => {
      const cacheKey = CacheKeys.search(vertical, queryCity);
      const cached = cacheGetWithTtl<Item[]>(cacheKey);
      if (cached) return cached;
      const res =
        vertical === "hotels"
          ? (await searchHotels({ city: queryCity, size: 30 })).data?.content ?? []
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
    ({ item }: { item: Item }) => (
      <Pressable style={styles.card} onPress={() => openDetail(item.id)}>
        {item.thumbnailUrl ? (
          <Image source={{ uri: item.thumbnailUrl }} style={styles.thumb} contentFit="cover" />
        ) : (
          <View style={[styles.thumb, styles.thumbPlaceholder]} />
        )}
        <View style={styles.cardBody}>
          <Text style={styles.cardTitle} numberOfLines={2}>
            {item.name}
          </Text>
          <Text style={styles.cardMeta}>{item.city}</Text>
          <View style={styles.row}>
            {"startingPrice" in item && item.startingPrice != null ? (
              <Text style={styles.price}>₹{item.startingPrice}</Text>
            ) : null}
            {item.averageRating != null ? (
              <Text style={styles.rating}>★ {item.averageRating.toFixed(1)}</Text>
            ) : null}
          </View>
        </View>
      </Pressable>
    ),
    [openDetail]
  );

  return (
    <Screen>
      <ScreenHeader title={LABELS[vertical]} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={100} />
          <Skeleton width="100%" height={100} style={{ marginTop: spacing.md }} />
        </View>
      ) : items.length === 0 ? (
        <EmptyState title="No listings" subtitle={`Try another city for ${LABELS[vertical]}`} />
      ) : (
        <FlashList
          data={items}
          renderItem={renderItem}
          contentContainerStyle={styles.list}
          onRefresh={refetch}
          refreshing={isRefetching}
        />
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  pad: { padding: spacing.lg },
  list: { padding: spacing.lg, paddingBottom: spacing.giant },
  card: {
    flexDirection: "row",
    backgroundColor: colors.surface,
    borderRadius: radii.lg,
    marginBottom: spacing.md,
    overflow: "hidden",
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  thumb: { width: 100, height: 100 },
  thumbPlaceholder: { backgroundColor: colors.border },
  cardBody: { flex: 1, padding: spacing.md, justifyContent: "center" },
  cardTitle: { ...typography.bodyM, fontWeight: "600", color: colors.textPrimary },
  cardMeta: { ...typography.labelS, color: colors.textMuted, marginTop: 2 },
  row: { flexDirection: "row", justifyContent: "space-between", marginTop: spacing.sm },
  price: { ...typography.bodyS, fontWeight: "600", color: colors.accent },
  rating: { ...typography.labelS, color: colors.textSecondary },
});
