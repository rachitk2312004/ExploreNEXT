/** Matches auth-service CloudinaryService + application.yml upload limits. */
export const ID_DOCUMENT_MAX_BYTES = 5_242_880;
export const ID_DOCUMENT_MAX_SIZE_LABEL = "5 MB";
export const ID_DOCUMENT_ACCEPT = ".jpg,.jpeg,.png,.pdf,image/jpeg,image/png,application/pdf";
export const ID_DOCUMENT_FORMATS_LABEL = "JPG, JPEG, PNG, or PDF";

export const ID_DOCUMENT_ALLOWED_MIME = new Set(["image/jpeg", "image/png", "application/pdf"]);
export const ID_DOCUMENT_ALLOWED_EXT = new Set(["jpg", "jpeg", "png", "pdf"]);

export function validateIdDocument(file: File): string | null {
  if (file.size > ID_DOCUMENT_MAX_BYTES) {
    return `File must be ${ID_DOCUMENT_MAX_SIZE_LABEL} or smaller`;
  }
  const ext = file.name.includes(".") ? file.name.split(".").pop()?.toLowerCase() : "";
  if (!ext || !ID_DOCUMENT_ALLOWED_EXT.has(ext)) {
    return `Accepted formats: ${ID_DOCUMENT_FORMATS_LABEL}`;
  }
  if (file.type && !ID_DOCUMENT_ALLOWED_MIME.has(file.type)) {
    return `Accepted formats: ${ID_DOCUMENT_FORMATS_LABEL}`;
  }
  return null;
}
