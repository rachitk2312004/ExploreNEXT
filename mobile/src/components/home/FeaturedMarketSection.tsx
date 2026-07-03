import { Pressable, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useOfflineQuery } from "../../hooks/use-offline-query";
import { searchHotels, type HotelSummary } from "../../lib/api/hotels";
import { usePlacesStore } from "../../store/places";
import { CacheKeys } from "../../lib/mmkv";
import { formatInr } from "../../lib/trips/format";
import { SectionHeader } from "../places/SectionHeader";
import { Skeleton } from "../ui";
import { colors, radii, spacing, typography } from "../../theme";

function FeaturedCard({ hotel, onPress }: { hotel: HotelSummary; onPress: () => void }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${hotel.name}, ${hotel.city}`}
      onPress={onPress}
      style={styles.card}
    >
      {hotel.thumbnailUrl ? (
        <Image source={{ uri: hotel.thumbnailUrl }} style={styles.image} contentFit="cover" />
      ) : (
        <View style={[styles.image, styles.placeholder]} />
      )}
      <View style={styles.meta}>
        <Text style={styles.name} numberOfLines={1}>
          {hotel.name}
        </Text>
        <Text style={styles.city}>{hotel.city}</Text>
        {hotel.startingPrice != null ? (
          <Text style={styles.price}>from {formatInr(hotel.startingPrice)}</Text>
        ) : null}
      </View>
    </Pressable>
  );
}

export function FeaturedMarketSection() {
  const city = usePlacesStore((s) => s.city);

  const { data, isLoading } = useOfflineQuery({
    queryKey: ["featured-hotels", city],
    cacheKey: CacheKeys.search("featured", city),
    queryFn: async () => {
      const res = await searchHotels({ city, size: 20, page: 0 });
      const all = res.data.content ?? [];
      const featured = all.filter((h) => h.featured);
      return featured.length > 0 ? featured.slice(0, 10) : all.slice(0, 6);
    },
  });

  if (isLoading) {
    return (
      <View style={styles.loading}>
        <Skeleton width={200} height={20} />
        <Skeleton width="90%" height={140} style={{ marginTop: spacing.md }} />
      </View>
    );
  }

  const hotels = data ?? [];
  if (hotels.length === 0) return null;

  return (
    <View>
      <SectionHeader title="Featured stays" onAction={() => router.push("/hotels" as never)} />
      <FlashList
        horizontal
        data={hotels}
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={{ paddingLeft: spacing.lg }}
        keyExtractor={(h) => h.id}
        renderItem={({ item }) => (
          <FeaturedCard hotel={item} onPress={() => router.push(`/hotels/${item.id}` as never)} />
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  loading: { paddingHorizontal: spacing.lg, marginTop: spacing.md },
  card: {
    width: 200,
    marginRight: spacing.md,
    borderRadius: radii.lg,
    overflow: "hidden",
    backgroundColor: colors.surface,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  image: { width: "100%", height: 110 },
  placeholder: { backgroundColor: colors.surfaceAlt },
  meta: { padding: spacing.md },
  name: { ...typography.labelM, color: colors.textPrimary },
  city: { ...typography.bodyS, color: colors.textSecondary, marginTop: 2 },
  price: { ...typography.labelS, color: colors.accent, marginTop: spacing.xs },
});
