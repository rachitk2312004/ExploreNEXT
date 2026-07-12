import { useCallback, useEffect, useRef, useState } from "react";
import { Alert, ScrollView, StyleSheet, Text, View } from "react-native";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useQuery } from "@tanstack/react-query";
import { createHotelBooking, getHotelDetail, type HotelDetail } from "../../lib/api/hotels";
import {
  createHouseBooking,
  getVerticalDetail,
  MOBILE_QUICK_BOOKABLE,
  type VerticalPath,
} from "../../lib/api/verticals";
import { settleBookingPayment } from "../../lib/booking-checkout-flow";
import { newBookingIdempotencyKey } from "../../lib/booking-idempotency";
import { formatInr } from "../../lib/trips/format";
import { colors, radii, spacing, typography } from "../../theme";
import { Button, Screen, ScreenHeader, Skeleton } from "../ui";
import type { BrowseVertical } from "./VerticalBrowseScreen";
import { PropertyMap } from "../maps/PropertyMap";
import { trackRecentlyViewed } from "../../lib/recently-viewed";

const FORM_BOOKABLE: ReadonlySet<BrowseVertical> = new Set([
  "hostels",
  "taxis",
  "buses",
  "bikes",
  "cars",
]);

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
  const keys = ["startingPrice", "basePrice", "price", "totalPrice", "baseFare", "seaterFare", "fullDayRate", "dailyRate"];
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

function flattenDetail(vertical: BrowseVertical, record: Record<string, unknown>): Record<string, unknown> {
  if (vertical === "hotels" && record.hotel && typeof record.hotel === "object") {
    return { ...(record.hotel as object), rooms: record.rooms, images: record.images } as Record<string, unknown>;
  }
  if (vertical === "hostels" && record.hostel && typeof record.hostel === "object") {
    return { ...(record.hostel as object), dorms: record.dorms, privateRooms: record.privateRooms, images: record.images } as Record<string, unknown>;
  }
  if (vertical === "taxis" && record.operator && typeof record.operator === "object") {
    return { ...(record.operator as object), vehicles: record.vehicles } as Record<string, unknown>;
  }
  if (vertical === "buses" && record.trip && typeof record.trip === "object") {
    return { ...(record.trip as object), seats: record.seats } as Record<string, unknown>;
  }
  return record;
}

function defaultStayDates() {
  const checkIn = new Date();
  checkIn.setDate(checkIn.getDate() + 7);
  const checkOut = new Date(checkIn);
  checkOut.setDate(checkOut.getDate() + 2);
  return {
    checkIn: checkIn.toISOString().slice(0, 10),
    checkOut: checkOut.toISOString().slice(0, 10),
  };
}

export function VerticalDetailScreen({ vertical }: { vertical: BrowseVertical }) {
  const { id } = useLocalSearchParams<{ id: string }>();
  const listingId = Array.isArray(id) ? id[0] : id;
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const canQuickBook = MOBILE_QUICK_BOOKABLE.has(vertical);
  const canFormBook = FORM_BOOKABLE.has(vertical);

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
    if (!listingId || !data || !canQuickBook || booking) return;
    setBooking(true);
    try {
      const dates = defaultStayDates();
      let checkout: import("../../lib/checkout").PaymentCheckoutDetails | undefined;
      let bookingStatus: string | undefined;

      if (vertical === "hotels") {
        const hotel = data as HotelDetail;
        const roomId = hotel.rooms?.[0]?.id;
        if (!roomId) {
          Alert.alert("Unavailable", "No rooms available for this hotel.");
          return;
        }
        if (!attemptKeyRef.current) {
          attemptKeyRef.current = newBookingIdempotencyKey(`mobile-hotel-${roomId}`);
        }
        const res = await createHotelBooking({
          roomId,
          ...dates,
          rooms: 1,
          guests: 2,
          idempotencyKey: attemptKeyRef.current,
        });
        checkout = res.data?.checkout;
        bookingStatus = res.data?.status;
      } else if (vertical === "houses") {
        if (!attemptKeyRef.current) {
          attemptKeyRef.current = newBookingIdempotencyKey(`mobile-house-${listingId}`);
        }
        const res = await createHouseBooking({
          houseId: listingId,
          ...dates,
          guests: 2,
          idempotencyKey: attemptKeyRef.current,
        });
        checkout = res.data?.checkout;
        bookingStatus = res.data?.status;
      }

      await settleBookingPayment({ checkout, status: bookingStatus });
      attemptKeyRef.current = null;
    } catch {
      Alert.alert("Booking failed", "Could not create booking. Please try again.");
    } finally {
      setBooking(false);
    }
  }, [booking, canQuickBook, data, listingId, vertical]);

  const record = (data ?? {}) as Record<string, unknown>;
  const display = flattenDetail(vertical, record);

  const name =
    typeof display.name === "string"
      ? display.name
      : typeof display.operatorName === "string"
        ? display.operatorName
        : "Listing";
  const city =
    typeof display.city === "string"
      ? display.city
      : typeof display.baseCity === "string"
        ? display.baseCity
        : typeof display.origin === "string" && typeof display.destination === "string"
          ? `${display.origin} → ${display.destination}`
          : "";
  const description = typeof display.description === "string" ? display.description : undefined;
  const imageUrl = pickImage(display);
  const price = pickPrice(display);
  const rating = pickRating(display);
  const lat =
    typeof display.latitude === "number"
      ? display.latitude
      : typeof display.lat === "number"
        ? display.lat
        : undefined;
  const lng =
    typeof display.longitude === "number"
      ? display.longitude
      : typeof display.lng === "number"
        ? display.lng
        : undefined;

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
                {price != null ? <Text style={styles.price}>{formatInr(price)}</Text> : null}
                {rating != null ? <Text style={styles.rating}>★ {rating.toFixed(1)}</Text> : null}
              </View>
              {description ? <Text style={styles.description}>{description}</Text> : null}
              <PropertyMap lat={lat} lng={lng} title={name} />
            </View>
          </ScrollView>
          <View style={styles.footer}>
            {canQuickBook ? (
              <Button
                label={booking ? "Booking…" : "Book now"}
                onPress={() => void handleBook()}
                disabled={booking}
              />
            ) : canFormBook && listingId ? (
              <Button
                label="Continue to book"
                onPress={() => router.push(`/${vertical}/book?id=${listingId}` as never)}
              />
            ) : (
              <Button label="Booking unavailable" disabled onPress={() => undefined} />
            )}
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
