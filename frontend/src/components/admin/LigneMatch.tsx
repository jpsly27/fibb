import Link from "next/link";
import { AlertTriangle, ChevronRight, CircleX } from "lucide-react";
import { LogoEquipe } from "@/components/LogoEquipe";
import { heure, jourCourt, nomEquipe } from "@/lib/format";
import type { EtatSaisie, LigneSemaine } from "@/lib/admin/types";
import { PastilleEtat } from "./Pastilles";

const actions: Record<EtatSaisie, string> = {
  A_SAISIR: "Saisir",
  BROUILLON: "Reprendre",
  PUBLIE: "Voir",
  A_VENIR: "Calendrier",
  REPORTE: "Reprogrammer",
};

/** Un match de la semaine : date, affiche, score publié, état de la saisie et action principale. */
export function LigneMatch({ ligne, avecCompetition = false }: { ligne: LigneSemaine; avecCompetition?: boolean }) {
  const { match, etat, brouillon, erreurs, alertes } = ligne;
  const publie = etat === "PUBLIE";
  const principal = etat === "A_SAISIR" || etat === "BROUILLON";
  return (
    <li>
      <Link
        href={`/admin/matchs/${match.id}`}
        className="group grid grid-cols-[1fr_auto] items-center gap-x-4 gap-y-2 px-4 py-3 transition hover:bg-orange-doux/50 md:grid-cols-[8.5rem_1fr_auto_auto]"
      >
        <span className="col-span-2 text-xs text-encre-douce md:col-span-1">
          {avecCompetition && match.competitionNom && (
            <strong className="block text-encre">{match.competitionNom}</strong>
          )}
          <span className="font-semibold text-encre">{jourCourt(match.dateHeure)}</span> · {heure(match.dateHeure)}
          <span className="block">{match.journee ? `Journée ${match.journee}` : match.phaseLibelle}</span>
        </span>
        <span className="min-w-0 space-y-1">
          {[
            { equipe: match.domicile, score: match.scoreDomicile },
            { equipe: match.exterieur, score: match.scoreExterieur },
          ].map(({ equipe, score }) => (
            <span key={equipe.id} className="flex items-center gap-2.5">
              <LogoEquipe equipe={equipe} taille={22} />
              <span
                className={`truncate ${publie && match.vainqueurId === equipe.id ? "font-bold" : ""}`}
                title={equipe.nom}
              >
                {nomEquipe(equipe)}
              </span>
              {publie && <span className="titre chiffres ml-auto text-xl font-bold">{score ?? "–"}</span>}
            </span>
          ))}
        </span>
        <span className="col-span-2 flex flex-wrap items-center gap-2 md:col-span-1 md:w-56 md:justify-end">
          <PastilleEtat etat={etat} />
          {erreurs > 0 && (
            <span className="inline-flex items-center gap-1 text-xs font-semibold text-rouge">
              <CircleX className="size-3.5" aria-hidden /> {erreurs} erreur{erreurs > 1 ? "s" : ""}
            </span>
          )}
          {alertes > 0 && (
            <span className="inline-flex items-center gap-1 text-xs font-semibold text-amber-800">
              <AlertTriangle className="size-3.5" aria-hidden /> {alertes} alerte{alertes > 1 ? "s" : ""}
            </span>
          )}
          {brouillon && (
            <span className="w-full text-xs text-encre-douce md:text-right">
              par {brouillon.auteur}, {jourCourt(brouillon.majLe)} {heure(brouillon.majLe)}
            </span>
          )}
        </span>
        <span
          className={`titre col-start-2 row-start-2 inline-flex items-center gap-0.5 justify-self-end rounded-full px-3.5 py-1.5 text-base font-bold whitespace-nowrap md:col-start-auto md:row-start-auto ${
            principal
              ? "bg-orange-fonce text-white group-hover:bg-orange"
              : "text-vert ring-1 ring-ligne-forte group-hover:bg-white"
          }`}
        >
          {actions[etat]} <ChevronRight className="size-4" aria-hidden />
        </span>
      </Link>
    </li>
  );
}
