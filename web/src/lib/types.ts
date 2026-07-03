export type RoleName = "USER" | "SUBSCRIBED_USER" | "PARTNER" | "ADMIN";
export type AuthProvider = "LOCAL" | "GOOGLE" | "APPLE" | "FACEBOOK";
export type SubscriptionType = "FREE" | "PREMIUM";
export type RegistrationRole = "USER" | "PARTNER";
export type Gender = "MALE" | "FEMALE" | "OTHER";
export type IdentityType = "INDIAN" | "FOREIGN";

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
  errors?: Record<string, string>;
}

export interface UserProfile {
  dateOfBirth?: string;
  gender?: string;
  nationality?: string;
  profilePictureUrl?: string;
  identityVerified: boolean;
  interests?: string[];
}

export interface User {
  id: string;
  fullName: string;
  email: string;
  phoneNumber?: string;
  countryCode?: string;
  emailVerified: boolean;
  profileCompleted: boolean;
  authProvider: AuthProvider;
  profileImageUrl?: string;
  requiresPhoneNumber: boolean;
  roles: RoleName[];
  subscriptionType: SubscriptionType;
  subscriptionActive: boolean;
  profile?: UserProfile;
  /** Legacy auth-service partner profile (old flow, kept for backward compat). Null for new registrations. */
  partner?: { businessName?: string; businessType?: string; status?: string };
  /** Booking-service Partner UUID. Populated after the booking partner onboarding is approved. */
  bookingPartnerId?: string;
  /** Denormalised partner status from booking-service. */
  bookingPartnerStatus?: "PENDING" | "UNDER_REVIEW" | "APPROVED" | "SUSPENDED" | "REJECTED";
  createdAt?: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export const TRAVEL_INTERESTS = [
  "BEACHES", "MOUNTAINS", "TEMPLES", "ADVENTURE", "WILDLIFE", "SNOW",
  "CAFES", "MARKETS", "TREKKING", "HISTORICAL_PLACES", "LAKES", "MUSEUMS",
  "WATERFALLS", "NIGHTLIFE", "RELIGIOUS_PLACES",
] as const;

export type TravelInterest = (typeof TRAVEL_INTERESTS)[number];
