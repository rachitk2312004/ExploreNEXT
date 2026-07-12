import { useState } from "react";
import {
  Dimensions,
  Linking,
  Pressable,
  ScrollView,
  Share,
  StyleSheet,
  Text,
  View,
} from "react-native";
import { Image } from "expo-image";
import { BlurView } from "expo-blur";
import { Ionicons } from "@expo/vector-icons";
import Animated, {
  Extrapolation,
  interpolate,
  useAnimatedScrollHandler,
  useAnimatedStyle,
  useSharedValue,
} from "react-native-reanimated";
import BottomSheet, { BottomSheetBackdrop, BottomSheetView } from "@gorhom/bottom-sheet";
import * as Haptics from "expo-haptics";
import { router } from "expo-router";
import type { PlaceDetail } from "../../lib/api/places";
import { createPlaceReview } from "../../lib/api/places";
import { useAuth } from "../../store/auth";
import { isPremiumUser } from "../../lib/premium";
import { usePlacesStore } from "../../store/places";
import { formatOpening } from "../../constants/place-categories";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { Button, Card, Input } from "../ui";
import { colors, radii, spacing, typography } from "../../theme";

const HERO = 250;
const { width: SW } = Dimensions.get("window");

type Tab = "about" | "reviews" | "photos";

type Props = { place: PlaceDetail };

