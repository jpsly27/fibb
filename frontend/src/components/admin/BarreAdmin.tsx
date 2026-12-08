import Image from "next/image";
import Link from "next/link";
import { ExternalLink } from "lucide-react";
import type { Compte } from "@/lib/admin/types";
import { BoutonDeconnexion, LiensAdmin } from "./LiensAdmin";

export function BarreAdmin({ compte }: { compte: Compte }) {
  return (
    <header className="sticky top-0 z-40 bg-nuit text-white shadow-lg">
      <div className="mx-auto flex h-14 max-w-7xl items-center gap-3 px-4 sm:gap-5">
        <Link href="/admin" className="flex shrink-0 items-center gap-3" aria-label="Back-office — semaine en cours">
          <span className="rounded-md bg-white px-1.5 py-0.5">
            <Image src="/logo-fibb.png" alt="" width={56} height={28} />
          </span>
          <span className="titre hidden text-lg font-bold italic sm:inline">Back-office</span>
        </Link>
        <LiensAdmin />
        <div className="ml-auto flex items-center gap-3 text-sm">
          <Link
            href="/"
            target="_blank"
            className="hidden items-center gap-1 text-white/70 hover:text-white md:inline-flex"
          >
            Voir le site <ExternalLink className="size-3.5" aria-hidden />
          </Link>
          <span className="hidden text-right leading-tight lg:block">
            <span className="block font-semibold">{compte.nom}</span>
            <span className="block text-xs text-white/60">{compte.roleLibelle}</span>
          </span>
          <BoutonDeconnexion />
        </div>
      </div>
      <div className="h-1 bg-[linear-gradient(90deg,var(--orange)_0_33.3%,white_33.3%_66.6%,var(--vert)_66.6%)]" />
    </header>
  );
}
