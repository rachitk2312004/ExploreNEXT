export type StrengthLevel = 0 | 1 | 2 | 3 | 4;

export function getPasswordStrength(password: string): {
  level: StrengthLevel;
  label: string;
  color: string;
} {
  if (!password) return { level: 0, label: "", color: "#E5E0D8" };

  let score = 0;
  if (password.length >= 8) score++;
  if (/[A-Z]/.test(password) && /[a-z]/.test(password)) score++;
  if (/\d/.test(password)) score++;
  if (/[^A-Za-z0-9]/.test(password)) score++;

  const map = [
    { level: 1 as const, label: "Weak", color: "#E74C3C" },
    { level: 2 as const, label: "Fair", color: "#F39C12" },
    { level: 3 as const, label: "Strong", color: "#2ECC71" },
    { level: 4 as const, label: "Very Strong", color: "#1A3C5E" },
  ];

  return map[Math.min(score, 4) - 1] ?? { level: 0, label: "", color: "#E5E0D8" };
}
