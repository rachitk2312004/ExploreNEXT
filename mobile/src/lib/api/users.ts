import { api } from "../api";

export type Gender = "MALE" | "FEMALE" | "OTHER";
export type IdentityType = "INDIAN" | "FOREIGN";
export type TravelInterest =
  | "BEACHES"
  | "MOUNTAINS"
  | "TEMPLES"
  | "ADVENTURE"
  | "WILDLIFE"
  | "SNOW"
  | "CAFES"
  | "MARKETS"
  | "TREKKING"
  | "HISTORICAL_PLACES"
  | "WATERFALLS"
  | "MUSEUMS"
  | "NIGHTLIFE"
  | "LAKES"
  | "CAMPING"
  | "DESERT";

export async function completeProfile(payload: {
  dateOfBirth?: string;
  gender?: Gender;
  nationality?: string;
  phoneNumber?: string;
  countryCode?: string;
  interests: TravelInterest[];
  identityType?: IdentityType;
  aadhaarNumber?: string;
  passportNumber?: string;
}) {
  const { data } = await api.post("/api/v1/users/profile/complete", payload);
  return data;
}

export async function upgradeSubscription() {
  const { data } = await api.post("/api/v1/users/subscription/upgrade");
  return data;
}

export async function uploadDocument(
  uri: string,
  fileName: string,
  mimeType: string,
  documentType: "AADHAAR_FRONT" | "PASSPORT"
) {
  const form = new FormData();
  form.append("file", { uri, name: fileName, type: mimeType } as never);
  form.append("documentType", documentType);
  const { data } = await api.post("/api/v1/users/documents/upload", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}
