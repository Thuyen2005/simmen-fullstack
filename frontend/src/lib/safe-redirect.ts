export function sanitizeNextPath(
  rawNext?: string | null,
  fallback = "/"
): string {
  if (!rawNext) {
    return fallback;
  }
  const trimmed = rawNext.trim();
  if (!trimmed.startsWith("/") || trimmed.startsWith("//") || trimmed.startsWith("/\\")) {
    return fallback;
  }
  if (/[\r\n]/.test(trimmed)) {
    return fallback;
  }
  return trimmed;
}
