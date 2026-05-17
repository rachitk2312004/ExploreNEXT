import { useState } from "react";
import { Image } from "expo-image";
import {
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import * as ImagePicker from "expo-image-picker";
import { router } from "expo-router";
import BottomSheet, { BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import Toast from "react-native-toast-message";
import * as Haptics from "expo-haptics";
import { Ionicons } from "@expo/vector-icons";
import { createPost } from "../../src/lib/api/social";
import { searchPlaces, type PlaceCard } from "../../src/lib/api/places";
import { useAuth } from "../../src/store/auth";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { Button, Input, ScreenHeader } from "../../src/components/ui";
import { colors, radii, spacing, typography } from "../../src/theme";

type MediaPick = { uri: string; name: string; type: string };

export default function CreatePostComposer() {
  const insets = useSafeAreaInsets();
  const user = useAuth((s) => s.user);
  const [caption, setCaption] = useState("");
  const [media, setMedia] = useState<MediaPick[]>([]);
  const [loading, setLoading] = useState(false);
  const [placeSheet, setPlaceSheet] = useState(false);
  const [placeQuery, setPlaceQuery] = useState("");
  const [places, setPlaces] = useState<PlaceCard[]>([]);
  const [tagged, setTagged] = useState<PlaceCard | null>(null);

  const pickMedia = async () => {
    const res = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ["images", "videos"],
      allowsMultipleSelection: true,
      quality: 0.85,
    });
    if (res.canceled) return;
    setMedia((prev) => [
      ...prev,
      ...res.assets.map((a) => ({
        uri: a.uri,
        name: a.fileName ?? `media-${Date.now()}.jpg`,
        type: a.mimeType ?? "image/jpeg",
      })),
    ]);
  };

  const searchPlacesList = async (q: string) => {
    setPlaceQuery(q);
    if (q.length < 2) {
      setPlaces([]);
      return;
    }
    const res = await searchPlaces({ q, size: 8 }).catch(() => ({ content: [] }));
    setPlaces(res.content ?? []);
  };

  const publish = async () => {
    if (!user) {
      Toast.show({ type: "error", text1: "Sign in required" });
      return;
    }
    setLoading(true);
    try {
      await createPost(
        {
          caption,
          authorName: user.fullName,
          taggedPlaceName: tagged?.name,
          taggedPlaceSlug: tagged?.slug,
          isPublic: true,
        },
        media
      );
      void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      router.back();
    } catch {
      Toast.show({ type: "error", text1: "Could not publish post" });
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={[styles.root, { paddingTop: insets.top }]}
      behavior={Platform.OS === "ios" ? "padding" : undefined}
    >
      <ScreenHeader title="Share adventure" />
      <ScrollView contentContainerStyle={styles.scroll} keyboardDismissMode="on-drag">
        <Pressable style={styles.mediaZone} onPress={pickMedia}>
          <Ionicons name="images-outline" size={32} color={colors.textMuted} />
          <Text style={[typography.labelM, { color: colors.textMuted, marginTop: spacing.sm }]}>
            Tap to add photos or video
          </Text>
        </Pressable>
        {media.length > 0 ? (
          <ScrollView horizontal style={{ marginTop: spacing.md }}>
            {media.map((m) => (
              <Image key={m.uri} source={{ uri: m.uri }} style={styles.thumb} />
            ))}
          </ScrollView>
        ) : null}

        <Input
          label=""
          value={caption}
          onChangeText={setCaption}
          placeholder="Write a caption…"
          multiline
          style={[styles.caption, { fontFamily: "DMSans_400Regular", fontSize: 17 }]}
        />

        <AnimatedPressable onPress={() => setPlaceSheet(true)} style={styles.tagPlace}>
          <Text style={typography.bodyM}>📍 Tag a Place</Text>
          {tagged ? <Text style={{ color: colors.accent }}>{tagged.name}</Text> : null}
        </AnimatedPressable>
      </ScrollView>

      <View style={[styles.footer, { paddingBottom: insets.bottom + spacing.md }]}>
        <Button label="Share Your Adventure" onPress={publish} loading={loading} style={{ height: 60 }} />
      </View>

      <BottomSheet index={placeSheet ? 0 : -1} enablePanDownToClose onClose={() => setPlaceSheet(false)} snapPoints={["50%"]}>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Tag a place</Text>
          <Input label="Search" value={placeQuery} onChangeText={searchPlacesList} />
          {places.map((p) => (
            <Pressable
              key={p.id}
              style={styles.placeRow}
              onPress={() => {
                setTagged(p);
                setPlaceSheet(false);
              }}
            >
              <Text style={typography.bodyM}>{p.name}</Text>
              <Text style={[typography.labelS, { color: colors.textMuted }]}>{p.city}</Text>
            </Pressable>
          ))}
        </BottomSheetScrollView>
      </BottomSheet>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  scroll: { padding: spacing.lg, paddingBottom: 120 },
  mediaZone: {
    height: 120,
    borderRadius: radii.lg,
    borderWidth: 2,
    borderStyle: "dashed",
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surfaceAlt,
  },
  thumb: { width: 80, height: 80, borderRadius: radii.md, marginRight: spacing.sm },
  caption: { minHeight: 120, textAlignVertical: "top", marginTop: spacing.lg },
  tagPlace: {
    marginTop: spacing.lg,
    padding: spacing.lg,
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    borderWidth: 1,
    borderColor: colors.border,
  },
  footer: { padding: spacing.lg, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.border, backgroundColor: colors.surface },
  placeRow: { paddingVertical: spacing.md, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
});
