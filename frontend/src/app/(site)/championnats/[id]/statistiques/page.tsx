import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { StatsEquipes, StatsJoueurs } from "@/lib/types";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Vide } from "@/components/Section";
import { nombre, nomEquipe, pct, signe } from "@/lib/format";

const colonnes = [
  { code: "MINUTES", libelle: "Min", titre: "Minutes" },
  { code: "POINTS", libelle: "Pts", titre: "Points" },
  { code: "REBONDS", libelle: "Reb", titre: "Rebonds" },
  { code: "PASSES", libelle: "Pd", titre: "Passes décisives" },
  { code: "INTERCEPTIONS", libelle: "Int", titre: "Interceptions" },
  { code: "CONTRES", libelle: "Ctr", titre: "Contres" },
  { code: "TROIS_POINTS", libelle: "3pts", titre: "Tirs à 3 points réussis" },
  { code: "PCT_TIRS", libelle: "%Tirs", titre: "Adresse aux tirs" },
  { code: "PCT_3PTS", libelle: "%3pts", titre: "Adresse à 3 points" },
  { code: "PCT_LF", libelle: "%LF", titre: "Adresse aux lancers francs" },
  { code: "EVALUATION", libelle: "Éval", titre: "Évaluation FIBA" },
] as const;

export const metadata: Metadata = { title: "Statistiques" };

