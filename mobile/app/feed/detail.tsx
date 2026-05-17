import { useCallback, useEffect, useState } from "react";
import { KeyboardAvoidingView, Platform, Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { useLocalSearchParams, router } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import * as Haptics from "expo-haptics";
import { PostCard } from "../../src/components/feed/PostCard";
import { Input } from "../../src/components/ui";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { addComment, getComments, type Comment, type Post } from "../../src/lib/api/social";
import { fetchFeedByMode } from "../../src/lib/api/social";
import { timeAgo } from "../../src/lib/format";
import { useAuth } from "../../src/store/auth";
import { colors, spacing, typography } from "../../src/theme";

export default function PostDetailScreen() {
  const { postId } = useLocalSearchParams<{ postId: string }>();
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const [post, setPost] = useState<Post | null>(null);
  const [comments, setComments] = useState<Comment[]>([]);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);

  const load = useCallback(async () => {
    const feed = await fetchFeedByMode("trending");
    const found = feed.content.find((p) => p.id === postId);
    if (found) setPost(found);
    if (postId) {
      const c = await getComments(postId);
      setComments(Array.isArray(c) ? c : []);
    }
  }, [postId]);

  useEffect(() => {
    void load();
  }, [load]);

  const send = async () => {
    if (!text.trim() || !postId || !user) return;
    setSending(true);
    try {
      const c = await addComment(postId, text.trim(), user.fullName);
      setComments((prev) => [...prev, c]);
      setText("");
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
    } finally {
      setSending(false);
    }
  };

  if (!post) {
    return (
      <View style={[styles.root, { paddingTop: insets.top }]}>
        <Text style={typography.bodyM}>Loading post…</Text>
      </View>
    );
  }

  return (
    <KeyboardAvoidingView
      style={[styles.root, { paddingTop: insets.top }]}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
      keyboardVerticalOffset={80}
    >
      <View style={styles.topBar}>
        <AnimatedPressable onPress={() => router.back()}>
          <Ionicons name="chevron-back" size={28} color={colors.primary} />
        </AnimatedPressable>
        <Text style={typography.headingM}>Comments</Text>
        <View style={{ width: 28 }} />
      </View>

      <FlashList
        data={comments}
        ListHeaderComponent={
          <PostCard post={post} onComment={() => {}} onOptions={() => {}} />
        }
        keyExtractor={(c) => c.id}
        contentContainerStyle={{ paddingBottom: 100 }}
        keyboardDismissMode="on-drag"
        renderItem={({ item }) => (
          <View style={styles.comment}>
            <View style={styles.cAvatar}>
              <Text style={styles.cInitial}>{item.authorName.charAt(0)}</Text>
            </View>
            <View style={{ flex: 1 }}>
              <Text style={typography.bodyM}>
                <Text style={{ fontWeight: "700" }}>{item.authorName}</Text> {item.content}
              </Text>
              <Text style={[typography.labelS, { color: colors.textMuted, marginTop: 4 }]}>
                {timeAgo(item.createdAt)} · Reply
              </Text>
            </View>
          </View>
        )}
      />

      <View style={[styles.inputBar, { paddingBottom: insets.bottom + spacing.sm }]}>
        <Input label="" value={text} onChangeText={setText} placeholder="Add a comment…" style={{ flex: 1 }} />
        <Pressable onPress={send} disabled={sending} style={styles.sendBtn}>
          <Ionicons name="send" size={20} color={colors.textInverse} />
        </Pressable>
      </View>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  topBar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingHorizontal: spacing.lg,
    paddingBottom: spacing.sm,
  },
  comment: {
    flexDirection: "row",
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    gap: spacing.md,
  },
  cAvatar: {
    width: 32,
    height: 32,
    borderRadius: 16,
    backgroundColor: colors.surfaceAlt,
    alignItems: "center",
    justifyContent: "center",
  },
  cInitial: { ...typography.labelS, color: colors.primary },
  inputBar: {
    flexDirection: "row",
    alignItems: "center",
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.sm,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
    gap: spacing.sm,
  },
  sendBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: colors.accent,
    alignItems: "center",
    justifyContent: "center",
  },
});
