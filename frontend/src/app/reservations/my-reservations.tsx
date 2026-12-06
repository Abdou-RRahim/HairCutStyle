"use client";

import Link from "next/link";
import Image from "next/image";
import { useEffect, useState } from "react";
import type {
  ApiError,
  ReservationResponse,
  ReservationStatus,
  ServiceOffering,
} from "@/app/lib/types";
import { formatLocalDateTime } from "@/app/lib/date-time";

const statusCopy: Record<
  ReservationStatus,
  { label: string; className: string; description: string }
> = {
  CONFIRMED: {
    label: "Confirmée",
    className: "border-emerald-200 bg-emerald-50 text-emerald-900",
    description: "Votre créneau et votre paiement sont confirmés.",
  },
  PENDING_PAYMENT: {
    label: "Paiement en attente",
    className: "border-amber-200 bg-amber-50 text-amber-950",
    description: "Le résultat du paiement est encore attendu.",
  },
  PAYMENT_UNKNOWN: {
    label: "À vérifier",
    className: "border-amber-200 bg-amber-50 text-amber-950",
    description: "Conservez la référence de cette demande.",
  },
  PAYMENT_FAILED: {
    label: "Paiement refusé",
    className: "border-red-200 bg-red-50 text-red-900",
    description: "La réservation n’a pas été confirmée.",
  },
  CANCELLED: {
    label: "Annulée",
    className: "border-[#DDD5C8] bg-white text-[#706B61]",
    description: "Cette réservation n’est plus active.",
  },
};

const stylistNames: Record<string, string> = {
  "stylist-001": "Coiffeur 1",
  "stylist-002": "Coiffeur 2",
};

