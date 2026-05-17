import { Dimensions, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { Ionicons } from "@expo/vector-icons";
import type { PlaceCard } from "../../lib/api/places";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { Card } from "../ui/Card";
import {
  placeCategory,
  placeEntryLabel,
  placeHoursLabel,
  placeLocation,
  placeRating,
  placeReviewsLabel,
} from "./place-format";
import { colors, radii, shadows, spacing, typography } from "../../theme";

const { width: SW } = Dimensions.get("window");

type CardProps = { place: PlaceCard; onPress: () => void };

export function TrendingPlaceCard({ place, onPress }: CardProps) {
  const w = SW * 0.72;
  return (
    <Card onPress={onPress} padded={false} style={{ width: w, marginRight: spacing.lg }}>
      <View style={styles.imageWrap}>
        <Image source={{ uri: place.coverImageUrl }} style={styles.trendingImg} contentFit="cover" />
        <View style={styles.catBadge}>
          <Text style={styles.catBadgeText}>{placeCategory(place)}</Text>
        </View>
        {place.verified ? (
          <View style={styles.verified}>
            <Ionicons name="checkmark-circle" size={22} color={colors.success} />
          </View>
        ) : null}
      </View>
      <View style={styles.trendingBody}>
        <Text style={styles.placeName}>{place.name}</Text>
        <Text style={styles.location}>{placeLocation(place)}</Text>
        <View style={styles.metaRow}>
          <Text style={styles.rating}>⭐ {placeRating(place)}</Text>
          <Text style={styles.reviews}>{placeReviewsLabel(place)}</Text>
        </View>
        <View style={styles.metaRow}>
          <Text style={styles.small}>{placeEntryLabel(place)}</Text>
          <Text style={styles.small}>{placeHoursLabel(place)}</Text>
        </View>
      </View>
    </Card>
  );
}

export function GemPlaceCard({ place, onPress }: CardProps) {
  const w = SW * 0.55;
  return (
    <Card onPress={onPress} padded={false} style={{ width: w, marginRight: spacing.md }}>
      <Image source={{ uri: place.coverImageUrl }} style={styles.gemImg} contentFit="cover" />
      <View style={styles.gemBody}>
        <Text style={styles.gemName} numberOfLines={1}>{place.name}</Text>
        <Text style={styles.gemCity} numberOfLines={1}>{place.city}</Text>
        <Text style={styles.rating}>⭐ {placeRating(place)}</Text>
      </View>
    </Card>
  );
}

export function GridPlaceCard({ place, onPress }: CardProps) {
  const w = (SW - spacing.lg * 2 - spacing.md) / 2;
  return (
    <Card onPress={onPress} padded={false} style={{ width: w, marginBottom: spacing.md }}>
      <View>
        <Image source={{ uri: place.coverImageUrl }} style={[styles.gridImg, { width: w }]} contentFit="cover" />
        <View style={styles.gridBadge}>
          <Text style={styles.catBadgeText}>{placeCategory(place)}</Text>
        </View>
      </View>
      <Text style={[styles.gemName, { padding: spacing.sm }]} numberOfLines={2}>{place.name}</Text>
    </Card>
  );
}

export function CategoryExploreCard({
  label,
  emoji,
  image,
  onPress,
}: {
  label: string;
  emoji: string;
  image: string;
  onPress: () => void;
}) {
  return (
    <Card onPress={onPress} padded={false} style={styles.catCard}>
      <Image source={{ uri: image }} style={styles.catImg} contentFit="cover" />
      <View style={styles.catOverlay} />
      <Text style={styles.catEmoji}>{emoji}</Text>
      <Text style={styles.catLabel}>{label}</Text>
    </Card>
  );
}

export function PlaceListRowCard({
  place,
  saved,
  onPress,
  onToggleSave,
}: CardProps & { saved: boolean; onToggleSave: () => void }) {
  return (
    <Card onPress={onPress} padded={false} style={styles.listCard}>
      <Image source={{ uri: place.coverImageUrl }} style={styles.listImg} contentFit="cover" />
      <View style={styles.listBody}>
        <Text style={styles.listName} numberOfLines={2}>{place.name}</Text>
        <View style={styles.listCatPill}>
          <Text style={styles.listCatText}>{placeCategory(place)}</Text>
        </View>
        <Text style={styles.location}>{placeLocation(place)}</Text>
        <View style={styles.metaRow}>
          <Text style={styles.rating}>⭐ {placeRating(place)}</Text>
          <Text style={styles.reviews}>{placeReviewsLabel(place)}</Text>
        </View>
        <Text style={styles.small}>
          {placeEntryLabel(place)} · {placeHoursLabel(place)}
        </Text>
      </View>
      <PressableSave saved={saved} onPress={onToggleSave} />
    </Card>
  );
}

function PressableSave({ saved, onPress }: { saved: boolean; onPress: () => void }) {
  return (
    <AnimatedPressable onPress={onPress} scaleTo={0.9} style={styles.bookmark}>
      <Ionicons name={saved ? "bookmark" : "bookmark-outline"} size={24} color={saved ? colors.accent : colors.textMuted} />
    </AnimatedPressable>
  );
}

const styles = StyleSheet.create({
  imageWrap: { position: "relative" },
  trendingImg: { width: "100%", height: 180, borderTopLeftRadius: radii.lg, borderTopRightRadius: radii.lg },
  catBadge: {
    position: "absolute",
    top: spacing.md,
    left: spacing.md,
    backgroundColor: colors.accent,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radii.pill,
  },
  catBadgeText: { ...typography.labelS, color: colors.textInverse, textTransform: "uppercase" },
  verified: { position: "absolute", top: spacing.md, right: spacing.md, backgroundColor: colors.surface, borderRadius: 12 },
  trendingBody: { padding: 14 },
  placeName: { ...typography.headingM, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  location: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.xs },
  metaRow: { flexDirection: "row", gap: spacing.md, marginTop: spacing.xs, flexWrap: "wrap" },
  rating: { ...typography.labelM, color: colors.warning },
  reviews: { ...typography.labelS, color: colors.textMuted },
  small: { ...typography.labelS, color: colors.textMuted },
  gemImg: { width: "100%", height: 120, borderTopLeftRadius: radii.lg, borderTopRightRadius: radii.lg },
  gemBody: { padding: spacing.md },
  gemName: { ...typography.headingS, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  gemCity: { ...typography.bodyS, color: colors.textSecondary },
  gridImg: { height: 140 },
  gridBadge: {
    position: "absolute",
    bottom: spacing.sm,
    left: spacing.sm,
    backgroundColor: colors.primary,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
    borderRadius: radii.pill,
  },
  catCard: { width: 110, height: 90, marginRight: spacing.sm, marginBottom: spacing.sm, overflow: "hidden" },
  catImg: { ...StyleSheet.absoluteFillObject },
  catOverlay: { ...StyleSheet.absoluteFillObject, backgroundColor: "rgba(26,60,94,0.45)" },
  catEmoji: { position: "absolute", top: 8, left: 8, fontSize: 16 },
  catLabel: { position: "absolute", bottom: 8, left: 8, right: 8, ...typography.headingS, color: colors.textInverse },
  listCard: { flexDirection: "row", marginHorizontal: spacing.lg, marginBottom: spacing.md, alignItems: "center" },
  listImg: { width: 100, height: 100, borderRadius: radii.md },
  listBody: { flex: 1, padding: spacing.md, gap: 4 },
  listName: { ...typography.headingS, fontFamily: "CormorantGaramond_600SemiBold", color: colors.textPrimary },
  bookmark: { padding: spacing.lg },
  listCatPill: {
    alignSelf: "flex-start",
    backgroundColor: colors.accentLight,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
    borderRadius: radii.pill,
  },
  listCatText: { ...typography.labelS, color: colors.accent, textTransform: "uppercase" },
});
