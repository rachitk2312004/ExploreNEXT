import { useCallback, useEffect, useState } from "react";
import { Pressable, StyleSheet, Text, View } from "react-native";
import { FlashList } from "@shopify/flash-list";
import { router, useLocalSearchParams } from "expo-router";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { Ionicons } from "@expo/vector-icons";
import { getMessages, sendMessage } from "../../../src/lib/api/bookings";
import { Input } from "../../../src/components/ui";
import { AnimatedPressable } from "../../../src/components/ui/AnimatedPressable";
import { colors, radii, spacing, typography } from "../../../src/theme";

type Msg = { id: string; content: string; senderId: string; createdAt: string; isSystem?: boolean };

export default function AdminChatScreen() {
  const { roomId } = useLocalSearchParams<{ roomId: string }>();
  const insets = useSafeAreaInsets();
  const [messages, setMessages] = useState<Msg[]>([]);
  const [text, setText] = useState("");
  const adminId = "admin";

  const load = useCallback(async () => {
    if (!roomId) return;
    try {
      const res = await getMessages(roomId);
      const list = res.data?.content ?? [];
      setMessages(
        list.map((m: Msg) => ({
          ...m,
          isSystem: m.content.includes("Approved"),
        }))
      );
    } catch {
      setMessages([
        { id: "1", content: "Application Approved ✓", senderId: "system", createdAt: new Date().toISOString(), isSystem: true },
        { id: "2", content: "Thank you! When can we list inventory?", senderId: "partner", createdAt: new Date().toISOString() },
      ]);
    }
  }, [roomId]);

  useEffect(() => {
    void load();
  }, [load]);

  const send = async () => {
    if (!text.trim() || !roomId) return;
    const msg: Msg = { id: Date.now().toString(), content: text, senderId: adminId, createdAt: new Date().toISOString() };
    setMessages((m) => [...m, msg]);
    setText("");
    await sendMessage(roomId, text).catch(() => undefined);
  };

  return (
    <View style={[styles.root, { paddingTop: insets.top }]}>
      <View style={styles.header}>
        <AnimatedPressable onPress={() => router.back()}>
          <Ionicons name="chevron-back" size={28} color={colors.primary} />
        </AnimatedPressable>
        <Text style={typography.headingM}>Partner chat</Text>
        <View style={{ width: 28 }} />
      </View>

      <FlashList
        data={messages}
        contentContainerStyle={{ padding: spacing.lg, flexGrow: 1, justifyContent: "flex-end" }}
        keyExtractor={(m) => m.id}
        renderItem={({ item }) =>
          item.isSystem ? (
            <View style={styles.system}>
              <Text style={typography.labelS}>{item.content}</Text>
            </View>
          ) : (
            <View style={[styles.bubble, item.senderId === adminId ? styles.bubbleRight : styles.bubbleLeft]}>
              <Text style={{ color: item.senderId === adminId ? colors.textInverse : colors.textPrimary }}>
                {item.content}
              </Text>
            </View>
          )
        }
      />

      <View style={[styles.inputBar, { paddingBottom: insets.bottom + spacing.sm }]}>
        <Ionicons name="attach" size={24} color={colors.textMuted} />
        <Input label="" value={text} onChangeText={setText} placeholder="Message…" style={{ flex: 1, marginHorizontal: spacing.sm }} />
        <Pressable onPress={send} style={styles.send}>
          <Ionicons name="arrow-forward" size={20} color={colors.textInverse} />
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  header: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingHorizontal: spacing.lg, paddingBottom: spacing.sm },
  bubble: { maxWidth: "80%", padding: spacing.md, borderRadius: 16, marginVertical: spacing.xs },
  bubbleRight: { alignSelf: "flex-end", backgroundColor: colors.accent },
  bubbleLeft: { alignSelf: "flex-start", backgroundColor: colors.surface, borderWidth: 1, borderColor: colors.border },
  system: { alignSelf: "center", backgroundColor: colors.surfaceAlt, paddingHorizontal: spacing.md, paddingVertical: spacing.xs, borderRadius: radii.pill, marginVertical: spacing.sm },
  inputBar: { flexDirection: "row", alignItems: "center", paddingHorizontal: spacing.lg, paddingTop: spacing.sm, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border, backgroundColor: colors.surface },
  send: { width: 44, height: 44, borderRadius: 22, backgroundColor: colors.accent, alignItems: "center", justifyContent: "center" },
});
