
import Image from "next/image";

const serviceImages = [
  "/images/services/coupe-et-barbe.jpg",
  "/images/services/beard-trim.jpg",
  "/images/services/soin-capillaire.jpg",
];

const services = [
  {
    number: "01",
    title: "Coupe & coiffage",
    description:
      "Un style soigné, adapté à votre personnalité et à vos envies.",
    label: "LE STYLE",
  },
  {
    number: "02",
    title: "Barbe & contours",
    description:
      "Des finitions précises pour une apparence nette et élégante.",
    label: "LA PRÉCISION",
  },
  {
    number: "03",
    title: "Soins & entretien",
    description:
      "Prenez soin de votre apparence avec une attention particulière.",
    label: "LE SOIN",
  },
];

const steps = [
  {
    number: "01",
    title: "Choisissez",
    description: "Découvrez nos prestations et sélectionnez celle qui vous convient.",
  },
  {
    number: "02",
    title: "Réservez",
    description: "Choisissez votre styliste et votre créneau disponible.",
  },
  {
    number: "03",
    title: "Profitez",
    description: "Recevez votre confirmation et profitez de votre rendez-vous.",
  },
];

export default function Home() {
  return (
    <main className="min-h-screen overflow-hidden bg-[#F6F2E9] text-[#171714]">
      {/* NAVIGATION */}
      <header className="sticky top-0 z-50 border-b border-black/10 bg-[#F6F2E9]/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-6 py-5 lg:px-10">
          <a href="#" className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-full bg-[#171714] text-lg font-serif text-[#D2B17A]">
              H.
            </div>
            <div>
              <p className="text-xl font-bold tracking-[0.16em]">
                HAIRCUTSTYLE
              </p>
              <p className="text-[9px] tracking-[0.32em] text-[#927747]">
                THE ART OF GROOMING
              </p>
            </div>
          </a>

          <nav className="hidden items-center gap-9 text-sm font-medium md:flex">
            <a href="#accueil" className="transition hover:text-[#A17C42]">
              Accueil
            </a>
            <a href="#prestations" className="transition hover:text-[#A17C42]">
              Prestations
            </a>
            <a href="#concept" className="transition hover:text-[#A17C42]">
              Notre concept
            </a>
            <a href="/reservations" className="transition hover:text-[#A17C42]">
              Mes réservations
            </a>
          </nav>

          <a
            href="#reservation"
            className="rounded-full bg-[#171714] px-6 py-3 text-xs font-semibold tracking-wider text-white transition hover:bg-[#A17C42]"
          >
            RÉSERVER <span className="ml-2">↗</span>
          </a>
        </div>
      </header>

      {/* HERO */}
      <section
        id="accueil"
        className="relative bg-[#171714] text-[#F6F2E9]"
      >
        <div className="mx-auto grid min-h-[650px] max-w-7xl items-center gap-12 px-6 py-20 lg:grid-cols-2 lg:px-10 lg:py-24">
          <div className="relative z-10">
            <div className="mb-8 inline-flex items-center gap-3 rounded-full border border-[#D2B17A]/40 px-4 py-2">
              <span className="h-2 w-2 rounded-full bg-[#D2B17A]" />
              <span className="text-[10px] font-medium tracking-[0.25em] text-[#D2B17A]">
                L&apos;ART DU STYLE, SIMPLEMENT
              </span>
            </div>

            <h1 className="max-w-2xl font-serif text-6xl leading-[1.08] tracking-tight sm:text-7xl lg:text-8xl">
              Votre style.
              <br />
              Votre identité.
              <br />
              <span className="italic text-[#D2B17A]">
                Votre moment.
              </span>
            </h1>

            <p className="mt-8 max-w-lg text-base leading-8 text-white/60">
              Bienvenue chez HairCutStyle. Découvrez une nouvelle expérience
              de réservation et prenez rendez-vous avec le style qui vous
              ressemble.
            </p>

            <div className="mt-10 flex flex-wrap items-center gap-5">
              <a
                href="#reservation"
                className="rounded-full bg-[#D2B17A] px-8 py-4 text-sm font-bold text-[#171714] transition hover:bg-[#E7D3AE]"
              >
                Réserver maintenant <span className="ml-3">↗</span>
              </a>

              <a
                href="#prestations"
                className="text-sm font-medium text-white/80 transition hover:text-[#D2B17A]"
              >
                Découvrir nos prestations ↓
              </a>
            </div>

            <div className="mt-16 flex gap-10 border-t border-white/15 pt-7">
              <div>
                <p className="font-serif text-3xl text-[#D2B17A]">01</p>
                <p className="mt-1 text-xs tracking-wider text-white/50">
                  SALON
                </p>
              </div>
              <div>
                <p className="font-serif text-3xl text-[#D2B17A]">∞</p>
                <p className="mt-1 text-xs tracking-wider text-white/50">
                  POSSIBILITÉS
                </p>
              </div>
              <div>
                <p className="font-serif text-3xl text-[#D2B17A]">100%</p>
                <p className="mt-1 text-xs tracking-wider text-white/50">
                  STYLE
                </p>
              </div>
            </div>
          </div>

          {/* VISUAL */}
          <div className="relative mx-auto h-[480px] w-full max-w-lg lg:h-[570px]">
            <div
              className="absolute inset-0 rounded-t-[220px] rounded-b-2xl bg-cover bg-center"
              style={{
                backgroundImage:
                  "linear-gradient(180deg, rgba(23,23,20,0.05), rgba(23,23,20,0.3)), url('/images/services/coupe-et-barbe.jpg')",
              }}
            />

            <div className="absolute bottom-7 left-[-12px] rounded-xl border border-white/10 bg-[#252520]/95 p-5 shadow-2xl sm:left-[-30px]">
              <p className="text-[10px] tracking-[0.25em] text-[#D2B17A]">
                HAIRCUTSTYLE
              </p>
              <p className="mt-2 font-serif text-2xl text-white">
                Le style vous attend.
              </p>
              <p className="mt-2 text-xs text-white/50">
                Une expérience pensée pour vous.
              </p>
            </div>

            <div className="absolute right-[-8px] top-10 rounded-full border border-[#D2B17A]/50 bg-[#171714] px-5 py-4 text-center shadow-xl">
              <p className="font-serif text-2xl text-[#D2B17A]">H.</p>
              <p className="text-[8px] tracking-[0.2em] text-white/70">
                EST. STYLE
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* SERVICES */}
      <section id="prestations" className="px-6 py-24 lg:px-10 lg:py-32">
        <div className="mx-auto max-w-7xl">
          <div className="flex flex-col justify-between gap-6 md:flex-row md:items-end">
            <div>
              <p className="text-xs font-bold tracking-[0.3em] text-[#A17C42]">
                NOTRE UNIVERS
              </p>
              <h2 className="mt-4 font-serif text-5xl leading-tight sm:text-6xl">
                Le détail fait
                <br />
                <span className="italic text-[#A17C42]">la différence.</span>
              </h2>
            </div>
            <p className="max-w-md text-sm leading-7 text-[#6E6A60]">
              Chaque prestation est une occasion de prendre soin de vous.
              Explorez notre univers et découvrez les services proposés par
              notre salon.
            </p>
          </div>

          <div className="mt-16 grid gap-5 md:grid-cols-3">
            {services.map((service, index) => (
              <article
                key={service.number}
                className="group relative flex min-h-[380px] flex-col justify-between overflow-hidden border border-[#DCD5C8] p-8 text-white transition duration-300 hover:-translate-y-2 hover:shadow-2xl"
              >
                <Image
                  src={serviceImages[index]}
                  alt={`Prestation ${service.title}`}
                  fill
                  sizes="(max-width: 768px) 100vw, 33vw"
                  className="object-cover transition duration-500 group-hover:scale-105"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-[#171714]/95 via-[#171714]/55 to-[#171714]/20" />

                <div className="relative z-10 flex items-center justify-between">
                  <span className="font-serif text-4xl text-[#B69A6C]">
                    {service.number}
                  </span>
                  <span className="text-[9px] tracking-[0.22em] text-[#A17C42]">
                    {service.label}
                  </span>
                </div>

                <div className="relative z-10">
                  <div className="mb-7 h-px w-12 bg-[#B69A6C] transition-all group-hover:w-20" />
                  <h3 className="font-serif text-3xl">
                    {service.title}
                  </h3>
                  <p className="mt-4 text-sm leading-7 text-white/75">
                    {service.description}
                  </p>
                  <a
                    href="/services"
                    className="mt-8 inline-flex items-center gap-3 text-xs font-bold tracking-widest text-[#A17C42]"
                  >
                    DÉCOUVRIR <span>↗</span>
                  </a>
                </div>
              </article>
            ))}
          </div>

          <p className="mt-6 text-xs text-[#8B8579]">
            <a href="/services" className="underline underline-offset-4 hover:text-[#A17C42]">
              Parcourez les 20 prestations, leurs photos et leurs tarifs.
            </a>
          </p>
        </div>
      </section>

      {/* CONCEPT */}
      <section id="concept" className="bg-[#E9E3D7] px-6 py-24 lg:px-10 lg:py-28">
        <div className="mx-auto max-w-7xl">
          <div className="text-center">
            <p className="text-xs font-bold tracking-[0.3em] text-[#A17C42]">
              SIMPLE. RAPIDE. ÉLÉGANT.
            </p>
            <h2 className="mt-5 font-serif text-5xl sm:text-6xl">
              Votre rendez-vous en
              <span className="italic text-[#A17C42]"> trois étapes.</span>
            </h2>
            <p className="mx-auto mt-5 max-w-xl text-sm leading-7 text-[#716B60]">
              Nous simplifions votre expérience pour que vous puissiez vous
              concentrer sur l&apos;essentiel : vous.
            </p>
          </div>

          <div className="mt-16 grid gap-12 md:grid-cols-3">
            {steps.map((step) => (
              <div key={step.number} className="text-center">
                <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-full border border-[#B69A6C] font-serif text-3xl text-[#A17C42]">
                  {step.number}
                </div>
                <h3 className="mt-7 font-serif text-3xl">{step.title}</h3>
                <p className="mx-auto mt-4 max-w-xs text-sm leading-7 text-[#716B60]">
                  {step.description}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* BOOKING CTA */}
      <section id="reservation" className="bg-[#171714] px-6 py-24 text-center text-[#F6F2E9] lg:py-32">
        <p className="text-xs font-bold tracking-[0.3em] text-[#D2B17A]">
          LE MOMENT EST VENU
        </p>
        <h2 className="mx-auto mt-6 max-w-3xl font-serif text-5xl leading-tight sm:text-7xl">
          Prêt à révéler
          <br />
          <span className="italic text-[#D2B17A]">votre style ?</span>
        </h2>
        <p className="mx-auto mt-7 max-w-lg text-sm leading-7 text-white/55">
          Votre prochaine expérience HairCutStyle commence ici.
          Choisissez votre prestation et préparez votre prochain rendez-vous.
        </p>
        <a
          href="/booking"
          className="mt-10 inline-flex rounded-full bg-[#D2B17A] px-9 py-4 text-sm font-bold text-[#171714] transition hover:bg-[#E7D3AE]"
        >
          Commencer ma réservation <span className="ml-3">↗</span>
        </a>
        <p className="mt-5 text-xs text-white/35">
          Réservation en ligne · Plusieurs stylistes · Une expérience simple
        </p>
      </section>

      {/* FOOTER */}
      <footer className="bg-[#11110F] px-6 py-10 text-white/60 lg:px-10">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-6 md:flex-row">
          <div className="text-center md:text-left">
            <p className="font-bold tracking-[0.18em] text-white">
              HAIRCUTSTYLE
            </p>
            <p className="mt-2 text-[10px] tracking-[0.22em]">
              THE ART OF GROOMING
            </p>
          </div>
          <p className="text-xs">
            © HairCutStyle. Tous droits réservés.
          </p>
          <a href="#accueil" className="text-xs transition hover:text-[#D2B17A]">
            Retour en haut ↑
          </a>
        </div>
      </footer>
    </main>
  );
}