export function PlaceDetailView({ place }: Props) {
  const scrollY = useSharedValue(0);
  const [heroUri, setHeroUri] = useState(place.coverImageUrl ?? place.media?.[0]?.url);
  const [activeThumb, setActiveThumb] = useState(0);
  const [tab, setTab] = useState<Tab>("about");
  const [expanded, setExpanded] = useState(false);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [rating, setRating] = useState(5);
  const [reviewText, setReviewText] = useState("");
  const saved = usePlacesStore((s) => s.isSaved(place.slug));
  const toggleSaved = usePlacesStore((s) => s.toggleSaved);
  const user = useAuth((s) => s.user);
  const isPremium = isPremiumUser(user);

  const scrollHandler = useAnimatedScrollHandler({
    onScroll: (e) => {
      scrollY.value = e.contentOffset.y;
    },
  });

  const heroStyle = useAnimatedStyle(() => ({
    transform: [
      {
        translateY: interpolate(scrollY.value, [0, HERO], [0, -HERO * 0.35], Extrapolation.CLAMP),
      },
      {
        scale: interpolate(scrollY.value, [-100, 0], [1.3, 1], Extrapolation.CLAMP),
      },
    ],
  }));

  const media = place.media?.length
    ? place.media
    : place.coverImageUrl
      ? [{ url: place.coverImageUrl, type: "IMAGE" }]
      : [];

  const openMaps = () => {
    const url =
      place.googleMapsLink ??
      (place.latitude && place.longitude
        ? `https://www.google.com/maps/search/?api=1&query=${place.latitude},${place.longitude}`
        : null);
    if (url) Linking.openURL(url);
  };

  const submitReview = async () => {
    try {
      await createPlaceReview(place.id, { rating, content: reviewText });
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      setReviewOpen(false);
    } catch {
      /* toast handled by caller */
    }
  };

  const dist = place.distanceKm != null ? `${place.distanceKm.toFixed(1)} km` : "—";

  return (
    <View style={styles.root}>
      <Animated.ScrollView onScroll={scrollHandler} scrollEventThrottle={16} showsVerticalScrollIndicator={false}>
        <View style={{ height: HERO, overflow: "hidden" }}>
          <Animated.View style={[StyleSheet.absoluteFill, heroStyle]}>
            <Image source={{ uri: heroUri }} style={StyleSheet.absoluteFill} contentFit="cover" transition={200} />
          </Animated.View>
        </View>

        {media.length > 1 ? (
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.thumbs} contentContainerStyle={{ paddingHorizontal: spacing.lg, gap: spacing.sm }}>
            {media.slice(0, 6).map((m, i) => (
              <Pressable
                key={m.url + i}
                onPress={() => {
                  setActiveThumb(i);
                  setHeroUri(m.url);
                }}
              >
                <Image
                  source={{ uri: m.thumbnailUrl ?? m.url }}
                  style={[styles.thumb, activeThumb === i && styles.thumbActive]}
                />
              </Pressable>
            ))}
            {media.length > 5 ? (
              <View style={styles.moreChip}>
                <Text style={typography.labelM}>+{media.length - 5} more</Text>
              </View>
            ) : null}
          </ScrollView>
        ) : null}

        <View style={styles.infoChip}>
          {place.verified ? (
            <Text style={styles.verified}>✓ Verified Place</Text>
          ) : null}
          <Text style={styles.name}>{place.name}</Text>
          <View style={styles.row}>
            <View style={styles.catPill}>
              <Text style={styles.catPillText}>{place.categories?.[0]?.name ?? place.categoryNames?.[0]}</Text>
            </View>
            <Text style={styles.location}>
              {place.city}
              {place.state ? `, ${place.state}` : ""}
            </Text>
          </View>

          <View style={styles.stats}>
            {[
              { icon: "star", label: `⭐ ${Number(place.averageRating).toFixed(1)}` },
              { icon: "ticket", label: place.freeEntry ? "🎟️ Free" : "🎟️ Paid" },
              { icon: "time", label: `🕐 ${formatOpening(place.timing?.openingTime)}` },
              { icon: "navigate", label: `📍 ${dist}` },
            ].map((s) => (
              <View key={s.icon} style={styles.stat}>
                <Text style={styles.statText}>{s.label}</Text>
              </View>
            ))}
          </View>

          <View style={styles.actions}>
            <Button
              label="Add to Trip +"
              onPress={() =>
                router.push({
                  pathname: "/trips/create",
                  params: { place: place.slug, city: place.city ?? "" },
                } as never)
              }
              fullWidth={false}
              style={{ flex: 1 }}
            />
            <Button label="Get Directions" variant="secondary" onPress={openMaps} fullWidth={false} style={{ flex: 1 }} />
          </View>

          <View style={styles.tabs}>
            {(["about", "reviews", "photos"] as Tab[]).map((t) => (
              <Pressable key={t} onPress={() => setTab(t)} style={styles.tabBtn}>
                <Text style={[styles.tabLabel, tab === t && styles.tabLabelOn]}>
                  {t.charAt(0).toUpperCase() + t.slice(1)}
                </Text>
                {tab === t ? <View style={styles.tabLine} /> : null}
              </Pressable>
            ))}
          </View>

          {tab === "about" && (
            <View style={styles.tabBody}>
              <Text style={styles.desc} numberOfLines={expanded ? undefined : 4}>
                {place.fullDescription ?? place.shortDescription ?? "No description yet."}
              </Text>
              {(place.fullDescription?.length ?? 0) > 120 ? (
                <Pressable onPress={() => setExpanded((e) => !e)}>
                  <Text style={styles.readMore}>{expanded ? "Read less" : "Read more"}</Text>
                </Pressable>
              ) : null}
              {[
                { icon: "location-outline", l: "Address", v: place.address ?? "—" },
                {
                  icon: "time-outline",
                  l: "Timings",
                  v: `Opens ${formatOpening(place.timing?.openingTime)} — Closes ${formatOpening(place.timing?.closingTime)}`,
                },
                { icon: "sunny-outline", l: "Best time", v: place.timing?.bestVisitTime ?? "—" },
                {
                  icon: "ticket-outline",
                  l: "Entry",
                  v: place.ticket?.freeEntry
                    ? "Free"
                    : `₹${place.ticket?.adultPrice ?? "—"}`,
                },
                {
                  icon: "people-outline",
                  l: "Age limit",
                  v: place.restriction?.minAge ? `${place.restriction.minAge}+` : "All ages",
                },
                {
                  icon: "warning-outline",
                  l: "Restrictions",
                  v: place.restriction?.genderRestriction ?? "None",
                },
              ].map((row) => (
                <View key={row.l} style={styles.infoRow}>
                  <Ionicons name={row.icon as keyof typeof Ionicons.glyphMap} size={20} color={colors.primary} />
                  <View style={{ flex: 1 }}>
                    <Text style={styles.infoLabel}>{row.l}</Text>
                    <Text style={styles.infoValue}>{row.v}</Text>
                  </View>
                </View>
              ))}
              <Pressable onPress={openMaps} style={styles.mapWrap}>
                <View style={styles.map}>
                  <Ionicons name="map-outline" size={32} color={colors.primary} />
                  <Text style={[typography.labelM, { color: colors.primary, marginTop: spacing.sm }]}>
                    Open in Maps
                  </Text>
                </View>
              </Pressable>
            </View>
          )}

          {tab === "reviews" && (
            <View style={styles.tabBody}>
              <Card>
                <Text style={styles.bigRating}>{Number(place.averageRating).toFixed(1)}</Text>
                <Text style={styles.outOf}>/5</Text>
                <Text style={styles.reviewTotal}>{place.totalReviews} reviews</Text>
                {[5, 4, 3, 2, 1].map((star) => {
                  const dist = place.ratingDistribution;
                  const count = dist
                    ? (star === 5
                        ? dist.r5
                        : star === 4
                          ? dist.r4
                          : star === 3
                            ? dist.r3
                            : star === 2
                              ? dist.r2
                              : dist.r1)
                    : 0;
                  const pct = place.totalReviews ? count / place.totalReviews : 0;
                  return (
                    <View key={star} style={styles.barRow}>
                      <Text style={styles.barLabel}>{star}★</Text>
                      <View style={styles.barTrack}>
                        <View style={[styles.barFill, { width: `${pct * 100}%` }]} />
                      </View>
                    </View>
                  );
                })}
              </Card>
              <View style={!isPremium ? styles.reviewsBlurWrap : undefined}>
                {(place.reviews ?? []).map((r) => (
                  <Card key={r.id} style={{ marginTop: spacing.md }}>
                    <View style={styles.reviewHead}>
                      <View style={styles.avatar} />
                      <View style={{ flex: 1 }}>
                        <Text style={typography.headingS}>Traveler</Text>
                        <Text style={styles.verifiedTraveler}>Verified Traveler ✓</Text>
                      </View>
                      <Text style={styles.reviewDate}>
                        {new Date(r.createdAt).toLocaleDateString()}
                      </Text>
                    </View>
                    <Text style={styles.starsRow}>{"★".repeat(r.rating)}{"☆".repeat(5 - r.rating)}</Text>
                    <Text style={styles.reviewBody} numberOfLines={3}>
                      {r.content}
                    </Text>
                  </Card>
                ))}
                {!isPremium ? (
                  <BlurView intensity={60} tint="light" style={styles.lockOverlay}>
                    <Card style={{ alignItems: "center", padding: spacing.xxl }}>
                      <Text style={typography.headingM}>🔒 Unlock Reviews</Text>
                      <Text style={[typography.bodyM, { color: colors.textSecondary, marginTop: spacing.sm, textAlign: "center" }]}>
                        Upgrade to Premium to read all reviews
                      </Text>
                      <Button label="Go Premium" onPress={() => router.push("/subscription" as never)} style={{ marginTop: spacing.lg }} />
                    </Card>
                  </BlurView>
                ) : null}
              </View>
            </View>
          )}

          {tab === "photos" && (
            <View style={[styles.photoGrid, styles.tabBody]}>
              {media.map((m, i) => (
                <Image key={m.url + i} source={{ uri: m.url }} style={styles.photoCell} contentFit="cover" />
              ))}
            </View>
          )}

          <View style={{ height: 100 }} />
        </View>
      </Animated.ScrollView>

      <View style={styles.floatingTop}>
        <CircleBtn icon="chevron-back" onPress={() => router.back()} />
        <View style={styles.topRight}>
          <CircleBtn icon={saved ? "bookmark" : "bookmark-outline"} onPress={() => toggleSaved(place.slug)} />
          <CircleBtn
            icon="share-outline"
            onPress={() => {
              void Share.share({
                message: `Explore ${place.name} on ExploreNEXT`,
                url: `https://explorenext.app/places/${place.slug}`,
              });
            }}
          />
        </View>
      </View>

      <View style={styles.stickyBar}>
        <Button
          label="Add to Trip"
          onPress={() =>
            router.push({
              pathname: "/trips/create",
              params: { place: place.slug, city: place.city ?? "" },
            } as never)
          }
        />
      </View>

      {isPremium ? (
        <AnimatedPressable style={styles.fab} onPress={() => setReviewOpen(true)}>
          <Ionicons name="create-outline" size={26} color={colors.textInverse} />
        </AnimatedPressable>
      ) : null}

      <BottomSheet index={reviewOpen ? 0 : -1} enablePanDownToClose onClose={() => setReviewOpen(false)} snapPoints={["45%"]}>
        <BottomSheetView style={{ padding: spacing.xxl }}>
          <Text style={typography.headingL}>Write a review</Text>
          <View style={styles.reviewStarsInput}>
            {[1, 2, 3, 4, 5].map((n) => (
              <Pressable key={n} onPress={() => setRating(n)}>
                <Ionicons name={n <= rating ? "star" : "star-outline"} size={36} color={colors.accent} />
              </Pressable>
            ))}
          </View>
          <Input label="Your review" value={reviewText} onChangeText={setReviewText} multiline style={{ minHeight: 100 }} />
          <Button label="Submit review" onPress={submitReview} style={{ marginTop: spacing.lg }} />
        </BottomSheetView>
      </BottomSheet>
    </View>
  );
}

