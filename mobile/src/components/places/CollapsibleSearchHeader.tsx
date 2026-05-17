import { Pressable, StyleSheet, Text, View } from "react-native";
import { Ionicons } from "@expo/vector-icons";
import Animated, {
  Extrapolation,
  interpolate,
  useAnimatedStyle,
  type SharedValue,
} from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { colors, radii, spacing, typography } from "../../theme";

const EXPANDED = 120;
const COLLAPSED = 60;

type Props = {
  scrollY: SharedValue<number>;
  city: string;
  onPressSearch: () => void;
  onPressFilter: () => void;
};

export function CollapsibleSearchHeader({ scrollY, city, onPressSearch, onPressFilter }: Props) {
  const insets = useSafeAreaInsets();

  const containerStyle = useAnimatedStyle(() => ({
    height: interpolate(scrollY.value, [0, 80], [EXPANDED + insets.top, COLLAPSED + insets.top], Extrapolation.CLAMP),
  }));

  const titleStyle = useAnimatedStyle(() => ({
    opacity: interpolate(scrollY.value, [0, 40], [1, 0], Extrapolation.CLAMP),
    transform: [{ translateY: interpolate(scrollY.value, [0, 40], [0, -12], Extrapolation.CLAMP) }],
  }));

  const searchCompact = useAnimatedStyle(() => ({
    transform: [{ scale: interpolate(scrollY.value, [0, 80], [1, 0.96], Extrapolation.CLAMP) }],
  }));

  return (
    <Animated.View style={[styles.wrap, containerStyle, { paddingTop: insets.top }]}>
      <Animated.Text style={[styles.title, titleStyle]}>Where to next?</Animated.Text>
      <Animated.View style={searchCompact}>
        <Pressable onPress={onPressSearch} style={styles.searchBar}>
          <Ionicons name="search" size={20} color={colors.textMuted} />
          <Text style={styles.placeholder} numberOfLines={1}>
            {city ? `Search in ${city}…` : "Search destinations…"}
          </Text>
          <Pressable onPress={onPressFilter} hitSlop={8} style={styles.filterBtn}>
            <Ionicons name="options-outline" size={22} color={colors.primary} />
          </Pressable>
        </Pressable>
      </Animated.View>
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    backgroundColor: colors.bg,
    paddingHorizontal: spacing.lg,
    justifyContent: "flex-end",
    paddingBottom: spacing.sm,
    zIndex: 10,
  },
  title: {
    ...typography.displayM,
    color: colors.textPrimary,
    marginBottom: spacing.md,
  },
  searchBar: {
    height: 56,
    flexDirection: "row",
    alignItems: "center",
    backgroundColor: "rgba(255,255,255,0.72)",
    borderWidth: 1,
    borderColor: "rgba(255,255,255,0.9)",
    borderRadius: radii.lg,
    paddingHorizontal: spacing.lg,
    gap: spacing.sm,
    shadowColor: colors.primary,
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.06,
    shadowRadius: 8,
    elevation: 2,
  },
  placeholder: {
    ...typography.bodyM,
    color: colors.textMuted,
    flex: 1,
  },
  filterBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.accentLight,
    alignItems: "center",
    justifyContent: "center",
  },
});