export default function MyReservations() {
  const [reservations, setReservations] = useState<ReservationResponse[]>([]);
  const [services, setServices] = useState<ServiceOffering[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadReservations() {
      setLoading(true);
      setError("");

      try {
        const [reservationResponse, servicesResponse] = await Promise.all([
          fetch("/api/reservations", { cache: "no-store" }),
          fetch("/api/services", { cache: "no-store" }).catch(() => null),
        ]);
        const reservationData: unknown = await reservationResponse
          .json()
          .catch(() => null);

        if (!reservationResponse.ok) {
          const apiError = reservationData as ApiError | null;
          throw new Error(
            apiError?.message || "Impossible de charger vos réservations."
          );
        }

        if (!Array.isArray(reservationData)) {
          throw new Error("La liste des réservations reçue est invalide.");
        }

        const serviceData: unknown = servicesResponse?.ok
          ? await servicesResponse.json().catch(() => null)
          : null;

        if (!active) {
          return;
        }

        setReservations(reservationData as ReservationResponse[]);
        setServices(Array.isArray(serviceData) ? serviceData : []);
      } catch (loadError) {
        if (active) {
          setError(
            loadError instanceof Error
              ? loadError.message
              : "Une erreur inattendue est survenue."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void loadReservations();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  function formatPrice(amount: number, currency: string) {
    try {
      return new Intl.NumberFormat("fr-TN", {
        style: "currency",
        currency,
      }).format(amount);
    } catch {
      return `${amount.toFixed(3)} ${currency}`;
    }
  }

  return (
    <section className="mx-auto max-w-7xl px-6 pb-16 lg:px-10">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <p className="text-sm text-[#706B61]">
          {loading
            ? "Chargement de vos rendez-vous…"
            : `${reservations.length} réservation${reservations.length > 1 ? "s" : ""}`}
        </p>
        <button
          type="button"
          onClick={() => setReloadKey((value) => value + 1)}
          disabled={loading}
          className="rounded-full border border-[#CFC5B5] px-5 py-2.5 text-sm font-semibold transition hover:border-[#A17C42] disabled:cursor-wait disabled:opacity-50"
        >
          Actualiser
        </button>
      </div>

      {loading && (
        <div className="grid gap-4" aria-label="Chargement">
          {[0, 1].map((item) => (
            <div
              key={item}
              className="h-44 animate-pulse rounded-3xl border border-[#DDD5C8] bg-white/60"
            />
          ))}
        </div>
      )}

      {!loading && error && (
        <div
          role="alert"
          className="rounded-2xl border border-red-200 bg-red-50 p-6 text-sm text-red-900"
        >
          <p className="font-semibold">Le chargement a échoué</p>
          <p className="mt-2">{error}</p>
          <button
            type="button"
            onClick={() => setReloadKey((value) => value + 1)}
            className="mt-4 font-semibold underline underline-offset-4"
          >
            Réessayer
          </button>
        </div>
      )}

      {!loading && !error && reservations.length === 0 && (
        <div className="rounded-3xl border border-[#DDD5C8] bg-white/60 px-6 py-12 text-center">
          <p className="font-serif text-3xl">Aucun rendez-vous pour le moment.</p>
          <p className="mx-auto mt-3 max-w-md text-sm leading-6 text-[#706B61]">
            Choisissez une prestation et un créneau pour préparer votre prochaine visite.
          </p>
          <Link
            href="/booking"
            className="mt-7 inline-flex rounded-full bg-[#171714] px-6 py-3 text-sm font-semibold text-white transition hover:bg-[#A17C42]"
          >
            Réserver un créneau
          </Link>
        </div>
      )}

      {!loading && !error && reservations.length > 0 && (
        <ul className="grid gap-4">
          {reservations.map((reservation) => {
            const status = statusCopy[reservation.status];
            const service = services.find(
              (item) => item.id === reservation.serviceId
            );

            return (
              <li
                key={reservation.id}
                className="rounded-3xl border border-[#DDD5C8] bg-white/70 p-6 sm:p-8"
              >
                <div className="grid gap-5 sm:grid-cols-[220px_1fr] sm:gap-7">
                  <div className="relative aspect-[4/3] overflow-hidden rounded-2xl bg-[#E8E1D5] sm:aspect-auto sm:min-h-48">
                    <Image
                      src={service?.imageUrl || "/images/services/coupe-classique.jpg"}
                      alt={`Photo de la prestation ${service?.name ?? `numéro ${reservation.serviceId}`}`}
                      fill
                      sizes="(max-width: 640px) 100vw, 220px"
                      className="object-cover"
                    />
                  </div>
                  <div>
                <div className="flex flex-col justify-between gap-5 sm:flex-row sm:items-start">
                  <div>
                    <p className="text-xs font-bold tracking-[0.2em] text-[#A17C42]">
                      {service?.name ?? `Prestation #${reservation.serviceId}`}
                    </p>
                    <h2 className="mt-3 font-serif text-2xl capitalize sm:text-3xl">
                      {formatLocalDateTime(reservation.startTime)}
                    </h2>
                  </div>
                  <span
                    className={`w-fit rounded-full border px-4 py-2 text-xs font-semibold ${status.className}`}
                  >
                    {status.label}
                  </span>
                </div>

                <p className="mt-3 text-sm text-[#706B61]">{status.description}</p>

                <div className="mt-6 grid gap-4 border-t border-[#E5DED2] pt-5 sm:grid-cols-3">
                  <div>
                    <p className="text-xs text-[#8B8579]">Coiffeur</p>
                    <p className="mt-1 text-sm font-medium">
                      {stylistNames[reservation.stylistId] ?? reservation.stylistId}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-[#8B8579]">Montant</p>
                    <p className="mt-1 text-sm font-medium">
                      {formatPrice(reservation.amount, reservation.currency)}
                    </p>
                  </div>
                  <div className="sm:text-right">
                    <p className="text-xs text-[#8B8579]">Référence</p>
                    <p className="mt-1 break-all font-mono text-xs">
                      {reservation.id}
                    </p>
                  </div>
                </div>
                    <Link
                      href={`/booking?serviceId=${reservation.serviceId}`}
                      className="mt-5 inline-flex rounded-full border border-[#B69A6C] px-5 py-2.5 text-sm font-semibold text-[#765D31] transition hover:bg-[#F3EDE2]"
                    >
                      Réserver à nouveau
                    </Link>
                  </div>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
