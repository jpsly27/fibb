import type { Metadata } from "next";
import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { api } from "@/lib/api";
import type { Match } from "@/lib/types";
import { CarteMatch } from "@/components/CarteMatch";
import { Conteneur, Vide } from "@/components/Section";
import { dateSimple } from "@/lib/format";

export const metadata: Metadata = { title: "Résultats et calendrier" };

const iso = (d: Date) => d.toISOString().slice(0, 10);

function lundi(d: Date) {
  const r = new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate()));
  r.setUTCDate(r.getUTCDate() - ((r.getUTCDay() + 6) % 7));
  return r;
}

export default async function PageResultats({ searchParams }: { searchParams: Promise<{ semaine?: string }> }) {
  const { semaine } = await searchParams;
  const reference = semaine && /^\d{4}-\d{2}-\d{2}$/.test(semaine) ? new Date(`${semaine}T00:00:00Z`) : new Date();
  const debut = lundi(reference);
  const fin = new Date(debut);
  fin.setUTCDate(fin.getUTCDate() + 6);
  const precedente = new Date(debut);
  precedente.setUTCDate(precedente.getUTCDate() - 7);
  const suivante = new Date(debut);
  suivante.setUTCDate(suivante.getUTCDate() + 7);

  const matchs = await api<Match[]>(`/matchs?du=${iso(debut)}&au=${iso(fin)}`);
  const parCompetition = new Map<string, Match[]>();
  for (const m of matchs) {
    const cle = m.competitionNom ?? m.competitionId;
    parCompetition.set(cle, [...(parCompetition.get(cle) ?? []), m]);
  }

  return (
    <>
      <section className="bg-nuit pb-10 pt-12 text-white">
        <Conteneur>
          <p className="titre text-sm font-semibold tracking-wider text-orange">Toutes les compétitions</p>
          <h1 className="titre mt-2 text-6xl font-extrabold italic md:text-7xl">Résultats</h1>
          <div className="mt-6 flex flex-wrap items-center gap-3">
            <Link href={`?semaine=${iso(precedente)}`} className="flex size-10 items-center justify-center rounded-full ring-1 ring-white/25 hover:bg-white/10" aria-label="Semaine précédente">
              <ChevronLeft className="size-5" />
            </Link>
            <p className="titre text-2xl font-bold">
              Semaine du {dateSimple(iso(debut))} au {dateSimple(iso(fin))}
            </p>
            <Link href={`?semaine=${iso(suivante)}`} className="flex size-10 items-center justify-center rounded-full ring-1 ring-white/25 hover:bg-white/10" aria-label="Semaine suivante">
              <ChevronRight className="size-5" />
            </Link>
            {semaine && (
              <Link href="/resultats" className="text-sm text-white/70 underline hover:text-white">
                Cette semaine
              </Link>
            )}
          </div>
        </Conteneur>
      </section>
      <Conteneur className="py-10">
        {matchs.length === 0 ? (
          <Vide>Aucun match cette semaine.</Vide>
        ) : (
          [...parCompetition.entries()].map(([nom, ms]) => (
            <section key={nom} className="mb-10">
              <h2 className="titre mb-3 text-3xl font-extrabold italic">
                <Link href={`/championnats/${ms[0].competitionId}`} className="hover:text-orange-fonce">
                  {nom}
                </Link>
              </h2>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                {ms.map((m) => (
                  <CarteMatch key={m.id} match={m} />
                ))}
              </div>
            </section>
          ))
        )}
      </Conteneur>
    </>
  );
}
