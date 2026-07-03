import { useCallback, useEffect } from "react";
import { Alert, ScrollView, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { createHotelBooking, getHotelDetail, type HotelDetail } from "../../lib/api/hotels";
import {
  createVerticalBooking,
  getVerticalDetail,
  type VerticalPath,
} from "../../lib/api/verticals";
import { formatInr } from "../../lib/trips/format";
import { colors, radii, spacing, typography } from "../../theme";
import { Button, Screen, ScreenHeader, Skeleton } from "../ui";
import type { BrowseVertical } from "./VerticalBrowseScreen";
import { PropertyMap } from "../maps/PropertyMap";
import { trackRecentlyViewed } from "../../lib/recently-viewed";

function pickImage(data: Record<string, unknown>): string | undefined {
  if (typeof data.thumbnailUrl === "string") return data.thumbnailUrl;
  if (typeof data.coverImageUrl === "string") return data.coverImageUrl;
  const images = data.images;
  if (Array.isArray(images) && images.length > 0) {
    const first = images[0];
    if (typeof first === "string") return first;
    if (first && typeof first === "object" && "url" in first && typeof first.url === "string") {
      return first.url;
    }
  }
  return undefined;
}

function pickPrice(data: Record<string, unknown>): number | undefined {
  const keys = ["startingPrice", "basePrice", "price", "totalPrice"];
  for (const key of keys) {
    const val = data[key];
    if (typeof val === "number") return val;
  }
  return undefined;
}

function pickRating(data: Record<string, unknown>): number | undefined {
  if (typeof data.averageRating === "number") return data.averageRating;
  if (typeof data.rating === "number") return data.rating;
  if (typeof data.starRating === "number") return data.starRating;
  return undefined;
}

export function VerticalDetailScreen({ vertical }: { vertical: BrowseVertical }) {
  const { id } = useLocalSearchParams<{ id: string }>();
  const listingId = Array.isArray(id) ? id[0] : id;

  const { data, isLoading } = useQuery({
    queryKey: ["market-detail", vertical, listingId],
    queryFn: async () => {
      if (!listingId) throw new Error("Missing listing id");
      if (vertical === "hotels") {
        const res = await getHotelDetail(listingId);
        return res.data;
      }
      const res = await getVerticalDetail(vertical as VerticalPath, listingId);
      return res.data;
    },
    enabled: Boolean(listingId),
  });

  const handleBook = useCallback(async () => {
    if (!listingId || !data) return;
    try {
      const checkIn = new Date();
      checkIn.setDate(checkIn.getDate() + 7);
      const checkOut = new Date(checkIn);
      checkOut.setDate(checkOut.getDate() + 2);
      const dates = {
        checkIn: checkIn.toISOString().slice(0, 10),
        checkOut: checkOut.toISOString().slice(0, 10),
      };

      if (vertical === "hotels") {
        const hotel = data as HotelDetail;
        const roomId = hotel.rooms?.[0]?.id;
        if (!roomId) {
          Alert.alert("Unavailable", "No rooms available for this hotel.");
          return;
        }
        await createHotelBooking({
          hotelId: listingId,
          roomId,
          ...dates,
          rooms: 1,
          guests: 2,
        });
      } else {
        await createVerticalBooking(vertical, {
          listingId,
          ...dates,
          guests: 1,
        });
      }

      Alert.alert("Booking created", "Your booking has been created successfully.", [
        { text: "OK" },
        { text: "Payments", onPress: () => router.push("/profile/finance" as never) },
      ]);
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    }
  }, [data, listingId, vertical]);

  const record = (data ?? {}) as Record<string, unknown>;
  const name = typeof record.name === "string" ? record.name : "Listing";
  const city = typeof record.city === "string" ? record.city : "";
  const description = typeof record.description === "string" ? record.description : undefined;
  const imageUrl = pickImage(record);
  const price = pickPrice(record);
  const rating = pickRating(record);
  const lat = typeof record.latitude === "number" ? record.latitude : typeof record.lat === "number" ? record.lat : undefined;
  const lng = typeof record.longitude === "number" ? record.longitude : typeof record.lng === "number" ? record.lng : undefined;

  useEffect(() => {
    if (!listingId || !data) return;
    trackRecentlyViewed({
      id: listingId,
      type: vertical === "hotels" ? "hotel" : "vertical",
      title: name,
      subtitle: city,
      imageUrl,
      route: `/${vertical}/${listingId}`,
    });
  }, [listingId, data, name, city, imageUrl, vertical]);

  return (
    <Screen padded={false} edges={["bottom"]} animate={false}>
      <ScreenHeader title={name} onBack={() => router.back()} />
      {isLoading ? (
        <View style={styles.pad}>
          <Skeleton width="100%" height={200} borderRadius={radii.lg} />
          <Skeleton width="100%" height={24} style={{ marginTop: spacing.lg }} />
          <Skeleton width="100%" height={80} style={{ marginTop: spacing.md }} />
        </View>
      ) : (
        <>
          <ScrollView contentContainerStyle={styles.scroll} showsVerticalScrollIndicator={false}>
            {imageUrl ? (
              <Image source={{ uri: imageUrl }} style={styles.hero} contentFit="cover" />
            ) : (
              <View style={[styles.hero, styles.heroPlaceholder]} />
            )}
            <View style={styles.body}>
              {city ? <Text style={styles.city}>{city}</Text> : null}
              <View style={styles.metaRow}>
                {price != null ? (
                  <Text style={styles.price}>{formatInr(price)}</Text>
                ) : null}
                {rating != null ? (
                  <Text style={styles.rating}>★ {rating.toFixed(1)}</Text>
                ) : null}
              </View>
              {description ? <Text style={styles.description}>{description}</Text> : null}
              <PropertyMap lat={lat} lng={lng} title={name} />
            </View>
          </ScrollView>
          <View style={styles.footer}>
            <Button label="Book now" onPress={() => void handleBook()} />
          </View>
        </>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  pad: { padding: spacing.lg },
  scroll: { paddingBottom: spacing.xl },
  hero: { width: "100%", height: 220 },
  heroPlaceholder: { backgroundColor: colors.border },
  body: { padding: spacing.lg },
  city: { ...typography.bodyM, color: colors.textSecondary },
  metaRow: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    marginTop: spacing.sm,
  },
  price: { ...typography.headingM, color: colors.accent },
  rating: { ...typography.bodyM, color: colors.textSecondary },
  description: {
    ...typography.bodyM,
    color: colors.textPrimary,
    marginTop: spacing.lg,
    lineHeight: 22,
  },
  footer: {
    padding: spacing.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
    backgroundColor: colors.surface,
  },
});
