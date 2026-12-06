function parseWallClockDate(value: string): Date {
  // The Reservation API uses Java LocalDateTime (no timezone or UTC offset).
  // Treating it as UTC here lets Intl display the original clock fields unchanged.
  return new Date(value.endsWith("Z") ? value : `${value}Z`);
}

export function formatLocalDateTime(value: string): string {
  const date = parseWallClockDate(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("fr-TN", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "UTC",
  }).format(date);
}

export function formatLocalTime(value: string): string {
  const date = parseWallClockDate(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("fr-TN", {
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "UTC",
  }).format(date);
}

export function formatLocalDate(value: string): string {
  const date = new Date(`${value}T12:00:00Z`);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("fr-TN", {
    dateStyle: "medium",
    timeZone: "UTC",
  }).format(date);
}
