import type { ReactNode } from "react";
import { BarreAdmin } from "@/components/admin/BarreAdmin";
import { compteConnecte, versConnexion } from "@/lib/admin/serveur";

/** Pages réservées aux comptes de la fédération : le compte est relu à chaque affichage (désactivation immédiate). */
export default async function EspaceAdmin({ children }: { children: ReactNode }) {
  const compte = await compteConnecte();
  if (!compte) {
    return versConnexion();
  }
  return (
    <>
      <BarreAdmin compte={compte} />
      <main id="contenu" className="flex-1 bg-surface-douce pb-16">
        {children}
      </main>
    </>
  );
}