export default async function PageStatistiques({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ tri?: string; mode?: string; vue?: string }>;
}) {
  const { id } = await params;
  const { tri: triDemande, mode, vue } = await searchParams;
  const tri = colonnes.some((c) => c.code === triDemande) ? triDemande! : "POINTS";
  const totaux = mode === "totaux";
  const lien = (changes: Record<string, string | undefined>) => {
    const p = new URLSearchParams();
    const valeurs = { tri, mode, vue, ...changes };
    Object.entries(valeurs).forEach(([k, v]) => v && p.set(k, v));
    return `?${p.toString()}`;
  };

  // Moyennes / totaux : inutile quand seuls les points sont connus (les deux colonnes sont affichées).
  const bascule = (avecMode: boolean) => (
    <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
      <div className="inline-flex rounded-full bg-surface-douce p-1">
        <Lien href={lien({ vue: undefined })} actif={vue !== "equipes"}>
          Joueurs
        </Lien>
        <Lien href={lien({ vue: "equipes" })} actif={vue === "equipes"}>
          Équipes
        </Lien>
      </div>
      {vue !== "equipes" && avecMode && (
        <div className="inline-flex rounded-full bg-surface-douce p-1">
          <Lien href={lien({ mode: undefined })} actif={!totaux}>
            Moyennes
          </Lien>
          <Lien href={lien({ mode: "totaux" })} actif={totaux}>
            Totaux
          </Lien>
        </div>
      )}
    </div>
  );

  if (vue === "equipes") {
    const stats = await api<StatsEquipes>(`/competitions/${id}/statistiques/equipes`);
    // Feuilles « points par joueur » : rebonds, passes, adresse… ne sont pas relevés dans cette ligue.
    const detail = stats.equipes.some((e) => e.attaque.matchsDetailles > 0);
    return (
      <>
        {bascule(false)}
        <div className="defile rounded-xl border border-ligne">
          <table className="table-stats text-sm">
            <thead>
              <tr>
                <th className="gauche">Équipe</th>
                <th>J</th>
                <th>V</th>
                <th className="tri">Pts/m</th>
                <th>Encaissés/m</th>
                {detail ? (
                  <>
                    <th>Reb</th>
                    <th>Pd</th>
                    <th>Int</th>
                    <th>Ctr</th>
                    <th>BP</th>
                    <th>%Tirs</th>
                    <th>%3pts</th>
                    <th>%LF</th>
                    <th>Éval</th>
                  </>
                ) : (
                  <th title="Écart moyen par match">Écart/m</th>
                )}
              </tr>
            </thead>
            <tbody>
              {stats.equipes.map((e) => (
                <tr key={e.equipe.id}>
                  <td className="gauche">
                    <Link href={`/equipes/${e.equipe.slug}?competition=${id}`} className="flex items-center gap-2 font-semibold hover:text-orange-fonce">
                      <LogoEquipe equipe={e.equipe} taille={24} />
                      {nomEquipe(e.equipe)}
                    </Link>
                  </td>
                  <td>{e.joues}</td>
                  <td>{e.victoires}</td>
                  <td className="tri">{nombre(e.pointsParMatch)}</td>
                  <td>{nombre(e.pointsEncaissesParMatch)}</td>
                  {detail ? (
                    <>
                      <td>{nombre(e.moyennes.rebonds)}</td>
                      <td>{nombre(e.moyennes.passes)}</td>
                      <td>{nombre(e.moyennes.interceptions)}</td>
                      <td>{nombre(e.moyennes.contres)}</td>
                      <td>{nombre(e.moyennes.ballesPerdues)}</td>
                      <td>{pct(e.attaque.pctTirs)}</td>
                      <td>{pct(e.attaque.pct3)}</td>
                      <td>{pct(e.attaque.pctLf)}</td>
                      <td>{nombre(e.moyennes.evaluation)}</td>
                    </>
                  ) : (
                    <td>{signe(Math.round((e.pointsParMatch - e.pointsEncaissesParMatch) * 10) / 10)}</td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="mt-3 text-sm text-encre-douce">
          {detail
            ? "Moyennes calculées sur les matchs dont la feuille de match est disponible."
            : "Dans cette ligue, la feuille de match donne les points de chaque joueur : rebonds, passes et adresse n'y figurent pas."}
        </p>
      </>
    );
  }

  const stats = await api<StatsJoueurs>(`/competitions/${id}/statistiques/joueurs?tri=${tri}`);
  // Feuilles « points par joueur » : seules les colonnes de points ont un sens.
  const detail = stats.joueurs.some((s) => s.totaux.matchsDetailles > 0);
  const visibles = detail ? colonnes : colonnes.filter((c) => c.code === "POINTS");
  const valeur = (code: string, s: StatsJoueurs["joueurs"][number]) => {
    const t = s.totaux;
    const m = s.moyennes;
    switch (code) {
      case "MINUTES":
        return totaux ? t.minutes : nombre(m.minutes);
      case "POINTS":
        return totaux ? t.points : nombre(m.points);
      case "REBONDS":
        return totaux ? t.rebonds : nombre(m.rebonds);
      case "PASSES":
        return totaux ? t.passes : nombre(m.passes);
      case "INTERCEPTIONS":
        return totaux ? t.interceptions : nombre(m.interceptions);
      case "CONTRES":
        return totaux ? t.contres : nombre(m.contres);
      case "TROIS_POINTS":
        return totaux ? t.tirs3Reussis : nombre(m.tirs3Reussis);
      case "PCT_TIRS":
        return pct(t.pctTirs);
      case "PCT_3PTS":
        return pct(t.pct3);
      case "PCT_LF":
        return pct(t.pctLf);
      case "EVALUATION":
        return totaux ? t.evaluation : nombre(m.evaluation);
    }
  };

  return (
    <>
      {bascule(detail)}
      {stats.joueurs.length === 0 ? (
        <Vide>Pas encore de statistiques pour cette compétition.</Vide>
      ) : (
        <div className="defile max-h-[75vh] overflow-y-auto rounded-xl border border-ligne">
          <table className="table-stats text-sm">
            <thead>
              <tr>
                <th className="gauche">#</th>
                <th className="gauche">Joueur</th>
                <th className="gauche">Équipe</th>
                <th title="Matchs joués">MJ</th>
                {!detail && <th title="Points marqués sur la saison">Total</th>}
                {visibles.map((c) => (
                  <th key={c.code} title={detail ? c.titre : "Points par match"} className={c.code === tri || !detail ? "tri" : ""}>
                    <Link href={lien({ tri: c.code })} scroll={false} className="hover:text-orange-fonce">
                      {detail ? c.libelle : "Pts/m"}
                      {(c.code === tri || !detail) && " ▾"}
                    </Link>
                  </th>
                ))}
                {detail && <th title="Doubles-doubles">DD</th>}
              </tr>
            </thead>
            <tbody>
              {stats.joueurs.map((s, i) => (
                <tr key={`${s.joueur.id}-${s.equipe.id}`}>
                  <td className="gauche text-encre-douce">{i + 1}</td>
                  <td className="gauche">
                    <Link href={`/joueurs/${s.joueur.slug}`} className="font-semibold hover:text-orange-fonce">
                      {s.joueur.nom}
                    </Link>
                  </td>
                  <td className="gauche">
                    <span className="flex items-center gap-1.5 text-encre-douce">
                      <LogoEquipe equipe={s.equipe} taille={18} />
                      {nomEquipe(s.equipe)}
                    </span>
                  </td>
                  <td>{s.totaux.matchs}</td>
                  {!detail && <td>{s.totaux.points}</td>}
                  {visibles.map((c) => (
                    <td key={c.code} className={c.code === tri || !detail ? "tri" : ""}>
                      {detail ? valeur(c.code, s) : nombre(s.moyennes.points)}
                    </td>
                  ))}
                  {detail && <td>{s.totaux.doubleDoubles || ""}</td>}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {detail ? (
        <p className="mt-3 text-sm text-encre-douce">
          Points et évaluation recalculés à partir des tirs de chaque feuille de match. Évaluation FIBA : points + rebonds
          + passes + interceptions + contres − tirs manqués − lancers francs manqués − balles perdues.
        </p>
      ) : (
        <p className="mt-3 text-sm text-encre-douce">
          Dans cette ligue, la feuille de match donne les points de chaque joueur : rebonds, passes, adresse et
          évaluation n&apos;y figurent pas.
        </p>
      )}
    </>
  );
}

function Lien({ href, actif, children }: { href: string; actif: boolean; children: React.ReactNode }) {
  return (
    <Link
      href={href}
      scroll={false}
      aria-current={actif ? "true" : undefined}
      className={`titre rounded-full px-4 py-1.5 text-base font-bold ${actif ? "bg-white text-encre shadow" : "text-encre-douce hover:text-encre"}`}
    >
      {children}
    </Link>
  );
}
