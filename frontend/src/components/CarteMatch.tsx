import Link from "next/link";
import type { Match } from "@/lib/types";
import { heure, jourCourt, nomEquipe, resultatEnAttente } from "@/lib/format";
import { LogoEquipe } from "./LogoEquipe";
import { BadgeDemo } from "./BandeauDemo";

/** Carte d'un match : à venir (date et heure) ou joué (score, vainqueur en gras). */
export function CarteMatch({ match, avecCompetition = false }: { match: Match; avecCompetition?: boolean }) {
  const joue = match.statut === "TERMINE" || match.statut === "FORFAIT";
  const lignes = [
    { equipe: match.domicile, score: match.scoreDomicile },
    { equipe: match.exterieur, score: match.scoreExterieur },
  ];
  return (
    <Link
      href={`/matchs/${match.id}`}
      className="revele group block rounded-xl border border-ligne bg-white p-4 transition hover:-translate-y-0.5 hover:border-orange hover:shadow-lg"
    >
      <div className="mb-3 flex items-center justify-between gap-2 text-xs text-encre-douce">
        <span className="truncate">
          {avecCompetition && match.competitionNom ? <strong className="text-encre">{match.competitionNom} · </strong> : null}
          {match.journee ? `J${match.journee}` : match.phaseLibelle}
        </span>
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          {match.demo && <BadgeDemo />}
          {statut(match)}
        </span>
      </div>
      <ul className="space-y-2">
        {lignes.map(({ equipe, score }) => {
          const gagnant = joue && match.vainqueurId === equipe.id;
          return (
            <li key={equipe.id} className="flex items-center gap-3">
              <LogoEquipe equipe={equipe} taille={28} />
              <span className={`flex-1 truncate ${gagnant ? "font-bold" : joue ? "text-encre-douce" : ""}`}>
                {nomEquipe(equipe)}
              </span>
              {joue && (
                <span className={`titre chiffres text-2xl ${gagnant ? "font-bold text-encre" : "text-encre-douce"}`}>
                  {score ?? "–"}
                </span>
              )}
            </li>
          );
        })}
      </ul>
      {!joue && match.statut !== "REPORTE" && (
        <p className="mt-3 border-t border-ligne pt-2 text-xs text-encre-douce">
          {jourCourt(match.dateHeure)} · {heure(match.dateHeure)}
          {match.salle ? ` · ${match.salle}` : ""}
        </p>
      )}
    </Link>
  );
}

function statut(m: Match) {
  switch (m.statut) {
    case "TERMINE":
      return m.prolongations > 0 ? `Final (${m.prolongations > 1 ? m.prolongations : ""}P)` : "Final";
    case "FORFAIT":
      return <span className="font-semibold text-rouge">Forfait</span>;
    case "REPORTE":
      return <span className="font-semibold text-orange-fonce">Reporté</span>;
    default:
      return resultatEnAttente(m) ? <span className="font-semibold text-amber-800">Résultat en attente</span> : jourCourt(m.dateHeure);
  }
}
