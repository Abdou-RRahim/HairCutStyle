
"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import type { ServiceOffering, ApiError } from "@/app/lib/types";

export default function ServicesPage() {
  const [services, setServices] = useState<ServiceOffering[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [category, setCategory] = useState("Toutes");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function loadServices() {
      setLoading(true);
      setError("");

      try {
        const response = await fetch("/api/services", {
          cache: "no-store",
        });

        const data: unknown = await response.json();

        if (!response.ok) {
          const apiError = data as ApiError;
          throw new Error(
            apiError.message || "Impossible de charger les prestations."
          );
        }

        if (!Array.isArray(data)) {
          throw new Error("La réponse du catalogue est invalide.");
        }

        if (!cancelled) {
          setServices(data as ServiceOffering[]);
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : "Une erreur inattendue est survenue."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    void loadServices();

    return () => {
      cancelled = true;
    };
  }, [retry]);

  const activeServices = useMemo(
    () => services.filter((service) => service.active),
    [services]
  );

  const categories = useMemo(
    () => [
      "Toutes",
      ...Array.from(
        new Set(activeServices.map((service) => service.category))
      ).sort(),
    ],
    [activeServices]
  );

  const filteredServices = useMemo(
    () =>
      category === "Toutes"
        ? activeServices
        : activeServices.filter(
            (service) => service.category === category
          ),
    [activeServices, category]
  );

  function formatPrice(price: number, currency: string) {
    return new Intl.NumberFormat("fr-TN", {
      style: "currency",
      currency: currency || "TND",
    }).format(price);
  }

  return (
    <main className="min-h-screen bg-[#F6F2E9] text-[#171714]">

      {/* HEADER */}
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

          <Link
            href="/"
            className="text-sm font-medium transition hover:text-[#A17C42]"
          >
            ← Retour à l&apos;accueil
          </Link>
        </div>
      </header>

      {/* INTRODUCTION */}
      <section className="mx-auto max-w-7xl px-6 pb-12 pt-20 lg:px-10 lg:pt-28">

        <p className="text-xs font-bold tracking-[0.3em] text-[#A17C42]">
          DÉCOUVREZ NOTRE UNIVERS
        </p>

        <div className="mt-5 flex flex-col justify-between gap-7 md:flex-row md:items-end">

          <h1 className="max-w-2xl font-serif text-5xl leading-tight sm:text-6xl md:text-7xl">
            Nos prestations.
            <br />
            <span className="italic text-[#A17C42]">
              Votre signature.
            </span>
          </h1>

          <p className="max-w-md text-sm leading-7 text-[#706B61]">
            Découvrez les prestations proposées par notre salon.
            Choisissez votre service et préparez votre prochaine
            expérience HairCutStyle.
          </p>

        </div>
      </section>

      {/* CATEGORY FILTER */}
      <section className="mx-auto max-w-7xl px-6 lg:px-10">

        <div className="flex flex-wrap gap-3 border-b border-[#DCD5C8] pb-8">

          {categories.map((item) => (
            <button
              key={item}
              onClick={() => setCategory(item)}
              className={`rounded-full px-6 py-3 text-xs font-semibold transition ${
                category === item
                  ? "bg-[#171714] text-white"
                  : "border border-[#DCD5C8] text-[#676156] hover:border-[#A17C42] hover:text-[#A17C42]"
              }`}
            >
              {item}
            </button>
          ))}

        </div>
      </section>

      {/* SERVICES */}
      <section className="mx-auto max-w-7xl px-6 py-14 lg:px-10 lg:py-20">

        <div className="mb-10 flex items-center justify-between">
          <div>
            <p className="text-xs tracking-[0.2em] text-[#A17C42]">
              NOTRE COLLECTION
            </p>
            <h2 className="mt-3 font-serif text-3xl">
              Les services disponibles
            </h2>
            <p className="mt-3 max-w-xl text-sm leading-6 text-[#777064]">
              Les tarifs des nouvelles prestations sont indicatifs et restent à confirmer par le salon.
            </p>
          </div>

          {!loading && !error && (
            <span className="text-xs text-[#8B8579]">
              {filteredServices.length} prestation(s)
            </span>
          )}
        </div>

        {/* LOADING */}
        {loading && (
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3].map((item) => (
              <div
                key={item}
                className="h-72 animate-pulse rounded-2xl bg-[#E8E1D5]"
              />
            ))}
          </div>
        )}

        {/* ERROR */}
        {!loading && error && (
          <div className="rounded-2xl border border-red-200 bg-white p-10 text-center">

            <p className="font-serif text-2xl">
              Impossible de charger le catalogue.
            </p>

            <p className="mt-3 text-sm text-[#777064]">
              {error}
            </p>

            <button
              onClick={() => setRetry((value) => value + 1)}
              className="mt-7 rounded-full bg-[#171714] px-7 py-3 text-sm font-semibold text-white transition hover:bg-[#A17C42]"
            >
              Réessayer
            </button>

          </div>
        )}

        {/* EMPTY */}
        {!loading && !error && filteredServices.length === 0 && (
          <div className="rounded-2xl border border-[#DCD5C8] bg-white/50 p-12 text-center">
            <p className="font-serif text-2xl">
              Aucune prestation disponible.
            </p>
            <p className="mt-3 text-sm text-[#777064]">
              Revenez bientôt découvrir nos nouveautés.
            </p>
          </div>
        )}

        {/* SERVICE CARDS */}
        {!loading && !error && filteredServices.length > 0 && (

          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">

            {filteredServices.map((service, index) => (

              <article
                key={service.id}
                className="group flex flex-col justify-between overflow-hidden rounded-2xl border border-[#DDD5C8] bg-white/50 transition duration-300 hover:-translate-y-2 hover:border-[#B69A6C] hover:bg-white hover:shadow-xl"
              >

                <div className="relative aspect-[3/2] w-full overflow-hidden bg-[#E8E1D5]">
                  <Image
                    src={service.imageUrl || "/images/services/coupe-classique.jpg"}
                    alt={`Photo de la prestation ${service.name}`}
                    fill
                    sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
                    className="object-cover transition duration-500 group-hover:scale-105"
                  />
                </div>

                <div className="flex flex-1 flex-col justify-between p-8">

                  <div className="flex items-center justify-between">

                    <span className="font-serif text-4xl text-[#C4AA7C]">
                      {String(index + 1).padStart(2, "0")}
                    </span>

                    <span className="rounded-full bg-[#EDE5D7] px-4 py-2 text-[10px] font-semibold uppercase tracking-wider text-[#927747]">
                      {service.category}
                    </span>

                  </div>

                  <div className="mb-6 mt-8 h-px w-12 bg-[#B69A6C] transition-all group-hover:w-20" />

                  <h3 className="font-serif text-3xl">
                    {service.name}
                  </h3>

                  <p className="mt-4 min-h-16 text-sm leading-7 text-[#777064]">
                    {service.description}
                  </p>

                </div>

                <div>

                  <div className="mt-8 flex items-end justify-between border-t border-[#E8E1D5] pt-6">

                    <div>
                      <p className="text-[10px] tracking-[0.2em] text-[#918879]">
                        TARIF
                      </p>

                      <p className="mt-2 text-2xl font-semibold">
                        {formatPrice(service.price, service.currency)}
                      </p>
                    </div>

                    <div className="text-right">
                      <p className="text-[10px] tracking-[0.2em] text-[#918879]">
                        DURÉE
                      </p>

                      <p className="mt-2 text-sm font-medium">
                        {service.durationMinutes} min
                      </p>
                    </div>

                  </div>

                  <Link
                    href={`/booking?serviceId=${service.id}`}
                    className="mt-7 flex w-full items-center justify-between rounded-full bg-[#171714] px-6 py-4 text-xs font-bold tracking-wider text-white transition hover:bg-[#A17C42]"
                  >
                    CHOISIR CETTE PRESTATION
                    <span>↗</span>
                  </Link>

                </div>

              </article>

            ))}

          </div>

        )}

      </section>

      {/* FOOTER */}
      <footer className="bg-[#171714] px-6 py-10 text-center text-white/60">

        <Link href="/" className="font-bold tracking-[0.2em] text-white">
          HAIRCUTSTYLE
        </Link>

        <p className="mt-3 text-xs">
          L&apos;art du style, simplement.
        </p>

        <p className="mt-7 text-[10px]">
          © HairCutStyle. Tous droits réservés.
        </p>

      </footer>

    </main>
  );
}
