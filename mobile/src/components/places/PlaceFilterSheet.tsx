import { useCallback, useEffect, useMemo, useRef, useState, type ComponentProps } from "react";
import { StyleSheet, Text, View } from "react-native";
import BottomSheet, { BottomSheetBackdrop, BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { Ionicons } from "@expo/vector-icons";
import * as Haptics from "expo-haptics";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { Button } from "../ui/Button";
import { getCategoryUi } from "../../constants/place-categories";
import type { PlaceCategory } from "../../lib/api/places";
import { colors, spacing, typography } from "../../theme";

export type PlaceFilters = {
  categories: string[];
  minRating: number;
  freeOnly: boolean | null;
  bestVisitTime: string | null;
};

export const DEFAULT_FILTERS: PlaceFilters = {
  categories: [],
  minRating: 0,
  freeOnly: null,
  bestVisitTime: null,
};

type Props = {
  visible: boolean;
  categories: PlaceCategory[];
  filters: PlaceFilters;
  resultCount: number;
  onClose: () => void;
  onApply: (f: PlaceFilters) => void;
};

export function PlaceFilterSheet({
  visible,
  categories,
  filters,
  resultCount,
  onClose,
  onApply,
}: Props) {
  const ref = useRef<BottomSheet>(null);
  const snapPoints = useMemo(() => ["70%"], []);
  const [draft, setDraft] = useState(filters);

  useEffect(() => {
    if (visible) {
      setDraft(filters);
      ref.current?.expand();
    } else ref.current?.close();
  }, [visible, filters]);

  const backdrop = useCallback(
    (props: ComponentProps<typeof BottomSheetBackdrop>) => (
      <BottomSheetBackdrop {...props} disappearsOnIndex={-1} appearsOnIndex={0} opacity={0.5} />
    ),
    []
  );

  const toggleCategory = (slug: string) => {
    setDraft((d) => ({
      ...d,
      categories: d.categories.includes(slug)
        ? d.categories.filter((c) => c !== slug)
        : [...d.categories, slug],
    }));
  };

  return (
    <BottomSheet
      ref={ref}
      index={visible ? 0 : -1}
      snapPoints={snapPoints}
      enablePanDownToClose
      onClose={onClose}
      backdropComponent={backdrop}
      handleIndicatorStyle={styles.handle}
      backgroundStyle={styles.sheet}
    >
      <BottomSheetScrollView contentContainerStyle={styles.content}>
        <Text style={styles.title}>Filter Places</Text>

        <Text style={styles.section}>Categories</Text>
        <View style={styles.chipGrid}>
          {categories.map((c) => {
            const ui = getCategoryUi(c.slug);
            const on = draft.categories.includes(c.slug);
            return (
              <AnimatedPressable
                key={c.id}
                onPress={() => toggleCategory(c.slug)}
                style={[styles.chip, on ? styles.chipOn : styles.chipOff]}
              >
                <Text style={styles.chipEmoji}>{ui.emoji}</Text>
                <Text style={[typography.labelM, { color: on ? colors.textInverse : colors.textPrimary }]}>
                  {ui.label}
                </Text>
              </AnimatedPressable>
            );
          })}
        </View>

        <Text style={styles.section}>Rating</Text>
        <Text style={styles.hint}>Show places rated X and above</Text>
        <View style={styles.stars}>
          {[1, 2, 3, 4, 5].map((n) => (
            <AnimatedPressable
              key={n}
              onPress={() => {
                void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
                setDraft((d) => ({ ...d, minRating: d.minRating === n ? 0 : n }));
              }}
            >
              <Ionicons
                name={n <= draft.minRating ? "star" : "star-outline"}
                size={32}
                color={n <= draft.minRating ? colors.accent : colors.border}
              />
            </AnimatedPressable>
          ))}
        </View>

        <Text style={styles.section}>Entry</Text>
        <View style={styles.row}>
          {[
            { v: true, l: "Free" },
            { v: false, l: "Paid" },
          ].map((opt) => (
            <AnimatedPressable
              key={String(opt.v)}
              onPress={() =>
                setDraft((d) => ({ ...d, freeOnly: d.freeOnly === opt.v ? null : opt.v }))
              }
              style={[styles.pill, draft.freeOnly === opt.v && styles.pillOn]}
            >
              <Text style={[typography.labelM, { color: draft.freeOnly === opt.v ? colors.textInverse : colors.textPrimary }]}>
                {opt.l}
              </Text>
            </AnimatedPressable>
          ))}
        </View>

        <Text style={styles.section}>Best Visit Time</Text>
        <View style={styles.row}>
          {["Morning", "Afternoon", "Evening"].map((t) => (
            <AnimatedPressable
              key={t}
              onPress={() =>
                setDraft((d) => ({ ...d, bestVisitTime: d.bestVisitTime === t ? null : t }))
              }
              style={[styles.pill, draft.bestVisitTime === t && styles.pillOn]}
            >
              <Text style={[typography.labelM, { color: draft.bestVisitTime === t ? colors.textInverse : colors.textPrimary }]}>
                {t}
              </Text>
            </AnimatedPressable>
          ))}
        </View>

        <View style={styles.footer}>
          <Button
            label="Clear All"
            variant="ghost"
            onPress={() => setDraft(DEFAULT_FILTERS)}
            fullWidth={false}
            style={{ flex: 1 }}
          />
          <Button
            label={`Show ${resultCount} Results`}
            onPress={() => {
              onApply(draft);
              onClose();
            }}
            fullWidth={false}
            style={{ flex: 1, marginLeft: spacing.md }}
          />
        </View>
      </BottomSheetScrollView>
    </BottomSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { backgroundColor: colors.surface, borderTopLeftRadius: 20, borderTopRightRadius: 20 },
  handle: { backgroundColor: colors.borderStrong, width: 40 },
  content: { padding: spacing.xxl, paddingBottom: spacing.giant },
  title: { ...typography.headingM, color: colors.textPrimary, marginBottom: spacing.lg },
  section: { ...typography.headingS, color: colors.primary, marginTop: spacing.lg, marginBottom: spacing.sm },
  hint: { ...typography.bodyS, color: colors.textSecondary, marginBottom: spacing.sm },
  chipGrid: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm },
  chip: {
    width: "31%",
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 4,
    height: 44,
    borderRadius: 22,
  },
  chipOn: { backgroundColor: colors.accent },
  chipOff: { backgroundColor: colors.surface, borderWidth: 1.5, borderColor: colors.border },
  chipEmoji: { fontSize: 14 },
  stars: { flexDirection: "row", gap: spacing.sm, marginBottom: spacing.md },
  row: { flexDirection: "row", gap: spacing.sm, flexWrap: "wrap" },
  pill: {
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    borderRadius: 22,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  pillOn: { backgroundColor: colors.accent, borderColor: colors.accent },
  footer: { flexDirection: "row", marginTop: spacing.xxl },
});
