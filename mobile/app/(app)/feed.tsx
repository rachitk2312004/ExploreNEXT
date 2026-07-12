import { useCallback, useRef, useState } from "react";
import { RefreshControl, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router, useFocusEffect } from "expo-router";
import BottomSheet, { BottomSheetView } from "@gorhom/bottom-sheet";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { FeedHeader } from "../../src/components/feed/FeedHeader";
import { FeedModeTabs } from "../../src/components/feed/FeedModeTabs";
import { PostCard } from "../../src/components/feed/PostCard";
import { EmptyState, Skeleton } from "../../src/components/ui";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import {
  fetchFeedByMode,
  reportContent,
  type FeedMode,
  type Post,
} from "../../src/lib/api/social";
import { notificationsUnreadCount } from "../../src/lib/api/notifications";
import { colors, spacing, typography } from "../../src/theme";

export default function SocialFeedScreen() {
  const insets = useSafeAreaInsets();
  const [mode, setMode] = useState<FeedMode>("trending");
  const [posts, setPosts] = useState<Post[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [unread, setUnread] = useState(0);
  const [optionsPost, setOptionsPost] = useState<Post | null>(null);
  const optionsRef = useRef<BottomSheet>(null);

  const load = useCallback(async () => {
    try {
      const feed = await fetchFeedByMode(mode);
      setPosts(feed.content ?? []);
      const unreadRes = await notificationsUnreadCount().catch(() => null);
      setUnread(unreadRes?.data?.count ?? 0);
    } catch {
      setPosts([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [mode]);

  useFocusEffect(
    useCallback(() => {
      setLoading(true);
      void load();
    }, [load])
  );

  const openOptions = (post: Post) => {
    setOptionsPost(post);
    optionsRef.current?.expand();
  };

  return (
    <View style={[styles.root, { paddingBottom: insets.bottom }]}>
      <FeedHeader unread={unread} />
      <FeedModeTabs
        mode={mode}
        onChange={(m) => {
          setMode(m);
          setLoading(true);
          void fetchFeedByMode(m).then((feed) => {
            setPosts(feed.content ?? []);
            setLoading(false);
          });
        }}
      />

      {loading ? (
        <View style={{ padding: spacing.lg }}>
          <Skeleton width="100%" height={400} borderRadius={0} />
        </View>
      ) : (
        <FlashList
          data={posts}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => {
                setRefreshing(true);
                void load();
              }}
              tintColor={colors.accent}
            />
          }
          contentContainerStyle={{ paddingBottom: 100 }}
          keyboardDismissMode="on-drag"
          keyExtractor={(p) => p.id}
          ListEmptyComponent={
            <EmptyState
              title="No posts yet"
              subtitle={mode === "following" ? "Follow travelers to see their adventures" : "Be the first to share"}
              icon="images-outline"
              actionLabel="Create post"
              onAction={() => router.push("/feed/create" as never)}
            />
          }
          renderItem={({ item }) => (
            <PostCard
              post={item}
              onComment={() =>
                router.push({ pathname: "/feed/detail", params: { postId: item.id } } as never)
              }
              onOptions={() => openOptions(item)}
              onMediaPress={() =>
                router.push({ pathname: "/feed/detail", params: { postId: item.id } } as never)
              }
            />
          )}
        />
      )}

      <AnimatedPressable
        style={[styles.fab, { bottom: insets.bottom + 80 }]}
        onPress={() => router.push("/feed/create" as never)}
        scaleTo={0.94}
      >
        <Text style={styles.fabIcon}>✏️</Text>
      </AnimatedPressable>

      <BottomSheet ref={optionsRef} index={-1} enablePanDownToClose snapPoints={["28%"]}>
        <BottomSheetView style={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Post options</Text>
          <AnimatedPressable
            style={styles.optionRow}
            onPress={async () => {
              if (optionsPost) {
                await reportContent({
                  entityType: "POST",
                  entityId: optionsPost.id,
                  reason: "Inappropriate",
                }).catch(() => undefined);
              }
              optionsRef.current?.close();
            }}
          >
            <Text style={typography.bodyM}>Report</Text>
          </AnimatedPressable>
          <AnimatedPressable
            style={styles.optionRow}
            onPress={() => {
              optionsRef.current?.close();
            }}
          >
            <Text style={[typography.bodyM, { color: colors.accent }]}>Save</Text>
          </AnimatedPressable>
        </BottomSheetView>
      </BottomSheet>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  fab: {
    position: "absolute",
    right: spacing.lg,
    width: 56,
    height: 56,
    borderRadius: 28,
    backgroundColor: colors.accent,
    alignItems: "center",
    justifyContent: "center",
    shadowColor: colors.accent,
    shadowOpacity: 0.4,
    shadowRadius: 8,
    elevation: 6,
  },
  fabIcon: { fontSize: 22 },
  optionRow: { paddingVertical: spacing.lg, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
});
