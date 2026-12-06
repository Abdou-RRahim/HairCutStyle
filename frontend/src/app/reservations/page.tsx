import type { Metadata } from "next";
import Link from "next/link";
import MyReservations from "./my-reservations";

export const metadata: Metadata = {
  title: "Mes réservations | HairCutStyle",
  description: "Consultez vos rendez-vous HairCutStyle et leur statut.",
};

export default function ReservationsPage() {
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
          <Link
            href="/booking"
            className="text-sm font-medium transition hover:text-[#A17C42]"
          >
            Réserver un créneau
          </Link>
        </div>
      </header>

      <section className="mx-auto max-w-7xl px-6 pb-8 pt-16 lg:px-10 lg:pt-20">
        <p className="text-xs font-bold tracking-[0.3em] text-[#A17C42]">
          ESPACE CLIENT · DÉMONSTRATION
        </p>
        <h1 className="mt-5 font-serif text-5xl leading-tight sm:text-6xl">
          Mes réservations.
        </h1>
        <p className="mt-5 max-w-2xl text-sm leading-7 text-[#706B61]">
          Retrouvez vos rendez-vous, leurs horaires et leur état de confirmation.
        </p>
        <p className="mt-3 text-xs text-[#8B8579]">
          Cette démonstration affiche les réservations du client customer-001.
        </p>
      </section>

      <MyReservations />

      <footer className="mt-16 bg-[#171714] px-6 py-8 text-center text-xs text-white/60">
        <Link href="/" className="font-bold tracking-[0.2em] text-white">
          HAIRCUTSTYLE
        </Link>
      </footer>
    </main>
  );
}
