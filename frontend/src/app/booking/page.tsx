import { Suspense } from "react";
import Link from "next/link";
import { connection } from "next/server";
import BookingForm from "./booking-form";

type BookingPageProps = {
  searchParams: Promise<{
    serviceId?: string | string[];
  }>;
};

export default function BookingPage({
  searchParams,
}: BookingPageProps) {
  return (
    <main className="min-h-screen bg-[#F6F2E9] text-[#171714]">
      <header className="border-b border-black/10">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-6 py-5 lg:px-10">
          <Link href="/" className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-full bg-[#171714] font-serif text-lg text-[#D2B17A]">
              H.
            </div>
            <div>
              <p className="text-lg font-bold tracking-[0.15em]">
                HAIRCUTSTYLE
              </p>
              <p className="text-[9px] tracking-[0.25em] text-[#927747]">
                THE ART OF GROOMING
              </p>
            </div>
          </Link>
          <nav className="flex items-center gap-4 text-sm font-medium">
            <Link
              href="/reservations"
              className="transition hover:text-[#A17C42]"
            >
              Mes réservations
            </Link>
            <Link
              href="/services"
              className="transition hover:text-[#A17C42]"
            >
              Prestations
            </Link>
          </nav>
        </div>
      </header>

      <section className="mx-auto max-w-7xl px-6 pb-10 pt-16 lg:px-10 lg:pt-20">
        <p className="text-xs font-bold tracking-[0.3em] text-[#A17C42]">
          PRENEZ RENDEZ-VOUS
        </p>
        <h1 className="mt-5 max-w-3xl font-serif text-5xl leading-tight sm:text-6xl">
          Choisissez votre moment.
        </h1>
        <p className="mt-5 max-w-2xl text-sm leading-7 text-[#706B61]">
          Sélectionnez une prestation, un coiffeur et une date pour consulter
          les créneaux disponibles.
        </p>
      </section>

      <Suspense
        fallback={
          <section className="mx-auto grid max-w-7xl gap-8 px-6 pb-16 lg:grid-cols-2 lg:px-10">
            <div className="h-80 animate-pulse rounded-3xl bg-[#E8E1D5]" />
            <div className="h-80 animate-pulse rounded-3xl bg-[#E8E1D5]" />
          </section>
        }
      >
        <BookingFormFromQuery searchParams={searchParams} />
      </Suspense>

      <footer className="mt-16 bg-[#171714] px-6 py-8 text-center text-xs text-white/60">
        <Link href="/" className="font-bold tracking-[0.2em] text-white">
          HAIRCUTSTYLE
        </Link>
      </footer>
    </main>
  );
}

async function BookingFormFromQuery({
  searchParams,
}: BookingPageProps) {
  const params = await searchParams;
  const rawServiceId = Array.isArray(params.serviceId)
    ? params.serviceId[0]
    : params.serviceId;
  const parsedServiceId = rawServiceId ? Number(rawServiceId) : null;
  const initialServiceId =
    parsedServiceId !== null &&
    Number.isSafeInteger(parsedServiceId) &&
    parsedServiceId > 0
      ? parsedServiceId
      : null;
  await connection();
  const dateParts = new Map(
    new Intl.DateTimeFormat("en-US", {
      timeZone: "Africa/Tunis",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    })
      .formatToParts(new Date())
      .map((part) => [part.type, part.value])
  );
  const initialDate = `${dateParts.get("year")}-${dateParts.get("month")}-${dateParts.get("day")}`;

  return (
    <BookingForm
      initialServiceId={initialServiceId}
      initialDate={initialDate}
    />
  );
}
