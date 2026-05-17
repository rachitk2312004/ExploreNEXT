import { useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import Animated, { useAnimatedStyle, useSharedValue, withSpring } from "react-native-reanimated";
import * as Haptics from "expo-haptics";
import type { Post } from "../../lib/api/social";
import { likePost, savePost, sharePost, unlikePost } from "../../lib/api/social";
import { timeAgo } from "../../lib/format";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, radii, shadows, spacing, typography } from "../../theme";

type Props = {
  post: Post;
  onComment: () => void;
  onOptions: () => void;
  onMediaPress?: () => void;
};

export function PostCard({ post, onComment, onOptions, onMediaPress }: Props) {
  const [liked, setLiked] = useState(post.likedByMe ?? false);
  const [likeCount, setLikeCount] = useState(post.likeCount);
  const [saved, setSaved] = useState(post.savedByMe ?? false);
  const [expanded, setExpanded] = useState(false);
  const heartScale = useSharedValue(1);

  const heartStyle = useAnimatedStyle(() => ({
    transform: [{ scale: heartScale.value }],
  }));

  const toggleLike = async () => {
    void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Medium);
    heartScale.value = withSpring(1.35, { damping: 8 }, () => {
      heartScale.value = withSpring(1);
    });
    const next = !liked;
    setLiked(next);
    setLikeCount((c) => c + (next ? 1 : -1));
    try {
      if (next) await likePost(post.id);
      else await unlikePost(post.id);
    } catch {
      setLiked(!next);
      setLikeCount((c) => c + (next ? -1 : 1));
    }
  };

  const toggleSave = async () => {
    void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
    setSaved((s) => !s);
    try {
      await savePost(post.id);
    } catch {
      setSaved((s) => !s);
    }
  };

  const onShare = async () => {
    void Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light);
    try {
      await sharePost(post.id);
    } catch {
      /* ignore */
    }
  };

  const caption = post.caption ?? "";
  const showMore = caption.length > 120 && !expanded;

  return (
    <View style={styles.card}>
      <View style={styles.topRow}>
        <View style={styles.avatar}>
          <Text style={styles.initial}>{post.authorName.charAt(0)}</Text>
        </View>
        <View style={{ flex: 1 }}>
          <Text style={styles.authorName}>{post.authorName}</Text>
          {post.verifiedTraveler ? (
            <Text style={styles.verified}>Verified Traveler ✓</Text>
          ) : null}
          {post.taggedPlaceName ? (
            <Pressable
              onPress={() =>
                post.taggedPlaceSlug
                  ? router.push(`/places/${post.taggedPlaceSlug}` as never)
                  : undefined
              }
            >
              <Text style={styles.placeChip}>📍 {post.taggedPlaceName}</Text>
            </Pressable>
          ) : null}
        </View>
        <Text style={styles.time}>{timeAgo(post.createdAt)}</Text>
        <AnimatedPressable onPress={onOptions} scaleTo={0.9}>
          <Ionicons name="ellipsis-horizontal" size={20} color={colors.textMuted} />
        </AnimatedPressable>
      </View>

      {post.media && post.media.length > 0 ? (
        <Pressable onPress={onMediaPress}>
          {post.media.length === 1 ? (
            <Image source={{ uri: post.media[0].url }} style={styles.singleMedia} contentFit="cover" />
          ) : (
            <View style={styles.multiMedia}>
              <Image source={{ uri: post.media[0].url }} style={styles.multiMain} contentFit="cover" />
              {post.media[1] ? (
                <Image source={{ uri: post.media[1].url }} style={styles.multiHalf} contentFit="cover" />
              ) : null}
            </View>
          )}
          {post.media[0]?.type?.includes("video") ? (
            <View style={styles.playOverlay}>
              <Ionicons name="play-circle" size={48} color={colors.textInverse} />
            </View>
          ) : null}
        </Pressable>
      ) : null}

      <View style={styles.captionWrap}>
        <Text style={typography.bodyM} numberOfLines={expanded ? undefined : 3}>
          {caption}
          {showMore ? (
            <Text style={{ color: colors.accent }} onPress={() => setExpanded(true)}>
              {" "}
              ...more
            </Text>
          ) : null}
        </Text>
      </View>

      <View style={styles.actions}>
        <Pressable style={styles.action} onPress={toggleLike}>
          <Animated.Text style={heartStyle}>{liked ? "❤️" : "🤍"}</Animated.Text>
          <Text style={styles.actionLabel}>{likeCount} Like</Text>
        </Pressable>
        <Pressable style={styles.action} onPress={onComment}>
          <Text>💬</Text>
          <Text style={styles.actionLabel}>{post.commentCount} Comment</Text>
        </Pressable>
        <Pressable style={styles.action} onPress={toggleSave}>
          <Text style={{ opacity: saved ? 1 : 0.5 }}>🔖</Text>
          <Text style={[styles.actionLabel, saved && { color: colors.accent }]}>Save</Text>
        </Pressable>
        <Pressable style={styles.action} onPress={onShare}>
          <Text>↗️</Text>
          <Text style={styles.actionLabel}>Share</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    marginBottom: 12,
    ...shadows.cardShadow,
  },
  topRow: {
    flexDirection: "row",
    alignItems: "flex-start",
    padding: spacing.lg,
    gap: spacing.sm,
  },
  avatar: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: colors.primary,
    alignItems: "center",
    justifyContent: "center",
  },
  initial: { ...typography.labelM, color: colors.textInverse, fontWeight: "700" },
  authorName: { ...typography.bodyM, fontWeight: "700", color: colors.textPrimary },
  verified: { ...typography.labelS, color: colors.success },
  placeChip: { ...typography.labelS, color: colors.accent, marginTop: 2 },
  time: { ...typography.labelS, color: colors.textMuted, marginRight: spacing.xs },
  singleMedia: { width: "100%", maxHeight: 400, minHeight: 200 },
  multiMedia: { flexDirection: "row", height: 220 },
  multiMain: { flex: 1, height: "100%" },
  multiHalf: { width: "50%", height: "100%" },
  playOverlay: {
    ...StyleSheet.absoluteFillObject,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: "rgba(0,0,0,0.25)",
  },
  captionWrap: { paddingHorizontal: spacing.lg, paddingBottom: spacing.sm },
  actions: {
    flexDirection: "row",
    paddingHorizontal: spacing.lg,
    paddingVertical: 10,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  action: { flexDirection: "row", alignItems: "center", marginRight: spacing.lg, gap: 4 },
  actionLabel: { ...typography.labelS, color: colors.textSecondary },
});
