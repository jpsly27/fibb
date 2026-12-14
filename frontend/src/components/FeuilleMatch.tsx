import Link from "next/link";
import type { FeuilleEquipe } from "@/lib/types";
import { nomEquipe, pct, signe, tirs } from "@/lib/format";
import { LogoEquipe } from "./LogoEquipe";
import { BadgeDemo } from "./BandeauDemo";

/**
 * Feuille de match d'une équipe (box score) avec la ligne des totaux. Feuille « points par joueur » (ligues sans
 * statistiques complètes) : seuls les points de chaque joueur.
 */
export function FeuilleMatch({ feuille }: { feuille: FeuilleEquipe }) {
  if (!feuille.joueurs.some((l) => l.detaillee)) return <FeuillePoints feuille={feuille} />;
  const t = feuille.totaux;
  return (
    <section>
      <h3 className="titre mb-3 flex items-center gap-3 text-2xl font-bold italic">
        <LogoEquipe equipe={feuille.equipe} taille={32} />
        {feuille.equipe.nomClub ?? nomEquipe(feuille.equipe)}
      </h3>
      <div className="defile rounded-xl border border-ligne">
        <table className="table-stats text-sm">
          <thead>
            <tr>
              <th className="gauche">#</th>
              <th className="gauche">Joueur</th>
              <th title="Minutes">Min</th>
              <th className="tri" title="Points">Pts</th>
              <th title="Tirs à 2 points réussis / tentés">2pts</th>
              <th title="Tirs à 3 points réussis / tentés">3pts</th>
              <th title="Lancers francs réussis / tentés">LF</th>
              <th title="Rebonds offensifs">RO</th>
              <th title="Rebonds défensifs">RD</th>
              <th title="Rebonds">Reb</th>
              <th title="Passes décisives">Pd</th>
              <th title="Balles perdues">BP</th>
              <th title="Interceptions">Int</th>
              <th title="Contres">Ctr</th>
              <th title="Fautes">F</th>
              <th title="Plus / moins">+/-</th>
              <th title="Évaluation">Éval</th>
            </tr>
          </thead>
          <tbody>
            {feuille.joueurs.map((l) => (
              <tr key={l.joueur.id} className={l.minutes === 0 ? "text-encre-douce" : ""}>
                <td className="gauche chiffres">{l.numero ?? ""}</td>
                <td className="gauche">
                  <Link href={`/joueurs/${l.joueur.slug}`} className="font-semibold hover:text-orange-fonce">
                    {l.joueur.nom}
                  </Link>
                  {l.titulaire && (
                    <span className="ml-1 text-orange-fonce" title="Titulaire">
                      *
                    </span>
                  )}
                  {l.joueur.demo && <BadgeDemo className="ml-1.5" />}
                </td>
                <td>{l.minutes}</td>
                <td className="tri">{l.points}</td>
                <td>{tirs(l.tirs2Reussis, l.tirs2Tentes)}</td>
                <td>{tirs(l.tirs3Reussis, l.tirs3Tentes)}</td>
                <td>{tirs(l.lfReussis, l.lfTentes)}</td>
                <td>{l.rebondsOffensifs}</td>
                <td>{l.rebondsDefensifs}</td>
                <td>{l.rebonds}</td>
                <td>{l.passes}</td>
                <td>{l.ballesPerdues}</td>
                <td>{l.interceptions}</td>
                <td>{l.contres}</td>
                <td className={l.fautes >= 5 ? "font-bold text-rouge" : ""}>{l.fautes}</td>
                <td>{l.plusMoins === undefined ? "" : signe(l.plusMoins)}</td>
                <td className="font-semibold">{l.evaluation}</td>
              </tr>
            ))}
          </tbody>
          {t && (
            <tfoot>
              <tr className="bg-surface-douce font-bold">
                <td className="gauche" colSpan={2}>
                  Équipe
                </td>
                <td>{t.minutes}</td>
                <td className="tri">{t.points}</td>
                <td>{tirs(t.tirs2Reussis, t.tirs2Tentes)}</td>
                <td>{tirs(t.tirs3Reussis, t.tirs3Tentes)}</td>
                <td>{tirs(t.lfReussis, t.lfTentes)}</td>
                <td>{t.rebondsOffensifs}</td>
                <td>{t.rebondsDefensifs}</td>
                <td>{t.rebonds}</td>
                <td>{t.passes}</td>
                <td>{t.ballesPerdues}</td>
                <td>{t.interceptions}</td>
                <td>{t.contres}</td>
                <td>{t.fautes}</td>
                <td></td>
                <td>{t.evaluation}</td>
              </tr>
              <tr className="text-xs text-encre-douce">
                <td className="gauche" colSpan={4}>
                  Pourcentages
                </td>
                <td>{pct(t.pct2)}</td>
                <td>{pct(t.pct3)}</td>
                <td>{pct(t.pctLf)}</td>
                <td colSpan={10} className="gauche">
                  Adresse effective {pct(t.pctEffectif)} · Tirs réels {pct(t.pctReel)}
                </td>
              </tr>
            </tfoot>
          )}
        </table>
      </div>
    </section>
  );
}

function FeuillePoints({ feuille }: { feuille: FeuilleEquipe }) {
  const joueurs = [...feuille.joueurs].sort((a, b) => b.points - a.points);
  return (
    <section>
      <h3 className="titre mb-3 flex items-center gap-3 text-2xl font-bold italic">
        <LogoEquipe equipe={feuille.equipe} taille={32} />
        {feuille.equipe.nomClub ?? nomEquipe(feuille.equipe)}
      </h3>
      <div className="defile rounded-xl border border-ligne">
        <table className="table-stats text-sm">
          <thead>
            <tr>
              <th className="gauche">#</th>
              <th className="gauche">Joueur</th>
              <th className="tri" title="Points">
                Pts
              </th>
            </tr>
          </thead>
          <tbody>
            {joueurs.map((l) => (
              <tr key={l.joueur.id}>
                <td className="gauche chiffres">{l.numero ?? ""}</td>
                <td className="gauche">
                  <Link href={`/joueurs/${l.joueur.slug}`} className="font-semibold hover:text-orange-fonce">
                    {l.joueur.nom}
                  </Link>
                  {l.joueur.demo && <BadgeDemo className="ml-1.5" />}
                </td>
                <td className="tri">{l.points}</td>
              </tr>
            ))}
          </tbody>
          <tfoot>
            <tr className="bg-surface-douce font-bold">
              <td className="gauche" colSpan={2}>
                Équipe
              </td>
              <td className="tri">{joueurs.reduce((s, l) => s + l.points, 0)}</td>
            </tr>
          </tfoot>
        </table>
      </div>
    </section>
  );
}
