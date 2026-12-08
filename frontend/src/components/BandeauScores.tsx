import Link from "next/link";
import type { Match } from "@/lib/types";
import { nomEquipe } from "@/lib/format";

/** Bandeau défilant des derniers scores (pause au survol, figé si l'utilisateur limite les animations). */
export function BandeauScores({ matchs }: { matchs: Match[] }) {
  if (matchs.length === 0) return null;
  const elements = [...matchs, ...matchs];
  return (
    <div className="overflow-hidden border-y border-white/10 bg-nuit-2 text-white">
      <div className="flex">
        <p className="titre z-10 flex shrink-0 items-center bg-orange-fonce px-4 text-sm font-bold tracking-wider">
          Derniers scores
        </p>
        <ul className="bandeau-scores flex w-max items-center">
          {elements.map((m, i) => (
            <li key={`${m.id}-${i}`} aria-hidden={i >= matchs.length}>
              <Link
                href={`/matchs/${m.id}`}
                tabIndex={i >= matchs.length ? -1 : undefined}
                className="flex items-center gap-3 border-r border-white/10 px-5 py-2.5 text-sm hover:bg-white/5"
              >
                <span className="titre text-xs font-semibold text-orange">{m.competitionNom}</span>
                <Equipe nom={nomEquipe(m.domicile)} score={m.scoreDomicile} gagne={m.vainqueurId === m.domicile.id} />
                <span className="text-white/30">–</span>
                <Equipe nom={nomEquipe(m.exterieur)} score={m.scoreExterieur} gagne={m.vainqueurId === m.exterieur.id} />
              </Link>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}

function Equipe({ nom, score, gagne }: { nom: string; score?: number; gagne: boolean }) {
  return (
    <span className={`flex items-center gap-1.5 whitespace-nowrap ${gagne ? "font-bold" : "text-white/65"}`}>
      {nom}
      <span className="titre chiffres text-lg">{score ?? "–"}</span>
    </span>
  );
}
