"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

/** Onglets de navigation (lien actif selon l'adresse). */
export function Onglets({ onglets }: { onglets: { href: string; libelle: string }[] }) {
  const chemin = usePathname();
  return (
    <nav aria-label="Sections" className="defile -mb-px">
      <ul className="flex gap-1">
        {onglets.map((o) => {
          const actif = chemin === o.href;
          return (
            <li key={o.href}>
              <Link
                href={o.href}
                aria-current={actif ? "page" : undefined}
                className={`titre block whitespace-nowrap border-b-4 px-4 py-3 text-lg font-bold ${
                  actif ? "border-orange text-white" : "border-transparent text-white/60 hover:text-white"
                }`}
              >
                {o.libelle}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
