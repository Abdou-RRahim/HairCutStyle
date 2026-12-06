
const API_GATEWAY_URL = (
  process.env.API_GATEWAY_URL ?? "http://localhost:8086"
).replace(/\/+$/, "");

export async function GET() {
  try {
    const response = await fetch(
      `${API_GATEWAY_URL}/api/v1/services`,
      {
        method: "GET",
        headers: {
          Accept: "application/json",
        },
        cache: "no-store",
        signal: AbortSignal.timeout(5000),
      }
    );

    if (!response.ok) {
      return Response.json(
        {
          message: `Catalog a répondu avec le statut HTTP ${response.status}.`,
        },
        { status: response.status }
      );
    }

    const data: unknown = await response.json();

    if (!Array.isArray(data)) {
      return Response.json(
        {
          message: "Le format de réponse du Catalog est inattendu.",
        },
        { status: 502 }
      );
    }

    return Response.json(data);
  } catch (error) {
    const message =
      error instanceof Error && error.name === "TimeoutError"
        ? "Le Catalog met trop de temps à répondre."
        : "Impossible de contacter le Catalog Service. Vérifiez qu'il est démarré.";

    return Response.json(
      { message },
      { status: 503 }
    );
  }
}
