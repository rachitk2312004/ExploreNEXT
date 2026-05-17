import { ScrollView, StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { getCategoryUi } from "../../constants/place-categories";
import type { PlaceFilters } from "./PlaceFilterSheet";
import { colors, radii, spacing, typography } from "../../theme";

type Props = {
  filters: PlaceFilters;
  total: number;
  onRemove: (patch: Partial<PlaceFilters>) => void;
};

export function ActiveFilterChips({ filters, total, onRemove }: Props) {
  const chips: { key: string; label: string; clear: () => void }[] = [];

  filters.categories.forEach((slug) => {
    chips.push({
      key: slug,
      label: getCategoryUi(slug).label,
      clear: () =>
        onRemove({ categories: filters.categories.filter((c) => c !== slug) }),
    });
  });
  if (filters.minRating > 0) {
    chips.push({
      key: "rating",
      label: `${filters.minRating}+ stars`,
      clear: () => onRemove({ minRating: 0 }),
    });
  }
  if (filters.freeOnly != null) {
    chips.push({
      key: "entry",
      label: filters.freeOnly ? "Free" : "Paid",
      clear: () => onRemove({ freeOnly: null }),
    });
  }
  if (filters.bestVisitTime) {
    chips.push({
      key: "visit",
      label: filters.bestVisitTime,
      clear: () => onRemove({ bestVisitTime: null }),
    });
  }

  return (
    <View>
      <Text style={styles.count}>{total} results found</Text>
      {chips.length > 0 ? (
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.scroll}>
          {chips.map((c) => (
            <AnimatedPressable key={c.key} onPress={c.clear} style={styles.chip}>
              <Text style={styles.chipText}>{c.label}</Text>
              <Ionicons name="close" size={14} color={colors.primary} />
            </AnimatedPressable>
          ))}
        </ScrollView>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  count: {
    ...typography.labelM,
    color: colors.textSecondary,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.sm,
  },
  scroll: { paddingHorizontal: spacing.lg, gap: spacing.sm, paddingBottom: spacing.sm },
  chip: {
    flexDirection: "row",
    alignItems: "center",
    gap: spacing.xs,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
    marginRight: spacing.sm,
  },
  chipText: { ...typography.labelM, color: colors.primary },
});
