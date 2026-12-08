import Link from "next/link";
import { Mail, MapPin, Phone } from "lucide-react";
import { navigation } from "./EnTete";

export function PiedDePage() {
  return (
    <footer className="mt-20 bg-nuit text-white/80">
      <div className="h-1.5 bg-[linear-gradient(90deg,var(--orange)_0_33.3%,white_33.3%_66.6%,var(--vert)_66.6%)]" />
      <div className="mx-auto grid max-w-7xl gap-10 px-4 py-12 md:grid-cols-[1.4fr_1fr_1fr]">
        <div>
          <p className="titre text-3xl font-bold text-white">Fédération Ivoirienne de Basket-Ball</p>
          <p className="mt-3 max-w-md text-sm leading-relaxed">
            Ligues d&apos;Or, d&apos;Argent, de Bronze et de Platine, championnat Espoirs : résultats, classements,
            meilleurs joueurs, sélections nationales et grands rendez-vous du basket ivoirien.
          </p>
        </div>
        <div>
          <p className="titre mb-3 text-lg font-semibold text-white">Le site</p>
          <ul className="space-y-1.5 text-sm">
            {navigation.map((n) => (
              <li key={n.href}>
                <Link href={n.href} className="hover:text-orange">
                  {n.libelle}
                </Link>
              </li>
            ))}
          </ul>
        </div>
        <div>
          <p className="titre mb-3 text-lg font-semibold text-white">Contact</p>
          <ul className="space-y-3 text-sm">
            <li className="flex gap-2">
              <MapPin className="mt-0.5 size-4 shrink-0 text-orange" aria-hidden />
              Palais des sports de Treichville, Abidjan
            </li>
            <li className="flex gap-2">
              <Phone className="mt-0.5 size-4 shrink-0 text-orange" aria-hidden />
              <a href="tel:+2250505803751" className="hover:text-orange">
                +225 05 05 80 37 51
              </a>
            </li>
            <li className="flex gap-2">
              <Mail className="mt-0.5 size-4 shrink-0 text-orange" aria-hidden />
              <a href="mailto:secretariat@fibb.basketball" className="hover:text-orange">
                secretariat@fibb.basketball
              </a>
            </li>
          </ul>
        </div>
      </div>
      <div className="border-t border-white/10">
        <div className="mx-auto flex max-w-7xl flex-wrap justify-between gap-2 px-4 py-4 text-xs text-white/50">
          <p>Concept de refonte présenté à la FIBB — démonstration, non officiel.</p>
          <Link href="/admin" className="hover:text-orange">
            Espace fédération (saisie des résultats)
          </Link>
        </div>
      </div>
    </footer>
  );
}
