import Link from "next/link";
import { EnTete } from "@/components/EnTete";
import { PiedDePage } from "@/components/PiedDePage";
import { Conteneur } from "@/components/Section";

// Rendue sous la seule mise en page racine (adresse inconnue, ou notFound() d'une page du site) :
// elle porte donc elle-même l'en-tête et le pied du site.
export default function Introuvable() {
  return (
    <>
      <EnTete />
      <main id="contenu" className="flex-1">
        <Conteneur className="py-24 text-center">
          <p className="titre text-9xl font-extrabold italic text-orange">404</p>
          <h1 className="titre mt-2 text-4xl font-extrabold italic">Air ball !</h1>
          <p className="mt-3 text-encre-douce">Cette page n&apos;existe pas ou plus.</p>
          <Link
            href="/"
            className="titre mt-8 inline-block rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white hover:bg-orange"
          >
            Retour à l&apos;accueil
          </Link>
        </Conteneur>
      </main>
      <PiedDePage />
    </>
  );
}
