"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { CalendarDays, History, LogOut } from "lucide-react";
import { appel } from "@/lib/admin/client";

const liens = [
  { href: "/admin", libelle: "Semaine", icone: CalendarDays },
  { href: "/admin/journal", libelle: "Journal", icone: History },
];

export function LiensAdmin() {
  const chemin = usePathname();
  return (
    <nav aria-label="Back-office">
      <ul className="flex items-center gap-1">
        {liens.map(({ href, libelle, icone: Icone }) => {
          const actif = href === "/admin" ? chemin === "/admin" || chemin.startsWith("/admin/matchs") : chemin.startsWith(href);
          return (
            <li key={href}>
              <Link
                href={href}
                aria-current={actif ? "page" : undefined}
                className={`titre inline-flex items-center gap-1.5 rounded-md px-2.5 py-1.5 text-[17px] font-semibold ${
                  actif ? "bg-white/12 text-white" : "text-white/70 hover:bg-white/8 hover:text-white"
                }`}
              >
                <Icone className="size-4" aria-hidden />
                {libelle}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}

export function BoutonDeconnexion() {
  const router = useRouter();
  const [envoi, setEnvoi] = useState(false);

  async function deconnecter() {
    setEnvoi(true);
    try {
      await appel<void>("/auth/deconnexion", "POST");
    } catch {
      // Session déjà terminée : on retourne quand même à la connexion.
    }
    router.replace("/admin/connexion");
    router.refresh();
  }

  return (
    <button
      type="button"
      onClick={deconnecter}
      disabled={envoi}
      className="inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-white/80 ring-1 ring-white/20 hover:bg-white/10 hover:text-white disabled:opacity-60"
    >
      <LogOut className="size-4" aria-hidden />
      <span className="hidden sm:inline">Déconnexion</span>
    </button>
  );
}
