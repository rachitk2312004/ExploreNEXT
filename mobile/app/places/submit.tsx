import { useCallback, useEffect, useRef, useState, type ComponentProps } from "react";
import {
  Image,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import * as ImagePicker from "expo-image-picker";
import * as Location from "expo-location";
import DateTimePicker from "@react-native-community/datetimepicker";
import BottomSheet, { BottomSheetBackdrop, BottomSheetScrollView } from "@gorhom/bottom-sheet";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import Toast from "react-native-toast-message";
import { Button, Card, Input, ScreenHeader } from "../../src/components/ui";
import { AnimatedPressable } from "../../src/components/ui/AnimatedPressable";
import { getCategoryUi } from "../../src/constants/place-categories";
import { getCategories, submitPlace, uploadPlaceMedia, type PlaceCategory } from "../../src/lib/api/places";
import { colors, radii, spacing, typography } from "../../src/theme";

type Photo = { uri: string; name: string; type: string };

export default function SuggestPlaceScreen() {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [address, setAddress] = useState("");
  const [city, setCity] = useState("");
  const [state, setState] = useState("");
  const [categoryIds, setCategoryIds] = useState<string[]>([]);
  const [categories, setCategories] = useState<PlaceCategory[]>([]);
  const [photos, setPhotos] = useState<Photo[]>([]);
  const [catOpen, setCatOpen] = useState(false);
  const [freeEntry, setFreeEntry] = useState(true);
  const [price, setPrice] = useState("");
  const [visitTime, setVisitTime] = useState<string | null>(null);
  const [openTime, setOpenTime] = useState<Date | null>(null);
  const [closeTime, setCloseTime] = useState<Date | null>(null);
  const [showOpen, setShowOpen] = useState(false);
  const [showClose, setShowClose] = useState(false);
  const [ageRestrict, setAgeRestrict] = useState(false);
  const [minAge, setMinAge] = useState("");
  const [lat, setLat] = useState<number | null>(null);
  const [lng, setLng] = useState<number | null>(null);
  const [latText, setLatText] = useState("");
  const [lngText, setLngText] = useState("");
  const [pinning, setPinning] = useState(false);
  const [loading, setLoading] = useState(false);
  const sheetRef = useRef<BottomSheet>(null);

  useEffect(() => {
    getCategories().then(setCategories);
  }, []);

  const backdrop = useCallback(
    (props: ComponentProps<typeof BottomSheetBackdrop>) => (
      <BottomSheetBackdrop {...props} disappearsOnIndex={-1} appearsOnIndex={0} opacity={0.5} />
    ),
    []
  );

  const pickPhotos = async () => {
    const res = await ImagePicker.launchImageLibraryAsync({
      allowsMultipleSelection: true,
      selectionLimit: 10 - photos.length,
      quality: 0.8,
    });
    if (!res.canceled) {
      setPhotos((p) => [
        ...p,
        ...res.assets.map((a) => ({
          uri: a.uri,
          name: a.fileName ?? "photo.jpg",
          type: a.mimeType ?? "image/jpeg",
        })),
      ]);
    }
  };

  const formatTime = (d: Date | null) =>
    d ? d.toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit", hour12: false }) : "";

  const applyCoords = (nextLat: number, nextLng: number) => {
    setLat(nextLat);
    setLng(nextLng);
    setLatText(nextLat.toFixed(6));
    setLngText(nextLng.toFixed(6));
  };

  const pinCurrentLocation = async () => {
    setPinning(true);
    try {
      const { status } = await Location.requestForegroundPermissionsAsync();
      if (status !== "granted") {
        Toast.show({ type: "error", text1: "Location permission required" });
        return;
      }
      const pos = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
      applyCoords(pos.coords.latitude, pos.coords.longitude);
      Toast.show({ type: "success", text1: "Location pinned" });
    } catch {
      Toast.show({ type: "error", text1: "Could not read location" });
    } finally {
      setPinning(false);
    }
  };

  const submit = async () => {
    if (!name || !city || categoryIds.length === 0) {
      Toast.show({ type: "error", text1: "Fill required fields" });
      return;
    }
    const parsedLat = lat ?? Number(latText);
    const parsedLng = lng ?? Number(lngText);
    if (!Number.isFinite(parsedLat) || !Number.isFinite(parsedLng)) {
      Toast.show({ type: "error", text1: "Pin a location or enter coordinates" });
      return;
    }
    setLoading(true);
    try {
      const place = await submitPlace({
        name,
        fullDescription: description,
        shortDescription: description.slice(0, 120),
        city,
        state,
        latitude: parsedLat,
        longitude: parsedLng,
        categoryIds,
        timing: {
          openingTime: formatTime(openTime),
          closingTime: formatTime(closeTime),
          bestVisitTime: visitTime ?? undefined,
        },
        ticket: {
          freeEntry,
          adultPrice: freeEntry ? undefined : parseFloat(price) || undefined,
          currency: "INR",
        },
      });
      for (let i = 0; i < photos.length; i++) {
        await uploadPlaceMedia(place.id, photos[i].uri, photos[i].name, photos[i].type, i);
      }
      router.replace("/places/submit-success" as never);
    } catch (e: unknown) {
      Toast.show({
        type: "error",
        text1: "Submission failed",
        text2: e instanceof Error ? e.message : "Try again",
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined}>
      <ScreenHeader title="Share a Hidden Gem" />
      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <Text style={styles.sub}>Help fellow travelers discover new places</Text>

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>Basic Info</Text>
          <Input label="Place Name" value={name} onChangeText={setName} leftIcon="location-outline" />
          <Pressable style={styles.picker} onPress={() => { setCatOpen(true); sheetRef.current?.expand(); }}>
            <Text style={typography.labelM}>Category</Text>
            <Text style={styles.pickerVal}>
              {categoryIds.length
                ? categories.filter((c) => categoryIds.includes(c.id)).map((c) => c.name).join(", ")
                : "Select categories"}
            </Text>
          </Pressable>
          <Input
            label="Description"
            value={description}
            onChangeText={(t) => setDescription(t.slice(0, 500))}
            multiline
            style={{ minHeight: 100, marginTop: spacing.md }}
          />
          <Text style={styles.counter}>{description.length}/500</Text>
        </Card>

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>Location</Text>
          <Input label="Address" value={address} onChangeText={setAddress} />
          <View style={styles.row}>
            <View style={{ flex: 1 }}>
              <Input label="City" value={city} onChangeText={setCity} />
            </View>
            <View style={{ flex: 1, marginLeft: spacing.md }}>
              <Input label="State" value={state} onChangeText={setState} />
            </View>
          </View>
          <Button
            label={pinning ? "Pinning…" : "Use current location"}
            variant="secondary"
            disabled={pinning}
            onPress={() => void pinCurrentLocation()}
            style={{ marginTop: spacing.md }}
          />
          <View style={[styles.row, { marginTop: spacing.md }]}>
            <View style={{ flex: 1 }}>
              <Input
                label="Latitude"
                value={latText}
                onChangeText={(t) => {
                  setLatText(t);
                  const n = Number(t);
                  setLat(Number.isFinite(n) ? n : null);
                }}
                keyboardType="decimal-pad"
              />
            </View>
            <View style={{ flex: 1, marginLeft: spacing.md }}>
              <Input
                label="Longitude"
                value={lngText}
                onChangeText={(t) => {
                  setLngText(t);
                  const n = Number(t);
                  setLng(Number.isFinite(n) ? n : null);
                }}
                keyboardType="decimal-pad"
              />
            </View>
          </View>
          <Text style={styles.coords}>
            {lat != null && lng != null
              ? `${lat.toFixed(4)}, ${lng.toFixed(4)}`
              : "No coordinates yet — pin or enter lat/lng"}
          </Text>
        </Card>

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>Photos / Videos</Text>
          <Pressable style={styles.upload} onPress={pickPhotos}>
            <Ionicons name="images-outline" size={28} color={colors.textMuted} />
            <Text style={styles.uploadText}>Add photos (1–10)</Text>
          </Pressable>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.md }}>
            {photos.map((p, i) => (
              <View key={p.uri} style={styles.thumbWrap}>
                <Image source={{ uri: p.uri }} style={styles.thumb} />
                <Pressable style={styles.remove} onPress={() => setPhotos((arr) => arr.filter((_, j) => j !== i))}>
                  <Ionicons name="close" size={16} color={colors.textInverse} />
                </Pressable>
              </View>
            ))}
            {photos.length < 10 ? (
              <Pressable style={styles.addChip} onPress={pickPhotos}>
                <Ionicons name="add" size={28} color={colors.accent} />
              </Pressable>
            ) : null}
          </ScrollView>
        </Card>

        <Card style={styles.card}>
          <Text style={styles.cardTitle}>Visit Info</Text>
          <View style={styles.row}>
            <Pressable style={styles.timeField} onPress={() => setShowOpen(true)}>
              <Text style={typography.labelM}>Opens</Text>
              <Text>{formatTime(openTime) || "Select"}</Text>
            </Pressable>
            <Pressable style={[styles.timeField, { marginLeft: spacing.md }]} onPress={() => setShowClose(true)}>
              <Text style={typography.labelM}>Closes</Text>
              <Text>{formatTime(closeTime) || "Select"}</Text>
            </Pressable>
          </View>
          {showOpen && (
            <DateTimePicker value={openTime ?? new Date()} mode="time" onChange={(_, d) => { setShowOpen(false); if (d) setOpenTime(d); }} />
          )}
          {showClose && (
            <DateTimePicker value={closeTime ?? new Date()} mode="time" onChange={(_, d) => { setShowClose(false); if (d) setCloseTime(d); }} />
          )}
          <Text style={[typography.labelM, { marginTop: spacing.lg }]}>Best time to visit</Text>
          <View style={styles.visitRow}>
            {["Morning", "Afternoon", "Evening"].map((t) => (
              <AnimatedPressable
                key={t}
                onPress={() => setVisitTime(visitTime === t ? null : t)}
                style={[styles.visitChip, visitTime === t && styles.visitChipOn]}
              >
                <Text style={[typography.labelM, { color: visitTime === t ? colors.textInverse : colors.textPrimary }]}>{t}</Text>
              </AnimatedPressable>
            ))}
          </View>
          <View style={styles.toggleRow}>
            <Text style={typography.bodyM}>Free entry</Text>
            <Pressable onPress={() => setFreeEntry((f) => !f)}>
              <Ionicons name={freeEntry ? "toggle" : "toggle-outline"} size={40} color={colors.accent} />
            </Pressable>
          </View>
          {!freeEntry ? (
            <Input label="Price (INR)" value={price} onChangeText={setPrice} keyboardType="numeric" style={{ marginTop: spacing.md }} />
          ) : null}
          <View style={[styles.toggleRow, { marginTop: spacing.md }]}>
            <Text style={typography.bodyM}>Age restriction</Text>
            <Pressable onPress={() => setAgeRestrict((a) => !a)}>
              <Ionicons name={ageRestrict ? "toggle" : "toggle-outline"} size={40} color={colors.accent} />
            </Pressable>
          </View>
          {ageRestrict ? (
            <Input label="Minimum age" value={minAge} onChangeText={setMinAge} keyboardType="numeric" style={{ marginTop: spacing.sm }} />
          ) : null}
        </Card>

        <Button label="Submit for Review" onPress={submit} loading={loading} style={{ marginTop: spacing.lg }} />
      </ScrollView>

      <BottomSheet ref={sheetRef} index={-1} snapPoints={["50%"]} enablePanDownToClose backdropComponent={backdrop}>
        <BottomSheetScrollView contentContainerStyle={{ padding: spacing.lg }}>
          <Text style={typography.headingM}>Select category</Text>
          <View style={styles.catGrid}>
            {categories.map((c) => {
              const ui = getCategoryUi(c.slug);
              const on = categoryIds.includes(c.id);
              return (
                <AnimatedPressable
                  key={c.id}
                  onPress={() =>
                    setCategoryIds((ids) =>
                      on ? ids.filter((x) => x !== c.id) : [...ids, c.id]
                    )
                  }
                  style={[styles.catChip, on && styles.catChipOn]}
                >
                  <Text>{ui.emoji}</Text>
                  <Text style={typography.labelS}>{ui.label}</Text>
                </AnimatedPressable>
              );
            })}
          </View>
          <Button label="Done" onPress={() => sheetRef.current?.close()} style={{ marginTop: spacing.lg }} />
        </BottomSheetScrollView>
      </BottomSheet>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: colors.bg },
  scroll: { padding: spacing.lg, paddingBottom: spacing.giant },
  sub: { ...typography.bodyM, color: colors.textSecondary, textAlign: "center", marginBottom: spacing.lg },
  card: { marginBottom: spacing.lg },
  cardTitle: { ...typography.headingS, color: colors.primary, marginBottom: spacing.lg },
  picker: { marginTop: spacing.md, padding: spacing.md, backgroundColor: colors.surface, borderRadius: radii.md, borderWidth: 1.5, borderColor: colors.border },
  pickerVal: { ...typography.bodyM, color: colors.textPrimary, marginTop: spacing.xs },
  counter: { ...typography.labelS, color: colors.textMuted, textAlign: "right", marginTop: spacing.xs },
  row: { flexDirection: "row" },
  coords: { ...typography.monoS, color: colors.textMuted, marginTop: spacing.sm },
  upload: {
    borderWidth: 1.5,
    borderStyle: "dashed",
    borderColor: colors.border,
    borderRadius: radii.md,
    padding: spacing.xxl,
    alignItems: "center",
  },
  uploadText: { ...typography.bodyS, color: colors.textSecondary, marginTop: spacing.sm },
  thumbWrap: { marginRight: spacing.sm, position: "relative" },
  thumb: { width: 72, height: 72, borderRadius: 8 },
  remove: { position: "absolute", top: 4, right: 4, backgroundColor: colors.danger, borderRadius: 10, padding: 2 },
  addChip: { width: 72, height: 72, borderRadius: 8, borderWidth: 1.5, borderColor: colors.accent, alignItems: "center", justifyContent: "center" },
  timeField: { flex: 1, padding: spacing.md, backgroundColor: colors.surface, borderRadius: radii.md, borderWidth: 1.5, borderColor: colors.border },
  visitRow: { flexDirection: "row", gap: spacing.sm, marginTop: spacing.sm },
  visitChip: { paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: 22, borderWidth: 1.5, borderColor: colors.border },
  visitChipOn: { backgroundColor: colors.accent, borderColor: colors.accent },
  toggleRow: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
  catGrid: { flexDirection: "row", flexWrap: "wrap", gap: spacing.sm, marginTop: spacing.lg },
  catChip: { width: "30%", alignItems: "center", padding: spacing.sm, borderRadius: radii.md, borderWidth: 1.5, borderColor: colors.border },
  catChipOn: { borderColor: colors.accent, backgroundColor: colors.accentLight },
});
