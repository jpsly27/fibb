import Link from "next/link";
import { ArrowDown, ArrowUp } from "lucide-react";
import type { LigneClassement } from "@/lib/types";
import { nomEquipe, signe } from "@/lib/format";
import { LogoEquipe } from "./LogoEquipe";

/** Classement : version complète (page championnat) ou compacte (accueil). */
export function TableClassement({
  lignes,
  compact = false,
  competitionId,
}: {
  lignes: LigneClassement[];
  compact?: boolean;
  competitionId?: string;
}) {
  return (
    <div className="defile rounded-xl border border-ligne">
      <table className="table-stats text-sm">
        <thead>
          <tr>
            <th className="gauche w-10">#</th>
            <th className="gauche">Équipe</th>
            <th title="Matchs joués">J</th>
            <th title="Victoires">V</th>
            <th title="Défaites">D</th>
            {!compact && <th title="Points marqués">Pour</th>}
            {!compact && <th title="Points encaissés">Contre</th>}
            <th title="Différence">Diff</th>
            <th title="Points au classement (2 la victoire, 1 la défaite, 0 le forfait)" className="tri">
              Pts
            </th>
            {!compact && <th title="Bilan à domicile">Dom.</th>}
            {!compact && <th title="Bilan à l'extérieur">Ext.</th>}
            <th className="gauche" title="Cinq derniers matchs, le plus récent à droite">
              Forme
            </th>
          </tr>
        </thead>
        <tbody>
          {lignes.map((l) => (
            <tr key={l.equipe.id}>
              <td className="gauche">
                <span className="flex items-center gap-1">
                  <span
                    className={`titre chiffres inline-flex size-7 items-center justify-center rounded-md text-base font-bold ${
                      l.qualifie ? "bg-vert text-white" : "text-encre-douce"
                    }`}
                  >
                    {l.rang}
                  </span>
                  {!compact && <Evolution valeur={l.evolution} />}
                </span>
              </td>
              <td className="gauche">
                <Link
                  href={`/equipes/${l.equipe.slug}${competitionId ? `?competition=${competitionId}` : ""}`}
                  className="flex items-center gap-2.5 font-semibold hover:text-orange-fonce"
                >
                  <LogoEquipe equipe={l.equipe} taille={26} />
                  <span>
                    {nomEquipe(l.equipe)}
                    {!compact && l.equipe.nomClub && l.equipe.nomClub !== l.equipe.nomCourt && (
                      <span className="ml-2 hidden font-normal text-encre-douce xl:inline">{l.equipe.nomClub}</span>
                    )}
                  </span>
                </Link>
              </td>
              <td>{l.joues}</td>
              <td>{l.victoires}</td>
              <td>
                {l.defaites}
                {l.forfaits > 0 && (
                  <span className="ml-0.5 text-xs text-rouge" title={`dont ${l.forfaits} forfait(s)`}>
                    ({l.forfaits}F)
                  </span>
                )}
              </td>
              {!compact && <td>{l.pointsMarques}</td>}
              {!compact && <td>{l.pointsEncaisses}</td>}
              <td className={l.difference > 0 ? "text-vert" : l.difference < 0 ? "text-rouge" : ""}>
                {signe(l.difference)}
              </td>
              <td className="tri text-base">{l.points}</td>
              {!compact && <td>{l.bilanDomicile}</td>}
              {!compact && <td>{l.bilanExterieur}</td>}
              <td className="gauche">
                <Forme forme={l.forme} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Forme({ forme }: { forme: string[] }) {
  // L'API donne le plus récent d'abord ; on affiche de gauche (ancien) à droite (récent).
  const ordre = [...forme].reverse();
  return (
    <span className="inline-flex gap-1" aria-label={`Forme : ${ordre.join(" ")}`}>
      {ordre.map((r, i) => (
        <span
          key={i}
          className={`inline-flex size-5 items-center justify-center rounded text-[10px] font-bold text-white ${
            r === "V" ? "bg-vert" : "bg-rouge/85"
          }`}
        >
          {r}
        </span>
      ))}
    </span>
  );
}

function Evolution({ valeur }: { valeur?: number }) {
  if (!valeur) return <span className="inline-block w-3.5" />;
  return valeur > 0 ? (
    <ArrowUp className="size-3.5 text-vert" aria-label={`Gagne ${valeur} place(s)`} />
  ) : (
    <ArrowDown className="size-3.5 text-rouge" aria-label={`Perd ${-valeur} place(s)`} />
  );
}
