import type { HotelSearchParams } from "@/lib/api/hotels";

export interface HotelFormFilters {
  minPrice: string;
  maxPrice: string;
  minStar: string;
  sort: string;
  amenities: string[];
}

/** Mirrors booking-service HotelSearchService.usesAdvancedFilters */
export function usesAdvancedHotelFilters(form: HotelFormFilters): boolean {
  if (form.minPrice || form.maxPrice) return true;
  if (form.minStar) return true;
  if (form.amenities.length > 0) return true;
  return Boolean(form.sort && form.sort !== "POPULARITY");
}

export function stripAdvancedHotelFilters<T extends HotelFormFilters>(form: T): T {
  return {
    ...form,
    minPrice: "",
    maxPrice: "",
    minStar: "",
    amenities: [],
    sort: "POPULARITY",
  };
}

export function queryUsesAdvancedFilters(query: HotelSearchParams): boolean {
  return usesAdvancedHotelFilters({
    minPrice: query.minPrice != null ? String(query.minPrice) : "",
    maxPrice: query.maxPrice != null ? String(query.maxPrice) : "",
    minStar: query.minStar != null ? String(query.minStar) : "",
    sort: query.sort ?? "POPULARITY",
    amenities: query.amenities ? query.amenities.split(",").filter(Boolean) : [],
  });
}
