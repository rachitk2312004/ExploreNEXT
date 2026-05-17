import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import type { FeedMode } from "../../lib/api/social";
import { colors, spacing, typography } from "../../theme";

const MODES: { id: FeedMode; label: string }[] = [
  { id: "following", label: "Following" },
  { id: "trending", label: "Trending" },
  { id: "nearby", label: "Nearby" },
  { id: "latest", label: "Latest" },
];

type Props = { mode: FeedMode; onChange: (m: FeedMode) => void };

export function FeedModeTabs({ mode, onChange }: Props) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.wrap}>
      {MODES.map((m) => {
        const active = mode === m.id;
        return (
          <Pressable key={m.id} onPress={() => onChange(m.id)} style={styles.tab}>
            <Text style={[styles.label, active && styles.labelOn]}>{m.label}</Text>
            {active ? <View style={styles.underline} /> : null}
          </Pressable>
        );
      })}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  wrap: { paddingHorizontal: spacing.lg, gap: spacing.xl },
  tab: { paddingVertical: spacing.md, marginRight: spacing.lg },
  label: { ...typography.labelM, color: colors.textMuted },
  labelOn: { color: colors.primary, fontWeight: "600" },
  underline: {
    position: "absolute",
    bottom: 0,
    left: 0,
    right: 0,
    height: 2,
    backgroundColor: colors.accent,
    borderRadius: 1,
  },
});
