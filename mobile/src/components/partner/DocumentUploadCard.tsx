import { StyleSheet, Text, View } from "react-native";
import * as ImagePicker from "expo-image-picker";
import { Ionicons } from "@expo/vector-icons";
import { AnimatedPressable } from "../ui/AnimatedPressable";
import { colors, radii, spacing, typography } from "../../theme";

export type PickedDoc = {
  id: string;
  name: string;
  size?: number;
  uri: string;
  mimeType?: string;
};

type Props = {
  title: string;
  subtitle: string;
  files: PickedDoc[];
  onAdd: (file: PickedDoc) => void;
  onRemove: (id: string) => void;
};

export function DocumentUploadCard({ title, subtitle, files, onAdd, onRemove }: Props) {
  const pick = async () => {
    const res = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ["images"],
      quality: 0.85,
    });
    if (res.canceled || !res.assets?.[0]) return;
    const a = res.assets[0];
    const name = a.fileName ?? `document-${Date.now()}.jpg`;
    onAdd({
      id: `${Date.now()}-${name}`,
      name,
      size: a.fileSize,
      uri: a.uri,
      mimeType: a.mimeType ?? "image/jpeg",
    });
  };

  return (
    <View style={styles.wrap}>
      <Text style={typography.headingS}>{title}</Text>
      <Text style={[typography.bodyS, { color: colors.textSecondary, marginTop: spacing.xs }]}>{subtitle}</Text>
      <AnimatedPressable onPress={pick} style={styles.zone}>
        <Ionicons name="cloud-upload-outline" size={28} color={colors.textMuted} />
        <Text style={[typography.labelM, { color: colors.textMuted, marginTop: spacing.sm }]}>Tap to upload</Text>
      </AnimatedPressable>
      {files.map((f) => (
        <View key={f.id} style={styles.fileRow}>
          <Ionicons
            name={f.mimeType?.includes("pdf") ? "document-text" : "image"}
            size={24}
            color={colors.primary}
          />
          <View style={{ flex: 1, marginLeft: spacing.md }}>
            <Text style={typography.bodyM} numberOfLines={1}>
              {f.name}
            </Text>
            {f.size ? (
              <Text style={[typography.labelS, { color: colors.textMuted }]}>
                {(f.size / 1024).toFixed(0)} KB
              </Text>
            ) : null}
          </View>
          <AnimatedPressable onPress={() => onRemove(f.id)}>
            <Ionicons name="close-circle" size={22} color={colors.danger} />
          </AnimatedPressable>
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { marginTop: spacing.lg },
  zone: {
    marginTop: spacing.md,
    height: 100,
    borderRadius: radii.md,
    borderWidth: 2,
    borderStyle: "dashed",
    borderColor: colors.border,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surfaceAlt,
  },
  fileRow: {
    flexDirection: "row",
    alignItems: "center",
    marginTop: spacing.md,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radii.md,
    borderWidth: 1,
    borderColor: colors.border,
  },
});
