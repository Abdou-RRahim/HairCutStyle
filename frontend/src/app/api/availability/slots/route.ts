const API_GATEWAY_URL = (
  process.env.API_GATEWAY_URL ?? "http://localhost:8086"
).replace(/\/+$/, "");

export async function GET(request: Request) {
  const requestUrl = new URL(request.url);
  const serviceId = requestUrl.searchParams.get("serviceId");
  const stylistId = requestUrl.searchParams.get("stylistId")?.trim();
  const date = requestUrl.searchParams.get("date");

  if (
    !serviceId ||
    !/^\d+$/.test(serviceId) ||
    !stylistId ||
    stylistId.length > 100 ||
    !date ||
    !/^\d{4}-\d{2}-\d{2}$/.test(date)
  ) {
    return Response.json(
      { message: "La prestation, le coiffeur et une date valide sont requis." },
      { status: 400 }
    );
  }

  const upstreamUrl = new URL(
    `${API_GATEWAY_URL}/api/v1/availability/slots`
  );
  upstreamUrl.search = new URLSearchParams({
    serviceId,
    stylistId,
    date,
  }).toString();

  try {
    const response = await fetch(upstreamUrl, {
      headers: { Accept: "application/json" },
      cache: "no-store",
      signal: AbortSignal.timeout(5000),
    });

    const data: unknown = await response.json();

    if (!response.ok) {
      const message =
        typeof data === "object" && data !== null && "error" in data
          ? String(data.error)
          : "Reservation ne peut pas charger les créneaux.";

      return Response.json({ message }, { status: response.status });
    }

    if (!Array.isArray(data)) {
      return Response.json(
        { message: "Le format des créneaux reçus est invalide." },
        { status: 502 }
      );
    }

    return Response.json(data);
  } catch (error) {
    const message =
      error instanceof Error && error.name === "TimeoutError"
        ? "Le service de réservation met trop de temps à répondre."
        : "Impossible de contacter Reservation Service. Vérifiez qu'il est démarré.";

    return Response.json({ message }, { status: 503 });
  }
}
