"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import type {
  ApiError,
  AvailableSlot,
  ReservationResponse,
  ReservationStatus,
  ServiceOffering,
} from "@/app/lib/types";
import { DEMO_CUSTOMER_ID } from "@/app/lib/demo";
import { formatLocalDate, formatLocalTime } from "@/app/lib/date-time";

const reservationStatusCopy: Record<
  ReservationStatus,
  { title: string; message: string; tone: string }
> = {
  CONFIRMED: {
    title: "Réservation confirmée",
    message: "Votre créneau et votre paiement sont confirmés.",
    tone: "border-emerald-200 bg-emerald-50 text-emerald-900",
  },
  PAYMENT_FAILED: {
    title: "Paiement refusé",
    message: "La réservation n'est pas confirmée et le créneau a été libéré.",
    tone: "border-red-200 bg-red-50 text-red-900",
  },
  PAYMENT_UNKNOWN: {
    title: "Paiement à vérifier",
    message:
      "Le résultat du paiement n'a pas pu être confirmé. Gardez cette référence et ne renvoyez pas une nouvelle demande.",
    tone: "border-amber-200 bg-amber-50 text-amber-950",
  },
  PENDING_PAYMENT: {
    title: "Paiement en attente",
    message: "La réservation est enregistrée et attend le résultat du paiement.",
    tone: "border-amber-200 bg-amber-50 text-amber-950",
  },
  CANCELLED: {
    title: "Réservation annulée",
    message: "Cette réservation n'est plus active.",
    tone: "border-[#DDD5C8] bg-white text-[#171714]",
  },
};

const stylists = [
  { id: "stylist-001", name: "Coiffeur 1" },
  { id: "stylist-002", name: "Coiffeur 2" },
];

type BookingFormProps = {
  initialServiceId: number | null;
  initialDate: string;
};

