import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { ActualiteResume, Page } from "@/lib/types";
import { CarteActualite, libelleRubrique } from "@/components/CartesContenus";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";

export const metadata: Metadata = { title: "Actualités" };

const RUBRIQUES = ["CHAMPIONNAT", "SELECTIONS", "BAL", "WBLA", "3X3", "FORMATION", "FEDERATION"];

export default async function PageActualites({ searchParams }: { searchParams: Promise<{ page?: string; rubrique?: string }> }) {
  const { page, rubrique } = await searchParams;
  const numero = Math.max(0, Number(page) || 0);
  const resultat = await api<Page<ActualiteResume>>(
    `/actualites?page=${numero}&taille=12${rubrique ? `&rubrique=${encodeURIComponent(rubrique)}` : ""}`,
  );
  const lien = (p: number, r = rubrique) => `?${new URLSearchParams({ ...(p ? { page: String(p) } : {}), ...(r ? { rubrique: r } : {}) })}`;

  return (
    <>
      <EnTetePage surtitre="FIBB" titre="Actualités">
        <nav aria-label="Rubriques" className="mt-6 flex flex-wrap gap-2">
          <Filtre href="/actualites" actif={!rubrique}>
            Toutes
          </Filtre>
          {RUBRIQUES.map((r) => (
            <Filtre key={r} href={lien(0, r)} actif={rubrique === r}>
              {libelleRubrique(r)}
            </Filtre>
          ))}
        </nav>
      </EnTetePage>
      <Conteneur className="py-12">
        {resultat.elements.length === 0 ? (
          <Vide>Aucune actualité dans cette rubrique.</Vide>
        ) : (
          <div className="grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
            {resultat.elements.map((a) => (
              <CarteActualite key={a.id} actualite={a} />
            ))}
          </div>
        )}
        {resultat.pages > 1 && (
          <nav aria-label="Pagination" className="mt-12 flex items-center justify-center gap-4">
            {numero > 0 && (
              <Link href={lien(numero - 1)} className="rounded-full px-5 py-2 font-semibold ring-1 ring-ligne hover:ring-orange">
                ← Plus récentes
              </Link>
            )}
            <span className="text-sm text-encre-douce">
              Page {numero + 1} / {resultat.pages}
            </span>
            {numero + 1 < resultat.pages && (
              <Link href={lien(numero + 1)} className="rounded-full px-5 py-2 font-semibold ring-1 ring-ligne hover:ring-orange">
                Plus anciennes →
              </Link>
            )}
          </nav>
        )}
      </Conteneur>
    </>
  );
}

function Filtre({ href, actif, children }: { href: string; actif: boolean; children: React.ReactNode }) {
  return (
    <Link
      href={href}
      aria-current={actif ? "page" : undefined}
      className={`titre rounded-full px-4 py-1.5 text-lg font-semibold ring-1 ${
        actif ? "bg-orange font-semibold text-nuit ring-orange" : "text-white/75 ring-white/25 hover:text-white"
      }`}
    >
      {children}
    </Link>
  );
}
