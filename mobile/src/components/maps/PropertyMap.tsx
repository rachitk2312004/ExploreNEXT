import { StyleSheet, View } from "react-native";
import MapView, { Marker } from "react-native-maps";
import { colors, radii } from "../../theme";

export function PropertyMap({
  lat,
  lng,
  title,
}: {
  lat?: number;
  lng?: number;
  title?: string;
}) {
  if (lat == null || lng == null) return null;

  return (
    <View
      style={styles.wrap}
      accessibilityLabel={title ? `Map showing ${title}` : "Property location map"}
    >
      <MapView
        style={styles.map}
        initialRegion={{
          latitude: lat,
          longitude: lng,
          latitudeDelta: 0.02,
          longitudeDelta: 0.02,
        }}
        scrollEnabled={false}
        zoomEnabled={false}
      >
        <Marker coordinate={{ latitude: lat, longitude: lng }} title={title} />
      </MapView>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    height: 180,
    borderRadius: radii.lg,
    overflow: "hidden",
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  map: { flex: 1 },
});
