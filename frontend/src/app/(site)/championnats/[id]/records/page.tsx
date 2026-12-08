import type { Metadata } from "next";
import { api } from "@/lib/api";
import type { Records } from "@/lib/types";
import { ListePerformances } from "@/components/ListePerformances";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Vide } from "@/components/Section";
import Link from "next/link";
import { dateSimple, nomEquipe } from "@/lib/format";

export const metadata: Metadata = { title: "Records" };

export default async function PageRecords({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const records = await api<Records>(`/competitions/${id}/records?nombre=5`);
  const individuels = records.individuels.filter((r) => r.performances.length > 0);
  return (
    <>
      {records.collectifs.length > 0 && (
        <section className="mb-12">
          <h2 className="titre mb-4 text-3xl font-extrabold italic">Records collectifs</h2>
          <div className="grid gap-4 md:grid-cols-3">
            {records.collectifs.map((r) => (
              <Link
                key={r.code}
                href={r.performance.matchId ? `/matchs/${r.performance.matchId}` : "#"}
                className="rounded-xl bg-nuit p-5 text-white transition hover:-translate-y-0.5"
              >
                <p className="titre text-sm font-semibold tracking-wider text-orange">{r.libelle}</p>
                <p className="titre chiffres mt-2 text-6xl font-extrabold italic">{Math.round(r.performance.valeur)}</p>
                <p className="mt-3 flex items-center gap-2 text-sm text-white/80">
                  <LogoEquipe equipe={r.performance.equipe} taille={22} />
                  {nomEquipe(r.performance.equipe)}
                  {r.performance.adversaire && <> · contre {nomEquipe(r.performance.adversaire)}</>}
                </p>
                <p className="mt-1 text-xs text-white/55">{dateSimple(r.performance.date)}</p>
              </Link>
            ))}
          </div>
        </section>
      )}
      <h2 className="titre mb-4 text-3xl font-extrabold italic">Records individuels sur un match</h2>
      {individuels.length === 0 ? (
        <Vide>Pas encore de records pour cette compétition.</Vide>
      ) : (
        <div className="grid gap-6 md:grid-cols-2 xl:grid-cols-3">
          {individuels.map((r) => (
            <section key={r.categorie.code}>
              <h3 className="titre mb-2 text-xl font-bold text-orange-fonce">{r.categorie.libelle}</h3>
              <ListePerformances performances={r.performances} avecDate />
            </section>
          ))}
        </div>
      )}
    </>
  );
}