export default function BookingForm({
  initialServiceId,
  initialDate,
}: BookingFormProps) {
  const [services, setServices] = useState<ServiceOffering[]>([]);
  const [servicesLoading, setServicesLoading] = useState(true);
  const [servicesError, setServicesError] = useState("");
  const [serviceId, setServiceId] = useState(initialServiceId?.toString() ?? "");
  const [stylistId, setStylistId] = useState(stylists[0].id);
  const [date, setDate] = useState(initialDate);
  const today = initialDate;
  const [slots, setSlots] = useState<AvailableSlot[]>([]);
  const [slotsLoading, setSlotsLoading] = useState(false);
  const [slotsError, setSlotsError] = useState("");
  const [selectedSlot, setSelectedSlot] = useState("");
  const [retry, setRetry] = useState(0);
  const [reservationPending, setReservationPending] = useState(false);
  const [reservationError, setReservationError] = useState("");
  const [reservationOutcomeUncertain, setReservationOutcomeUncertain] =
    useState(false);
  const [reservation, setReservation] =
    useState<ReservationResponse | null>(null);
  const idempotencyKey = useRef<string | null>(null);
  const submissionInFlight = useRef(false);
  const reservationNeedsReview =
    reservationOutcomeUncertain ||
    reservation?.status === "PENDING_PAYMENT" ||
    reservation?.status === "PAYMENT_UNKNOWN";
  const paymentFailed = reservation?.status === "PAYMENT_FAILED";

  useEffect(() => {
    let cancelled = false;

    async function loadServices() {
      setServicesLoading(true);
      setServicesError("");

      try {
        const response = await fetch("/api/services", { cache: "no-store" });
        const data: unknown = await response.json();

        if (!response.ok) {
          const apiError = data as ApiError;
          throw new Error(apiError.message || "Impossible de charger les prestations.");
        }

        if (!Array.isArray(data)) {
          throw new Error("La réponse du catalogue est invalide.");
        }

        if (!cancelled) {
          setServices(data as ServiceOffering[]);
        }
      } catch (error) {
        if (!cancelled) {
          setServicesError(
            error instanceof Error
              ? error.message
              : "Impossible de charger les prestations."
          );
        }
      } finally {
        if (!cancelled) {
          setServicesLoading(false);
        }
      }
    }

    void loadServices();
    return () => {
      cancelled = true;
    };
  }, []);

  const activeServices = useMemo(
    () => services.filter((service) => service.active),
    [services]
  );
  const selectedService = activeServices.find(
    (service) => service.id.toString() === serviceId
  );

  useEffect(() => {
    if (!selectedService || !stylistId || !date) {
      return;
    }

    const controller = new AbortController();

    async function loadSlots() {
      setSlotsLoading(true);
      setSlotsError("");
      setSelectedSlot("");

      const query = new URLSearchParams({ serviceId, stylistId, date });

      try {
        const response = await fetch(`/api/availability/slots?${query}`, {
          cache: "no-store",
          signal: controller.signal,
        });
        const data: unknown = await response.json();

        if (!response.ok) {
          const apiError = data as ApiError;
          throw new Error(apiError.message || "Impossible de charger les créneaux.");
        }

        if (!Array.isArray(data)) {
          throw new Error("La réponse des disponibilités est invalide.");
        }

        if (!controller.signal.aborted) {
          setSlots(data as AvailableSlot[]);
        }
      } catch (error) {
        if (error instanceof Error && error.name === "AbortError") {
          return;
        }

        setSlotsError(
          error instanceof Error
            ? error.message
            : "Une erreur inattendue est survenue."
        );
      } finally {
        if (!controller.signal.aborted) {
          setSlotsLoading(false);
        }
      }
    }

    void loadSlots();
    return () => controller.abort();
  }, [selectedService, serviceId, stylistId, date, retry]);

  function resetAvailabilitySelection() {
    setSlots([]);
    setSelectedSlot("");
    setSlotsError("");
    setSlotsLoading(false);
    setReservationError("");
    setReservationOutcomeUncertain(false);
    setReservation(null);
    idempotencyKey.current = null;
  }

  async function submitReservation() {
    if (
      !selectedService ||
      !selectedSlot ||
      reservationPending ||
      submissionInFlight.current ||
      (reservation !== null && !paymentFailed)
    ) {
      return;
    }

    submissionInFlight.current = true;
    if (paymentFailed) {
      setReservation(null);
      setReservationOutcomeUncertain(false);
      idempotencyKey.current = null;
    }

    setReservationPending(true);
    setReservationError("");
    idempotencyKey.current ??= `reservation-${crypto.randomUUID()}`;
    let responseStatus: number | null = null;

    try {
      const response = await fetch("/api/reservations", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Idempotency-Key": idempotencyKey.current,
        },
        body: JSON.stringify({
          customerId: DEMO_CUSTOMER_ID,
          serviceId: selectedService.id,
          stylistId,
          startTime: selectedSlot,
        }),
      });
      responseStatus = response.status;
      const data: unknown = await response.json();

      if (!response.ok) {
        setReservationOutcomeUncertain(response.status >= 500);
        const apiError = data as ApiError;
        throw new Error(apiError.message || "La réservation n'a pas pu être créée.");
      }

      if (
        typeof data !== "object" ||
        data === null ||
        !("id" in data) ||
        typeof data.id !== "string" ||
        !("status" in data) ||
        typeof data.status !== "string" ||
        !Object.hasOwn(reservationStatusCopy, data.status)
      ) {
        setReservationOutcomeUncertain(true);
        throw new Error("La réponse de réservation est invalide.");
      }

      setReservationOutcomeUncertain(false);
      setReservation(data as ReservationResponse);
    } catch (error) {
      if (responseStatus === null || responseStatus >= 500) {
        setReservationOutcomeUncertain(true);
      }
      setReservationError(
        error instanceof Error
          ? error.message
          : "Une erreur inattendue est survenue pendant la réservation."
      );
    } finally {
      submissionInFlight.current = false;
      setReservationPending(false);
    }
  }

  function formatPrice(price: number, currency: string) {
    return new Intl.NumberFormat("fr-TN", {
      style: "currency",
      currency: currency || "TND",
    }).format(price);
  }

  function formatTime(value: string) {
    return formatLocalTime(value);
  }

  function getReservationButtonLabel() {
    if (reservationPending) {
      return "Confirmation en cours…";
    }
    if (paymentFailed) {
      return "Réessayer ce créneau";
    }
    if (reservationOutcomeUncertain) {
      return "Réessayer la même demande";
    }
    return reservation ? "Demande traitée" : "Confirmer la réservation";
  }

  return (
    <section className="mx-auto grid max-w-7xl gap-8 px-6 pb-16 lg:grid-cols-[0.8fr_1.2fr] lg:px-10">
      <div className="rounded-3xl border border-[#DDD5C8] bg-white/60 p-7 sm:p-9">
        <p className="text-xs font-bold tracking-[0.2em] text-[#A17C42]">
          VOTRE PRESTATION
        </p>

        {servicesLoading && (
          <div className="mt-6 h-28 animate-pulse rounded-2xl bg-[#E8E1D5]" />
        )}

        {!servicesLoading && servicesError && (
          <p className="mt-6 text-sm leading-6 text-red-700">{servicesError}</p>
        )}

        {!servicesLoading && !servicesError && (
          <>
            <label
              htmlFor="service"
              className="mt-6 block text-sm font-medium text-[#706B61]"
            >
              Prestation
            </label>
            <select
              id="service"
              value={serviceId}
              disabled={reservationPending || reservationNeedsReview}
              onChange={(event) => {
                resetAvailabilitySelection();
                setServiceId(event.target.value);
              }}
              className="mt-2 w-full rounded-xl border border-[#DCD5C8] bg-white px-4 py-3 text-sm outline-none focus:border-[#A17C42]"
            >
              <option value="">Choisir une prestation</option>
              {activeServices.map((service) => (
                <option key={service.id} value={service.id}>
                  {service.name}
                </option>
              ))}
            </select>

            {selectedService && (
              <div className="mt-6 rounded-2xl bg-[#F3EDE2] p-5">
                <div className="relative mb-5 aspect-[16/9] overflow-hidden rounded-xl bg-[#E8E1D5]">
                  <Image
                    src={selectedService.imageUrl || "/images/services/coupe-classique.jpg"}
                    alt={`Photo de la prestation ${selectedService.name}`}
                    fill
                    sizes="(max-width: 1024px) 100vw, 35vw"
                    className="object-cover"
                  />
                </div>
                <p className="font-serif text-2xl">{selectedService.name}</p>
                <p className="mt-2 text-sm leading-6 text-[#706B61]">
                  {selectedService.description}
                </p>
                <div className="mt-5 flex justify-between border-t border-[#DDD5C8] pt-4 text-sm">
                  <span>{selectedService.durationMinutes} min</span>
                  <span className="font-semibold">
                    {formatPrice(selectedService.price, selectedService.currency)}
                  </span>
                </div>
              </div>
            )}

            {!selectedService && serviceId && (
              <p className="mt-4 text-sm text-red-700">
                Cette prestation n&apos;est pas disponible. Choisissez-en une autre.
              </p>
            )}
          </>
        )}

        <label
          htmlFor="stylist"
          className="mt-7 block text-sm font-medium text-[#706B61]"
        >
          Coiffeur
        </label>
        <select
          id="stylist"
          value={stylistId}
          disabled={reservationPending || reservationNeedsReview}
          onChange={(event) => {
            resetAvailabilitySelection();
            setStylistId(event.target.value);
          }}
          className="mt-2 w-full rounded-xl border border-[#DCD5C8] bg-white px-4 py-3 text-sm outline-none focus:border-[#A17C42]"
        >
          {stylists.map((stylist) => (
            <option key={stylist.id} value={stylist.id}>
              {stylist.name}
            </option>
          ))}
        </select>

        <label
          htmlFor="date"
          className="mt-7 block text-sm font-medium text-[#706B61]"
        >
          Date souhaitée
        </label>
        <input
          id="date"
          type="date"
          min={today || undefined}
          value={date}
          disabled={reservationPending || reservationNeedsReview}
          onChange={(event) => {
            resetAvailabilitySelection();
            setDate(event.target.value);
          }}
          className="mt-2 w-full rounded-xl border border-[#DCD5C8] bg-white px-4 py-3 text-sm outline-none focus:border-[#A17C42]"
        />
      </div>

      <div className="rounded-3xl border border-[#DDD5C8] bg-white/60 p-7 sm:p-9">
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-xs font-bold tracking-[0.2em] text-[#A17C42]">
              DISPONIBILITÉS
            </p>
            <h2 className="mt-3 font-serif text-3xl">Choisissez un créneau</h2>
          </div>
          {date && (
            <span className="rounded-full bg-[#F3EDE2] px-4 py-2 text-xs font-medium">
              {formatLocalDate(date)}
            </span>
          )}
        </div>

        {!selectedService && !servicesLoading && (
          <p className="mt-8 text-sm leading-6 text-[#706B61]">
            Choisissez d&apos;abord une prestation pour consulter les créneaux.
          </p>
        )}

        {slotsLoading && (
          <div className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {[1, 2, 3, 4, 5, 6].map((item) => (
              <div
                key={item}
                className="h-12 animate-pulse rounded-xl bg-[#E8E1D5]"
              />
            ))}
          </div>
        )}

        {!slotsLoading && slotsError && (
          <div className="mt-8 rounded-2xl border border-red-200 bg-white p-6">
            <p className="text-sm text-red-700">{slotsError}</p>
            <button
              type="button"
              onClick={() => setRetry((value) => value + 1)}
              className="mt-4 rounded-full bg-[#171714] px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-[#A17C42]"
            >
              Réessayer
            </button>
          </div>
        )}

        {!slotsLoading && !slotsError && selectedService && slots.length === 0 && (
          <div className="mt-8 rounded-2xl border border-[#DCD5C8] bg-white/50 p-8 text-center">
            <p className="font-serif text-xl">Aucun créneau disponible</p>
            <p className="mt-2 text-sm leading-6 text-[#777064]">
              Essayez une autre date ou un autre coiffeur.
            </p>
          </div>
        )}

        {!slotsLoading && !slotsError && slots.length > 0 && (
          <div className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {slots.map((slot) => (
              <button
                key={slot.startTime}
                type="button"
                aria-pressed={selectedSlot === slot.startTime}
                disabled={reservationPending || reservationNeedsReview}
                onClick={() => {
                  if (selectedSlot !== slot.startTime) {
                    setReservation(null);
                    setReservationError("");
                    setReservationOutcomeUncertain(false);
                    idempotencyKey.current = null;
                  }
                  setSelectedSlot(slot.startTime);
                }}
                className={`rounded-xl border px-4 py-3 text-sm font-semibold transition ${
                  selectedSlot === slot.startTime
                    ? "border-[#171714] bg-[#171714] text-white"
                    : "border-[#DCD5C8] bg-white hover:border-[#A17C42] hover:text-[#A17C42]"
                }`}
              >
                {formatTime(slot.startTime)}
              </button>
            ))}
          </div>
        )}

        {selectedSlot && (
          <div className="mt-8 rounded-2xl bg-[#F3EDE2] p-5">
            <p className="text-xs font-bold tracking-[0.15em] text-[#927747]">
              CRÉNEAU SÉLECTIONNÉ
            </p>
            <p className="mt-2 font-serif text-2xl">
              {new Intl.DateTimeFormat("fr-TN", {
                dateStyle: "full",
                timeZone: "UTC",
              }).format(new Date(`${date}T12:00:00Z`))}
              {" · "}
              {formatTime(selectedSlot)}
            </p>
            <p className="mt-2 text-sm text-[#706B61]">
              {stylists.find((stylist) => stylist.id === stylistId)?.name}
            </p>
            <p className="mt-1 text-xs text-[#777064]">
              Client de démonstration : {DEMO_CUSTOMER_ID}
            </p>

            {reservationError && (
              <div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">
                <p role="alert">{reservationError}</p>
                {reservationOutcomeUncertain && (
                  <p className="mt-2 text-red-900">
                    Le nouvel essai réutilise la même clé d’idempotence pour
                    reprendre cette demande sans créer de doublon.
                  </p>
                )}
              </div>
            )}

            {reservation && (
              <div
                className={`mt-4 rounded-xl border p-4 ${reservationStatusCopy[reservation.status].tone}`}
                role={
                  reservation.status === "PAYMENT_FAILED" ? "alert" : "status"
                }
                aria-live="polite"
              >
                <p className="font-semibold">
                  {reservationStatusCopy[reservation.status].title}
                </p>
                <p className="mt-1 text-sm">
                  {reservationStatusCopy[reservation.status].message}
                </p>
                <p className="mt-2 text-xs">
                  Référence : {reservation.id}
                </p>
                <Link
                  href="/reservations"
                  className="mt-3 inline-flex text-sm font-semibold underline underline-offset-4"
                >
                  Voir mes réservations
                </Link>
              </div>
            )}

            <button
              type="button"
              onClick={submitReservation}
              disabled={
                reservationPending ||
                (reservation !== null && !paymentFailed)
              }
              className="mt-5 w-full rounded-full bg-[#171714] px-6 py-3 text-sm font-semibold text-white transition hover:bg-[#A17C42] disabled:cursor-not-allowed disabled:opacity-60"
            >
              {getReservationButtonLabel()}
            </button>
          </div>
        )}
      </div>
    </section>
  );
}
