import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { Match, VueCompetition, VueJournee } from "@/lib/types";
import { CarteMatch } from "@/components/CarteMatch";
import { ListePerformances } from "@/components/ListePerformances";
import { Vide } from "@/components/Section";
import { jourLong } from "@/lib/format";

export const metadata: Metadata = { title: "Calendrier et résultats" };

export default async function PageCalendrier({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ journee?: string }>;
}) {
  const { id } = await params;
  const { journee } = await searchParams;
  const vue = await api<VueCompetition>(`/competitions/${id}`);
  const tous = await api<Match[]>(`/competitions/${id}/matchs`);
  const playoffs = tous.filter((m) => m.phase !== "SAISON_REGULIERE");
  const choixPlayoffs = journee === "playoffs";
  const numero = choixPlayoffs ? null : Number(journee) || vue.resume.journeeCourante || vue.journees[0]?.numero;

  const vueJournee = numero ? await api<VueJournee>(`/competitions/${id}/journees/${numero}`) : null;
  const matchs = choixPlayoffs ? playoffs : (vueJournee?.matchs ?? []);
  const parDate = new Map<string, Match[]>();
  for (const m of matchs) {
    const cle = m.dateHeure?.slice(0, 10) ?? "";
    parDate.set(cle, [...(parDate.get(cle) ?? []), m]);
  }

  return (
    <>
      <nav aria-label="Journées" className="defile mb-8">
        <ul className="flex gap-2 pb-2">
          {vue.journees.map((j) => {
            const actif = !choixPlayoffs && j.numero === numero;
            const finie = j.joues === j.total;
            return (
              <li key={j.numero}>
                <Link
                  href={`?journee=${j.numero}`}
                  aria-current={actif ? "page" : undefined}
                  title={`${j.joues} / ${j.total} matchs joués`}
                  className={`titre chiffres flex size-11 items-center justify-center rounded-lg text-lg font-bold ring-1 ${
                    actif
                      ? "bg-orange-fonce text-white ring-orange-fonce"
                      : finie
                        ? "bg-white text-encre ring-ligne hover:ring-orange"
                        : "bg-surface-douce text-encre-douce ring-ligne hover:ring-orange"
                  }`}
                >
                  J{j.numero}
                </Link>
              </li>
            );
          })}
          {playoffs.length > 0 && (
            <li>
              <Link
                href="?journee=playoffs"
                aria-current={choixPlayoffs ? "page" : undefined}
                className={`titre flex h-11 items-center rounded-lg px-4 text-lg font-bold ring-1 ${
                  choixPlayoffs ? "bg-orange-fonce text-white ring-orange-fonce" : "bg-white ring-ligne hover:ring-orange"
                }`}
              >
                Play-offs
              </Link>
            </li>
          )}
        </ul>
      </nav>

      <div className="grid gap-12 xl:grid-cols-[1fr_340px]">
        <div>
          {matchs.length === 0 ? (
            <Vide>Aucun match pour cette sélection.</Vide>
          ) : (
            [...parDate.entries()].map(([date, ms]) => (
              <section key={date} className="mb-8">
                <h2 className="titre mb-3 text-2xl font-bold italic first-letter:uppercase">
                  {date ? jourLong(date) : "Date à fixer"}
                </h2>
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                  {ms.map((m) => (
                    <CarteMatch key={m.id} match={m} />
                  ))}
                </div>
              </section>
            ))
          )}
        </div>
        {vueJournee && vueJournee.meilleurs.length > 0 && (
          <aside>
            <h2 className="titre mb-3 text-2xl font-bold italic">Meilleurs de la journée {vueJournee.numero}</h2>
            <ListePerformances performances={vueJournee.meilleurs} />
          </aside>
        )}
      </div>
    </>
  );
}
