import { Pressable, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { FlashList } from "@shopify/flash-list";
import { router } from "expo-router";
import { useMemo } from "react";
import { getRecentlyViewed } from "../../lib/recently-viewed";
import { SectionHeader } from "../places/SectionHeader";
import { colors, radii, spacing, typography } from "../../theme";

export function RecentlyViewedSection() {
  const items = useMemo(() => getRecentlyViewed(), []);

  if (items.length === 0) return null;

  return (
    <View>
      <SectionHeader title="Recently viewed" />
      <FlashList
        horizontal
        data={items}
        showsHorizontalScrollIndicator={false}
        contentContainerStyle={{ paddingLeft: spacing.lg }}
        keyExtractor={(item) => `${item.type}-${item.id}`}
        renderItem={({ item }) => (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={item.title}
            onPress={() => router.push(item.route as never)}
            style={styles.card}
          >
            {item.imageUrl ? (
              <Image source={{ uri: item.imageUrl }} style={styles.image} contentFit="cover" />
            ) : (
              <View style={[styles.image, styles.placeholder]} />
            )}
            <Text style={styles.title} numberOfLines={2}>
              {item.title}
            </Text>
            {item.subtitle ? (
              <Text style={styles.sub} numberOfLines={1}>
                {item.subtitle}
              </Text>
            ) : null}
          </Pressable>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    width: 140,
    marginRight: spacing.md,
  },
  image: {
    width: 140,
    height: 90,
    borderRadius: radii.md,
  },
  placeholder: { backgroundColor: colors.surfaceAlt },
  title: { ...typography.labelS, color: colors.textPrimary, marginTop: spacing.xs },
  sub: { ...typography.bodyS, color: colors.textMuted },
});