function CircleBtn({
  icon,
  onPress,
}: {
  icon: keyof typeof Ionicons.glyphMap;
  onPress: () => void;
}) {
  return (
    <AnimatedPressable onPress={onPress} style={styles.circleBtn}>
      <Ionicons name={icon} size={22} color={colors.primary} />
    </AnimatedPressable>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  thumbs: { marginTop: -spacing.lg, marginBottom: spacing.md },
  thumb: { width: 60, height: 60, borderRadius: 8, borderWidth: 2, borderColor: "transparent" },
  thumbActive: { borderColor: colors.accent },
  moreChip: {
    width: 60,
    height: 60,
    borderRadius: 8,
    backgroundColor: colors.surfaceAlt,
    alignItems: "center",
    justifyContent: "center",
  },
  infoChip: {
    marginTop: -24,
    backgroundColor: colors.surface,
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    padding: spacing.lg,
  },
  verified: { ...typography.labelM, color: colors.success, marginBottom: spacing.sm },
  name: { ...typography.displayM, color: colors.textPrimary },
  row: { flexDirection: "row", alignItems: "center", gap: spacing.sm, marginTop: spacing.sm, flexWrap: "wrap" },
  catPill: { backgroundColor: colors.accentLight, paddingHorizontal: spacing.md, paddingVertical: spacing.xs, borderRadius: radii.pill },
  catPillText: { ...typography.labelS, color: colors.accent },
  location: { ...typography.bodyS, color: colors.textSecondary },
  stats: { flexDirection: "row", flexWrap: "wrap", marginTop: spacing.lg, gap: spacing.sm },
  stat: { width: "48%" },
  statText: { ...typography.labelM, color: colors.textPrimary },
  actions: { flexDirection: "row", gap: spacing.md, marginTop: spacing.lg },
  tabs: { flexDirection: "row", marginTop: spacing.xl, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
  tabBtn: { flex: 1, alignItems: "center", paddingVertical: spacing.md },
  tabLabel: { ...typography.labelM, color: colors.textMuted },
  tabLabelOn: { color: colors.primary },
  tabLine: { position: "absolute", bottom: 0, height: 2, width: "60%", backgroundColor: colors.accent },
  tabBody: { paddingTop: spacing.lg },
  desc: { ...typography.bodyL, color: colors.textPrimary },
  readMore: { ...typography.labelM, color: colors.accent, marginTop: spacing.sm },
  infoRow: { flexDirection: "row", gap: spacing.md, marginTop: spacing.lg },
  infoLabel: { ...typography.labelS, color: colors.textMuted },
  infoValue: { ...typography.bodyM, color: colors.textPrimary },
  mapWrap: { marginTop: spacing.xl },
  map: {
    width: "100%",
    height: 180,
    borderRadius: radii.lg,
    backgroundColor: colors.surfaceAlt,
    alignItems: "center",
    justifyContent: "center",
  },
  bigRating: { ...typography.displayL, color: colors.accent },
  outOf: { ...typography.bodyM, color: colors.textSecondary },
  reviewTotal: { ...typography.bodyM, color: colors.textSecondary, marginBottom: spacing.md },
  barRow: { flexDirection: "row", alignItems: "center", gap: spacing.sm, marginTop: spacing.xs },
  barLabel: { width: 28, ...typography.labelS, color: colors.textMuted },
  barTrack: { flex: 1, height: 6, backgroundColor: colors.border, borderRadius: 3 },
  barFill: { height: 6, backgroundColor: colors.accent, borderRadius: 3 },
  reviewsBlurWrap: { position: "relative", minHeight: 200 },
  lockOverlay: { ...StyleSheet.absoluteFillObject, justifyContent: "center", padding: spacing.lg },
  reviewHead: { flexDirection: "row", gap: spacing.md, alignItems: "center" },
  avatar: { width: 40, height: 40, borderRadius: 20, backgroundColor: colors.surfaceAlt },
  verifiedTraveler: { ...typography.labelS, color: colors.success },
  reviewDate: { ...typography.labelS, color: colors.textMuted },
  starsRow: { color: colors.accent, marginTop: spacing.sm },
  reviewBody: { ...typography.bodyM, marginTop: spacing.sm },
  photoGrid: { flexDirection: "row", flexWrap: "wrap", gap: 2 },
  photoCell: { width: (SW - 4) / 3, height: (SW - 4) / 3 },
  floatingTop: {
    position: "absolute",
    top: 52,
    left: spacing.lg,
    right: spacing.lg,
    flexDirection: "row",
    justifyContent: "space-between",
  },
  topRight: { flexDirection: "row", gap: spacing.sm },
  circleBtn: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    shadowColor: "#000",
    shadowOpacity: 0.12,
    shadowRadius: 8,
    elevation: 4,
  },
  stickyBar: {
    position: "absolute",
    bottom: 0,
    left: 0,
    right: 0,
    padding: spacing.lg,
    paddingBottom: spacing.xxl,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  fab: {
    position: "absolute",
    right: spacing.lg,
    bottom: 100,
    width: 56,
    height: 56,
    borderRadius: 28,
    backgroundColor: colors.accent,
    alignItems: "center",
    justifyContent: "center",
  },
  reviewStarsInput: { flexDirection: "row", gap: spacing.sm, marginVertical: spacing.lg },
});
