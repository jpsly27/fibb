import type { ReactNode } from "react";
import { EnTete } from "@/components/EnTete";
import { HautDePage } from "@/components/HautDePage";
import { PiedDePage } from "@/components/PiedDePage";

/** Site public : en-tête, contenu, pied de page, bouton « Haut de page » (le back-office a sa propre barre). */
export default function MiseEnPageSite({ children }: { children: ReactNode }) {
  return (
    <>
      <EnTete />
      <main id="contenu" className="flex-1">
        {children}
      </main>
      <PiedDePage />
      <HautDePage />
    </>
  );
}
