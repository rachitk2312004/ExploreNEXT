import { useCallback, useEffect, useMemo, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router, useLocalSearchParams } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { ActiveFilterChips } from "../../src/components/places/ActiveFilterChips";
import { PlaceListRowCard } from "../../src/components/places/PlaceCards";
import {
  DEFAULT_FILTERS,
  PlaceFilterSheet,
  type PlaceFilters,
} from "../../src/components/places/PlaceFilterSheet";
import { EmptyState } from "../../src/components/ui";
import { CompassLogo } from "../../src/components/icons/CompassLogo";
import { DEFAULT_CITY } from "../../src/constants/place-categories";
import { getCategories, searchPlaces, type PlaceCard, type PlaceCategory } from "../../src/lib/api/places";
import { usePlacesStore } from "../../src/store/places";
import { colors, radii, spacing, typography } from "../../src/theme";

export default function PlaceListScreen() {
  const params = useLocalSearchParams<{
    city?: string;
    q?: string;
    categories?: string;
    openFilters?: string;
  }>();
  const isSaved = usePlacesStore((s) => s.isSaved);
  const toggleSaved = usePlacesStore((s) => s.toggleSaved);

  const city = params.city ?? DEFAULT_CITY;
  const query = params.q ?? "";

  const [filters, setFilters] = useState<PlaceFilters>(() => ({
    ...DEFAULT_FILTERS,
    categories: params.categories ? params.categories.split(",").filter(Boolean) : [],
  }));
  const [filterOpen, setFilterOpen] = useState(params.openFilters === "1");
  const [categories, setCategories] = useState<PlaceCategory[]>([]);
  const [places, setPlaces] = useState<PlaceCard[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);

  const activeFilterCount = useMemo(() => {
    let n = filters.categories.length;
    if (filters.minRating > 0) n++;
    if (filters.freeOnly != null) n++;
    if (filters.bestVisitTime) n++;
    return n;
  }, [filters]);

  const fetchPlaces = useCallback(async () => {
    setLoading(true);
    try {
      const res = await searchPlaces({
        city,
        q: query || undefined,
        categories: filters.categories.length ? filters.categories : undefined,
        minRating: filters.minRating || undefined,
        freeOnly: filters.freeOnly ?? undefined,
        size: 40,
      });
      let list = res.content ?? [];
      if (filters.bestVisitTime) {
        const t = filters.bestVisitTime.toLowerCase();
        list = list.filter((p) => p.shortDescription?.toLowerCase().includes(t));
      }
      setPlaces(list);
      setTotal(res.totalElements ?? list.length);
    } finally {
      setLoading(false);
    }
  }, [city, query, filters]);

  useEffect(() => {
    getCategories(city).then(setCategories);
  }, [city]);

  useEffect(() => {
    fetchPlaces();
  }, [fetchPlaces]);

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="chevron-back" size={28} color={colors.primary} />
        </Pressable>
        <Pressable
          style={styles.searchBar}
          onPress={() =>
            router.setParams({ city, q: query, categories: filters.categories.join(",") })
          }
        >
          <Ionicons name="search" size={20} color={colors.textMuted} />
          <Text style={styles.searchText} numberOfLines={1}>
            {query || `Places in ${city}`}
          </Text>
        </Pressable>
        <Pressable onPress={() => setFilterOpen(true)} style={styles.filterBtn}>
          <Ionicons name="options-outline" size={22} color={colors.primary} />
          {activeFilterCount > 0 ? (
            <View style={styles.badge}>
              <Text style={styles.badgeText}>{activeFilterCount}</Text>
            </View>
          ) : null}
        </Pressable>
      </View>

      <ActiveFilterChips
        filters={filters}
        total={total}
        onRemove={(patch) => setFilters((f) => ({ ...f, ...patch }))}
      />

      <FlashList
        data={places}
        refreshing={loading}
        onRefresh={fetchPlaces}
        keyExtractor={(p) => p.id}
        ItemSeparatorComponent={() => <View style={styles.sep} />}
        contentContainerStyle={{ paddingBottom: spacing.giant, flexGrow: 1 }}
        ListEmptyComponent={
          !loading ? (
            <View style={styles.empty}>
              <CompassLogo size={64} color={colors.accent} />
              <Text style={styles.emptyTitle}>No places found</Text>
              <Text style={styles.emptySub}>
                Try different filters or be the first to suggest one
              </Text>
              <Pressable
                style={styles.suggestBtn}
                onPress={() => router.push("/places/submit" as never)}
              >
                <Text style={styles.suggestLabel}>Suggest a Place</Text>
              </Pressable>
            </View>
          ) : null
        }
        renderItem={({ item }) => (
          <PlaceListRowCard
            place={item}
            saved={isSaved(item.slug)}
            onPress={() => router.push(`/places/${item.slug}` as never)}
            onToggleSave={() => toggleSaved(item.slug)}
          />
        )}
      />

      <PlaceFilterSheet
        visible={filterOpen}
        categories={categories}
        filters={filters}
        resultCount={total}
        onClose={() => setFilterOpen(false)}
        onApply={setFilters}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: {
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.xxl,
    paddingBottom: spacing.md,
    gap: spacing.sm,
  },
  searchBar: {
    flex: 1,
    height: 48,
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    paddingHorizontal: spacing.md,
    gap: spacing.sm,
  },
  searchText: { ...typography.bodyM, color: colors.textPrimary, flex: 1 },
  filterBtn: {
    width: 48,
    height: 48,
    borderRadius: radii.md,
    backgroundColor: colors.accentLight,
    alignItems: "center",
    justifyContent: "center",
  },
  badge: {
    position: "absolute",
    top: 4,
    right: 4,
    backgroundColor: colors.accent,
    width: 18,
    height: 18,
    borderRadius: 9,
    alignItems: "center",
    justifyContent: "center",
  },
  badgeText: { ...typography.labelS, color: colors.textInverse, fontSize: 10 },
  sep: { height: 1, backgroundColor: colors.border, marginHorizontal: spacing.lg },
  empty: { alignItems: "center", padding: spacing.xxxl, gap: spacing.md },
  emptyTitle: { ...typography.headingM, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  emptySub: { ...typography.bodyM, color: colors.textSecondary, textAlign: "center" },
  suggestBtn: {
    marginTop: spacing.lg,
    backgroundColor: colors.accent,
    paddingHorizontal: spacing.xxl,
    paddingVertical: spacing.md,
    borderRadius: radii.pill,
  },
  suggestLabel: { ...typography.headingS, color: colors.textInverse },
});
