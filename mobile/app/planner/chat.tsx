import { useCallback, useState } from "react";
import {
  FlatList,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import { useMutation } from "@tanstack/react-query";
import { chatPlanner } from "../../src/lib/api/planner";
import { getApiErrorMessage } from "../../src/lib/api/errors";
import { ScreenHeader } from "../../src/components/ui";
import { colors, radii, spacing, typography } from "../../src/theme";

type ChatMessage = { id: string; role: "user" | "assistant"; text: string };

export default function PlannerChatScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const sessionId = Array.isArray(id) ? id[0] : id;
  const [input, setInput] = useState("");
  const [messages, setMessages] = useState<ChatMessage[]>([
    { id: "welcome", role: "assistant", text: "Ask me to refine your itinerary, budget, or activities." },
  ]);

  const { mutate, isPending } = useMutation({
    mutationFn: (message: string) => {
      if (!sessionId) throw new Error("Missing session");
      return chatPlanner(sessionId, message);
    },
    onSuccess: (res, message) => {
      setMessages((prev) => [
        ...prev,
        { id: `u-${Date.now()}`, role: "user", text: message },
        { id: `a-${Date.now()}`, role: "assistant", text: res.data.reply },
      ]);
      setInput("");
    },
    onError: (err) => {
      setMessages((prev) => [
        ...prev,
        {
          id: `e-${Date.now()}`,
          role: "assistant",
          text: getApiErrorMessage(err, "Could not refine the plan. Please try again."),
        },
      ]);
    },
  });

  const send = useCallback(() => {
    const trimmed = input.trim();
    if (!trimmed || isPending) return;
    mutate(trimmed);
  }, [input, isPending, mutate]);

  return (
    <KeyboardAvoidingView
      style={styles.root}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
      keyboardVerticalOffset={8}
    >
      <ScreenHeader
        title="Refine plan"
        onBack={() => router.back()}
        right={
          sessionId ? (
            <Pressable onPress={() => router.push(`/planner/results/${sessionId}` as never)}>
              <Text style={styles.link}>Results</Text>
            </Pressable>
          ) : null
        }
      />
      <FlatList
        data={messages}
        keyExtractor={(m) => m.id}
        contentContainerStyle={styles.list}
        renderItem={({ item }) => (
          <View
            style={[
              styles.bubble,
              item.role === "user" ? styles.userBubble : styles.assistantBubble,
            ]}
          >
            <Text style={[styles.bubbleText, item.role === "user" && styles.userText]}>{item.text}</Text>
          </View>
        )}
      />
      <View style={styles.composer}>
        <TextInput
          value={input}
          onChangeText={setInput}
          placeholder="Ask to change hotels, add activities..."
          placeholderTextColor={colors.textMuted}
          style={styles.input}
          multiline
        />
        <Pressable onPress={send} style={[styles.sendBtn, isPending && styles.sendDisabled]}>
          <Text style={styles.sendLabel}>{isPending ? "..." : "Send"}</Text>
        </Pressable>
      </View>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  link: { ...typography.labelM, color: colors.accent },
  list: { padding: spacing.lg, paddingBottom: spacing.md },
  bubble: {
    maxWidth: "85%",
    padding: spacing.md,
    borderRadius: radii.lg,
    marginBottom: spacing.sm,
  },
  userBubble: {
    alignSelf: "flex-end",
    backgroundColor: colors.accent,
  },
  assistantBubble: {
    alignSelf: "flex-start",
    backgroundColor: colors.surface,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  bubbleText: { ...typography.bodyM, color: colors.textPrimary },
  userText: { color: colors.textInverse },
  composer: {
    flexDirection: "row",
    alignItems: "flex-end",
    gap: spacing.sm,
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
  input: {
    flex: 1,
    ...typography.bodyM,
    color: colors.textPrimary,
    maxHeight: 100,
    paddingVertical: spacing.sm,
  },
  sendBtn: {
    backgroundColor: colors.primary,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    borderRadius: radii.pill,
  },
  sendDisabled: { opacity: 0.5 },
  sendLabel: { ...typography.labelM, color: colors.textInverse },
});
