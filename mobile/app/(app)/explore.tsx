import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import Animated, { useAnimatedScrollHandler, useSharedValue } from "react-native-reanimated";
import { CollapsibleSearchHeader } from "../../src/components/places/CollapsibleSearchHeader";
import { CategoryPillScroll } from "../../src/components/places/CategoryPillScroll";
import {
  CategoryExploreCard,
  GemPlaceCard,
  GridPlaceCard,
  TrendingPlaceCard,
} from "../../src/components/places/PlaceCards";
import { PlatformShortcuts } from "../../src/components/home/PlatformShortcuts";
import { FeaturedMarketSection } from "../../src/components/home/FeaturedMarketSection";
import { HomeCouponsBanner } from "../../src/components/home/HomeCouponsBanner";
import { RecentlyViewedSection } from "../../src/components/home/RecentlyViewedSection";
import { SectionHeader } from "../../src/components/places/SectionHeader";
import { Skeleton } from "../../src/components/ui";
import { CATEGORY_UI } from "../../src/constants/place-categories";
import {
  getCategories,
  getTrendingPlaces,
  searchPlaces,
  type PlaceCard,
  type PlaceCategory,
} from "../../src/lib/api/places";
import { usePlacesStore } from "../../src/store/places";
import { trackRecentlyViewed } from "../../src/lib/recently-viewed";
import { colors, spacing } from "../../src/theme";

const AnimatedFlashList = Animated.createAnimatedComponent(FlashList) as typeof FlashList;

type Section =
  | { type: "categories" }
  | { type: "shortcuts" }
  | { type: "featured" }
  | { type: "coupons" }
  | { type: "recentlyViewed" }
  | { type: "trending" }
  | { type: "gems" }
  | { type: "recent" }
  | { type: "explore" };

const SECTIONS: Section[] = [
  { type: "categories" },
  { type: "shortcuts" },
  { type: "featured" },
  { type: "coupons" },
  { type: "recentlyViewed" },
  { type: "trending" },
  { type: "gems" },
  { type: "recent" },
  { type: "explore" },
];

export default function ExploreHomeScreen() {
  const city = usePlacesStore((s) => s.city);
  const scrollY = useSharedValue(0);
  const [categories, setCategories] = useState<PlaceCategory[]>([]);
  const [selectedCat, setSelectedCat] = useState<string | null>(null);
  const [trending, setTrending] = useState<PlaceCard[]>([]);
  const [gems, setGems] = useState<PlaceCard[]>([]);
  const [recent, setRecent] = useState<PlaceCard[]>([]);
  const [loading, setLoading] = useState(true);

  const scrollHandler = useAnimatedScrollHandler({
    onScroll: (e) => {
      scrollY.value = e.contentOffset.y;
    },
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [cats, trend, search] = await Promise.all([
        getCategories(city),
        getTrendingPlaces(city),
        searchPlaces({ city, size: 24, page: 0 }),
      ]);
      setCategories(cats);
      setTrending(trend);
      const all = search.content ?? [];
      setGems(all.filter((p) => !p.verified).slice(0, 10));
      setRecent(all.slice(0, 8));
    } finally {
      setLoading(false);
    }
  }, [city]);

  useEffect(() => {
    load();
  }, [load]);

  const openList = (extra?: { categories?: string[] }) => {
    router.push({
      pathname: "/places/list",
      params: {
        city,
        categories: extra?.categories?.join(",") ?? selectedCat ?? "",
        q: "",
      },
    } as never);
  };

  const goPlace = (place: PlaceCard) => {
    trackRecentlyViewed({
      id: place.id,
      type: "place",
      title: place.name,
      subtitle: place.city,
      imageUrl: place.coverImageUrl,
      route: `/places/${place.slug}`,
    });
    router.push(`/places/${place.slug}` as never);
  };

  const renderSection = ({ item }: { item: Section }) => {
    if (item.type === "categories") {
      return (
        <CategoryPillScroll
          categories={categories}
          selected={selectedCat}
          onSelect={(slug) => {
            setSelectedCat(slug);
            if (slug) openList({ categories: [slug] });
          }}
        />
      );
    }
    if (item.type === "shortcuts") {
      return <PlatformShortcuts />;
    }
    if (item.type === "featured") {
      return <FeaturedMarketSection />;
    }
    if (item.type === "coupons") {
      return <HomeCouponsBanner />;
    }
    if (item.type === "recentlyViewed") {
      return <RecentlyViewedSection />;
    }
    if (item.type === "trending") {
      return (
        <>
          <SectionHeader title="Trending Now" onAction={() => openList()} />
          <FlashList
            horizontal
            data={trending}
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={{ paddingLeft: spacing.lg }}
            keyExtractor={(p) => p.id}
            renderItem={({ item: p }) => (
              <TrendingPlaceCard place={p} onPress={() => goPlace(p)} />
            )}
          />
        </>
      );
    }
    if (item.type === "gems") {
      return (
        <>
          <SectionHeader title="Hidden Gems Near You" onAction={() => openList()} />
          <FlashList
            horizontal
            data={gems}
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={{ paddingLeft: spacing.lg }}
            keyExtractor={(p) => p.id}
            renderItem={({ item: p }) => (
              <GemPlaceCard place={p} onPress={() => goPlace(p)} />
            )}
          />
        </>
      );
    }
    if (item.type === "recent") {
      return (
        <>
          <SectionHeader title="Recently Added" onAction={() => openList()} />
          <View style={styles.grid}>
            {recent.map((p) => (
              <GridPlaceCard key={p.id} place={p} onPress={() => goPlace(p)} />
            ))}
          </View>
        </>
      );
    }
    return (
      <>
        <SectionHeader title="Explore by Category" />
        <View style={[styles.grid, styles.catGrid]}>
          {CATEGORY_UI.map((c) => (
            <CategoryExploreCard
              key={c.slug}
              label={c.label}
              emoji={c.emoji}
              image={c.image}
              onPress={() => openList({ categories: [c.slug] })}
            />
          ))}
        </View>
      </>
    );
  };

  return (
    <View style={styles.root}>
      <CollapsibleSearchHeader
        scrollY={scrollY}
        city={city}
        onPressSearch={() => openList()}
        onPressFilter={() =>
          router.push({
            pathname: "/places/list",
            params: { city, openFilters: "1" },
          } as never)
        }
      />
      {loading ? (
        <View style={{ padding: spacing.lg, gap: spacing.md }}>
          <Skeleton width="100%" height={180} borderRadius={16} />
          <Skeleton width="100%" height={120} borderRadius={16} />
        </View>
      ) : (
        <AnimatedFlashList
          data={SECTIONS}
          onScroll={scrollHandler}
          scrollEventThrottle={16}
          keyExtractor={(s) => s.type}
          renderItem={renderSection}
          contentContainerStyle={{ paddingBottom: spacing.giant }}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  grid: {
    flexDirection: "row",
    flexWrap: "wrap",
    paddingHorizontal: spacing.lg,
    justifyContent: "space-between",
  },
  catGrid: { flexDirection: "row", flexWrap: "wrap" },
});
