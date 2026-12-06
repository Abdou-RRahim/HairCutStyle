import type { ReservationResponse, ReservationStatus } from "@/app/lib/types";
import { DEMO_CUSTOMER_ID } from "@/app/lib/demo";

const API_GATEWAY_URL = (
  process.env.API_GATEWAY_URL ?? "http://localhost:8086"
).replace(/\/+$/, "");

const reservationStatuses: ReservationStatus[] = [
  "PENDING_PAYMENT",
  "CONFIRMED",
  "PAYMENT_FAILED",
  "PAYMENT_UNKNOWN",
  "CANCELLED",
];

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function isValidRequest(value: unknown): value is {
  customerId: string;
  serviceId: number;
  stylistId: string;
  startTime: string;
} {
  if (!isRecord(value)) {
    return false;
  }

  return (
    typeof value.customerId === "string" &&
    value.customerId.trim().length > 0 &&
    value.customerId.trim().length <= 100 &&
    typeof value.serviceId === "number" &&
    Number.isSafeInteger(value.serviceId) &&
    value.serviceId > 0 &&
    typeof value.stylistId === "string" &&
    value.stylistId.trim().length > 0 &&
    value.stylistId.trim().length <= 100 &&
    typeof value.startTime === "string" &&
    /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/.test(value.startTime)
  );
}

function isReservationResponse(value: unknown): value is ReservationResponse {
  return (
    isRecord(value) &&
    typeof value.id === "string" &&
    typeof value.customerId === "string" &&
    typeof value.serviceId === "number" &&
    typeof value.stylistId === "string" &&
    typeof value.startTime === "string" &&
    typeof value.endTime === "string" &&
    typeof value.amount === "number" &&
    typeof value.currency === "string" &&
    typeof value.status === "string" &&
    reservationStatuses.includes(value.status as ReservationStatus)
  );
}

export async function GET() {
  try {
    const response = await fetch(
      `${API_GATEWAY_URL}/api/v1/reservations/customer/${encodeURIComponent(DEMO_CUSTOMER_ID)}`,
      {
        headers: { Accept: "application/json" },
        cache: "no-store",
        signal: AbortSignal.timeout(5000),
      }
    );
    const data: unknown = await response.json().catch(() => null);

    if (!response.ok) {
      const message =
        isRecord(data) && typeof data.error === "string"
          ? data.error
          : `Reservation a rÃ©pondu avec le statut HTTP ${response.status}.`;

      return Response.json({ message }, { status: response.status });
    }

    if (!Array.isArray(data) || !data.every(isReservationResponse)) {
      return Response.json(
        { message: "La liste des rÃ©servations reÃ§ue est invalide." },
        { status: 502 }
      );
    }

    return Response.json(data);
  } catch (error) {
    const message =
      error instanceof Error && error.name === "TimeoutError"
        ? "Le chargement des rÃ©servations prend trop de temps."
        : "Impossible de contacter Reservation Service. VÃ©rifiez qu'il est dÃ©marrÃ©.";

    return Response.json({ message }, { status: 503 });
  }
}

export async function POST(request: Request) {
  let body: unknown;

  try {
    body = await request.json();
  } catch {
    return Response.json(
      { message: "Le contenu de la réservation doit être du JSON valide." },
      { status: 400 }
    );
  }

  const idempotencyKey = request.headers.get("Idempotency-Key")?.trim();

  if (!isValidRequest(body)) {
    return Response.json(
      { message: "Le client, la prestation, le coiffeur et le créneau sont requis." },
      { status: 400 }
    );
  }

  if (!idempotencyKey || idempotencyKey.length > 150) {
    return Response.json(
      { message: "Une clé d'idempotence valide est requise." },
      { status: 400 }
    );
  }

  try {
    const response = await fetch(`${API_GATEWAY_URL}/api/v1/reservations`, {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
        "Idempotency-Key": idempotencyKey,
      },
      body: JSON.stringify({
        customerId: body.customerId.trim(),
        serviceId: body.serviceId,
        stylistId: body.stylistId.trim(),
        startTime: body.startTime,
      }),
      cache: "no-store",
      signal: AbortSignal.timeout(15000),
    });

    const data: unknown = await response.json().catch(() => null);

    if (!response.ok) {
      const message =
        isRecord(data) && typeof data.error === "string"
          ? data.error
          : `Reservation a répondu avec le statut HTTP ${response.status}.`;

      return Response.json({ message }, { status: response.status });
    }

    if (!isReservationResponse(data)) {
      return Response.json(
        { message: "La réponse de Reservation ne contient pas le résultat attendu." },
        { status: 502 }
      );
    }

    return Response.json(data, { status: response.status });
  } catch (error) {
    const message =
      error instanceof Error && error.name === "TimeoutError"
        ? "La confirmation prend trop de temps. Réessayez avec le même créneau."
        : "Impossible de contacter Reservation Service. Vérifiez qu'il est démarré.";

    return Response.json({ message }, { status: 503 });
  }
}
