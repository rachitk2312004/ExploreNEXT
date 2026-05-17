import { ScrollView, StyleSheet, Text, View } from "react-native";
import { LinearGradient } from "expo-linear-gradient";
import { Ionicons } from "@expo/vector-icons";
import * as Haptics from "expo-haptics";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { getCategoryUi } from "../../constants/place-categories";
import type { PlaceCategory } from "../../lib/api/places";
import { colors, spacing, typography } from "../../theme";

type Props = {
  categories: PlaceCategory[];
  selected: string | null;
  onSelect: (slug: string | null) => void;
};

export function CategoryPillScroll({ categories, selected, onSelect }: Props) {
  const pills = [{ slug: null as string | null, label: "All", emoji: "▦" }, ...categories.map((c) => {
    const ui = getCategoryUi(c.slug);
    return { slug: c.slug, label: ui.label, emoji: ui.emoji };
  })];

  return (
    <View style={styles.wrap}>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.scroll}>
        {pills.map((p) => {
          const on = selected === p.slug || (p.slug === null && !selected);
          return (
            <AnimatedPressable
              key={p.slug ?? "all"}
              onPress={() => {
                void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
                onSelect(p.slug);
              }}
              scaleTo={0.97}
              style={[styles.pill, on ? styles.pillOn : styles.pillOff]}
            >
              {p.slug === null ? (
                <Ionicons name="grid-outline" size={16} color={on ? colors.textInverse : colors.textPrimary} />
              ) : (
                <Text style={styles.emoji}>{p.emoji}</Text>
              )}
              <Text style={[typography.labelM, { color: on ? colors.textInverse : colors.textPrimary }]}>
                {p.label}
              </Text>
            </AnimatedPressable>
          );
        })}
      </ScrollView>
      <LinearGradient
        colors={["transparent", colors.bg]}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 0 }}
        style={styles.fade}
        pointerEvents="none"
      />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { position: "relative" },
  scroll: { paddingHorizontal: spacing.lg, gap: spacing.sm, paddingVertical: spacing.sm },
  pill: {
    flexDirection: "row",
    alignItems: "center",
    height: 44,
    paddingHorizontal: spacing.lg,
    borderRadius: 22,
    gap: spacing.xs,
    marginRight: spacing.sm,
  },
  pillOn: { backgroundColor: colors.accent },
  pillOff: { backgroundColor: colors.surface, borderWidth: 1.5, borderColor: colors.border },
  emoji: { fontSize: 16 },
  fade: { position: "absolute", right: 0, top: 0, bottom: 0, width: 40 },
});
