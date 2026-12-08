import type { Metadata } from "next";
import Link from "next/link";
import { Trophy } from "lucide-react";
import { api } from "@/lib/api";
import type { Serie, Tableau } from "@/lib/types";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Vide } from "@/components/Section";
import { nomEquipe } from "@/lib/format";

export const metadata: Metadata = { title: "Phase finale" };

export default async function PageTableau({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const tableau = await api<Tableau>(`/competitions/${id}/tableau`);
  if (tableau.tours.length === 0) {
    return (
      <Vide>
        La phase finale n&apos;a pas commencé : le tableau apparaîtra avec les premiers matchs de play-offs.
      </Vide>
    );
  }
  return (
    <>
      {tableau.champion && (
        <div className="mb-10 flex items-center gap-5 rounded-2xl bg-[linear-gradient(120deg,var(--orange-fonce),var(--orange))] p-6 text-white">
          <Trophy className="size-12 shrink-0" aria-hidden />
          <LogoEquipe equipe={tableau.champion} taille={64} />
          <div>
            <p className="titre text-sm font-semibold tracking-wider text-white/80">Champion {tableau.competition.saisonId}</p>
            <p className="titre text-5xl font-extrabold italic">{tableau.champion.nomClub ?? nomEquipe(tableau.champion)}</p>
          </div>
        </div>
      )}
      <div className="defile">
        <div className="flex min-w-max gap-8 pb-4">
          {tableau.tours.map((t) => (
            <section key={t.phase} className="flex w-72 flex-col">
              <h2 className="titre mb-4 text-2xl font-bold italic">{t.libelle}</h2>
              <div className="flex flex-1 flex-col justify-around gap-4">
                {t.series.map((s, i) => (
                  <CarteSerie key={i} serie={s} />
                ))}
              </div>
            </section>
          ))}
        </div>
      </div>
      <p className="mt-4 text-sm text-encre-douce">
        Séries des play-offs, match par match.
      </p>
    </>
  );
}

function CarteSerie({ serie }: { serie: Serie }) {
  const lignes = [
    { equipe: serie.equipeA, victoires: serie.victoiresA },
    { equipe: serie.equipeB, victoires: serie.victoiresB },
  ];
  const premierMatch = serie.matchs[0];
  const contenu = (
    <ul className="divide-y divide-ligne">
      {lignes.map(({ equipe, victoires }, i) => {
        const gagnant = serie.vainqueur && equipe && serie.vainqueur.id === equipe.id;
        return (
          <li key={i} className={`flex items-center gap-3 px-4 py-3 ${gagnant ? "font-bold" : "text-encre-douce"}`}>
            <LogoEquipe equipe={equipe} taille={28} />
            <span className="flex-1 truncate">{nomEquipe(equipe)}</span>
            <span className={`titre chiffres text-2xl ${gagnant ? "text-orange-fonce" : ""}`}>{victoires}</span>
          </li>
        );
      })}
    </ul>
  );
  return premierMatch ? (
    <Link
      href={`/matchs/${premierMatch}`}
      className="block overflow-hidden rounded-xl border border-ligne bg-white transition hover:border-orange hover:shadow-md"
    >
      {contenu}
    </Link>
  ) : (
    <div className="overflow-hidden rounded-xl border border-ligne bg-white">{contenu}</div>
  );
}
