/** Matches auth-service ValidationUtils AADHAAR_PATTERN */
const AADHAAR_PATTERN = /^[2-9]\d{11}$/;

export function aadhaarDigits(value: string): string {
  return value.replace(/\D/g, "").slice(0, 12);
}

export function formatAadhaarDisplay(value: string): string {
  const digits = aadhaarDigits(value);
  return digits.replace(/(\d{4})(?=\d)/g, "$1 ").trim();
}

export function isValidAadhaar(value: string): boolean {
  return AADHAAR_PATTERN.test(aadhaarDigits(value));
}
