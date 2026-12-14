import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { FicheJoueur } from "@/lib/types";
import { Photo } from "@/components/Photo";
import { LogoEquipe } from "@/components/LogoEquipe";
import { ListePerformances } from "@/components/ListePerformances";
import { BadgeDemo } from "@/components/BandeauDemo";
import { Conteneur, Vide } from "@/components/Section";
import { jourCourt, nombre, nomEquipe, pct, tirs } from "@/lib/format";
import { JsonLd } from "@/components/JsonLd";
import { absolu, ogBase } from "@/lib/site";

type Props = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const f = await api<FicheJoueur>(`/joueurs/${slug}`);
  const j = f.joueur;
  const s = f.saisons[0];
  const equipe = f.equipeActuelle ? (f.equipeActuelle.nomClub ?? f.equipeActuelle.nom) : undefined;
  const description = [
    `${j.nom}${j.poste ? `, ${j.poste.toLowerCase()}` : ""}${equipe ? ` (${equipe})` : ""}.`,
    s?.moyennes
      ? `${nombre(s.moyennes.points)} points, ${nombre(s.moyennes.rebonds)} rebonds et ${nombre(s.moyennes.passes)} passes par match en ${s.competition.nom} ${s.competition.saisonId}.`
      : "",
    "Carrière, statistiques match par match et records personnels.",
  ].join(" ").replace(/\s+/g, " ").trim();
  return {
    title: j.nom,
    description,
    alternates: { canonical: `/joueurs/${j.slug}` },
    openGraph: { ...ogBase, type: "profile", title: j.nom, description },
  };
}

export default async function PageJoueur({ params }: Props) {
  const { slug } = await params;
  const f = await api<FicheJoueur>(`/joueurs/${slug}`);
  const j = f.joueur;
  const saison = f.saisons[0];
  const moy = saison?.moyennes;
  const journal = [...f.journal].sort((a, b) => (b.date ?? "").localeCompare(a.date ?? ""));
  // Hors Ligue d'Or, la feuille de match ne donne que les points : rebonds, passes, adresse… restent inconnus.
  const detailSaison = (saison?.totaux?.matchsDetailles ?? 0) > 0;
  const detailCarriere = f.saisons.some((s) => (s.totaux?.matchsDetailles ?? 0) > 0);
  const detailJournal = journal.some((l) => l.stats.detaillee);
  const recordSaison = saison
    ? Math.max(0, ...journal.filter((l) => l.competitionId === saison.competition.id).map((l) => l.stats.points))
    : 0;

  return (
    <>
      <JsonLd
        donnees={{
          "@type": "Person",
          name: j.nom,
          url: absolu(`/joueurs/${j.slug}`),
          ...(j.photo ? { image: absolu(j.photo) } : {}),
          ...(j.tailleCm ? { height: { "@type": "QuantitativeValue", value: j.tailleCm, unitCode: "CMT" } } : {}),
          ...(j.nationalite ? { nationality: j.nationalite } : {}),
          ...(f.equipeActuelle
            ? { memberOf: { "@type": "SportsTeam", name: f.equipeActuelle.nomClub ?? f.equipeActuelle.nom, url: absolu(`/equipes/${f.equipeActuelle.slug}`) } }
            : {}),
        }}
      />
      <section className="relative overflow-hidden bg-nuit text-white">
        <div aria-hidden className="absolute inset-0 bg-[radial-gradient(ellipse_60%_100%_at_0%_100%,rgba(0,104,55,0.55),transparent_60%),radial-gradient(ellipse_50%_80%_at_100%_0%,rgba(240,104,34,0.4),transparent_60%)]" />
        <Conteneur className="relative flex flex-wrap items-center gap-8 py-12">
          <Photo src={j.photo} nom={j.nom} taille={140} />
          <div className="min-w-0 flex-1">
            {f.equipeActuelle && (
              <Link href={`/equipes/${f.equipeActuelle.slug}`} className="flex items-center gap-2 text-white/80 hover:text-orange">
                <LogoEquipe equipe={f.equipeActuelle} taille={24} />
                {f.equipeActuelle.nomClub ?? nomEquipe(f.equipeActuelle)}
              </Link>
            )}
            <h1 className="titre mt-2 text-5xl font-extrabold italic md:text-7xl">
              {saison?.numero !== undefined && <span className="mr-3 text-orange">#{saison.numero}</span>}
              {j.nom}
            </h1>
            <p className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-white/75">
              {j.poste && <span>{j.poste}</span>}
              {j.tailleCm && <span>{j.tailleCm} cm</span>}
              {j.age && <span>{j.age} ans</span>}
              {j.nationalite && <span>{j.nationalite}</span>}
              {j.demo && (
                <span className="flex items-center gap-1.5">
                  <BadgeDemo /> joueur fictif
                </span>
              )}
            </p>
          </div>
          {moy && (
            <dl className={`grid gap-5 rounded-2xl bg-white/5 p-5 ring-1 ring-white/10 ${detailSaison ? "grid-cols-4" : "grid-cols-3"}`}>
              <Moyenne libelle={detailSaison ? "Points" : "Points / match"} valeur={moy.points} />
              {detailSaison ? (
                <>
                  <Moyenne libelle="Rebonds" valeur={moy.rebonds} />
                  <Moyenne libelle="Passes" valeur={moy.passes} />
                  <Moyenne libelle="Éval" valeur={moy.evaluation} />
                </>
              ) : (
                <>
                  <Total libelle="Points au total" valeur={saison.totaux?.points ?? 0} />
                  <Total libelle="Record sur un match" valeur={recordSaison} />
                </>
              )}
              <p className={`text-center text-xs text-white/55 ${detailSaison ? "col-span-4" : "col-span-3"}`}>
                Moyennes {saison.competition.nom} {saison.competition.saisonId} · {saison.totaux?.matchs ?? 0} matchs
              </p>
            </dl>
          )}
        </Conteneur>
      </section>

      <Conteneur className="py-10">
        <section>
          <h2 className="titre mb-4 text-3xl font-extrabold italic">Carrière</h2>
          {f.saisons.length === 0 ? (
            <Vide>Aucune statistique enregistrée.</Vide>
          ) : (
            <div className="defile rounded-xl border border-ligne">
              <table className="table-stats text-sm">
                <thead>
                  <tr>
                    <th className="gauche">Saison</th>
                    <th className="gauche">Compétition</th>
                    <th className="gauche">Équipe</th>
                    <th>MJ</th>
                    {detailCarriere && <th>Min</th>}
                    <th className="tri">Pts</th>
                    {detailCarriere ? (
                      <>
                        <th>Reb</th>
                        <th>Pd</th>
                        <th>Int</th>
                        <th>Ctr</th>
                        <th>%Tirs</th>
                        <th>%3pts</th>
                        <th>%LF</th>
                        <th>Éval</th>
                      </>
                    ) : (
                      <th title="Points marqués sur la saison">Total</th>
                    )}
                  </tr>
                </thead>
                <tbody>
                  {f.saisons.map((s, i) => {
                    // Saison à feuilles « points par joueur » : « – » pour ce qui n'est pas relevé.
                    const ok = (s.totaux?.matchsDetailles ?? 0) > 0;
                    const d = (v: React.ReactNode) => (ok ? v : "–");
                    return (
                    <tr key={i}>
                      <td className="gauche">{s.competition.saisonId}</td>
                      <td className="gauche">
                        <Link href={`/championnats/${s.competition.id}`} className="hover:text-orange-fonce">
                          {s.competition.nom}
                        </Link>
                      </td>
                      <td className="gauche">{nomEquipe(s.equipe)}</td>
                      <td>{s.totaux?.matchs ?? 0}</td>
                      {detailCarriere && <td>{d(nombre(s.moyennes?.minutes))}</td>}
                      <td className="tri">{nombre(s.moyennes?.points)}</td>
                      {detailCarriere ? (
                        <>
                          <td>{d(nombre(s.moyennes?.rebonds))}</td>
                          <td>{d(nombre(s.moyennes?.passes))}</td>
                          <td>{d(nombre(s.moyennes?.interceptions))}</td>
                          <td>{d(nombre(s.moyennes?.contres))}</td>
                          <td>{d(pct(s.totaux?.pctTirs))}</td>
                          <td>{d(pct(s.totaux?.pct3))}</td>
                          <td>{d(pct(s.totaux?.pctLf))}</td>
                          <td>{d(nombre(s.moyennes?.evaluation))}</td>
                        </>
                      ) : (
                        <td>{s.totaux?.points ?? 0}</td>
                      )}
                    </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <div className="mt-12 grid gap-12 xl:grid-cols-[1fr_340px]">
          <section className="min-w-0">
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Match par match</h2>
            {journal.length === 0 ? (
              <Vide>Aucune feuille de match.</Vide>
            ) : (
              <div className="defile max-h-[70vh] overflow-y-auto rounded-xl border border-ligne">
                <table className="table-stats text-sm">
                  <thead>
                    <tr>
                      <th className="gauche">Date</th>
                      <th className="gauche">Adversaire</th>
                      <th className="gauche">Résultat</th>
                      {detailJournal && <th>Min</th>}
                      <th className="tri">Pts</th>
                      {detailJournal && (
                        <>
                          <th>Tirs</th>
                          <th>3pts</th>
                          <th>LF</th>
                          <th>Reb</th>
                          <th>Pd</th>
                          <th>Int</th>
                          <th>Ctr</th>
                          <th>BP</th>
                          <th>Éval</th>
                        </>
                      )}
                    </tr>
                  </thead>
                  <tbody>
                    {journal.map((l) => (
                      <tr key={l.matchId}>
                        <td className="gauche">{jourCourt(l.date)}</td>
                        <td className="gauche">
                          {l.domicile ? "" : "@ "}
                          {nomEquipe(l.adversaire)}
                        </td>
                        <td className="gauche">
                          <Link href={`/matchs/${l.matchId}`} className="hover:text-orange-fonce">
                            <span className={`font-bold ${l.resultat === "V" ? "text-vert" : "text-rouge"}`}>{l.resultat}</span>{" "}
                            {l.scorePour}-{l.scoreContre}
                          </Link>
                        </td>
                        {detailJournal && <td>{l.stats.detaillee ? l.stats.minutes : "–"}</td>}
                        <td className="tri">{l.stats.points}</td>
                        {detailJournal &&
                          (l.stats.detaillee ? (
                            <>
                              <td>{tirs(l.stats.tirs2Reussis + l.stats.tirs3Reussis, l.stats.tirs2Tentes + l.stats.tirs3Tentes)}</td>
                              <td>{tirs(l.stats.tirs3Reussis, l.stats.tirs3Tentes)}</td>
                              <td>{tirs(l.stats.lfReussis, l.stats.lfTentes)}</td>
                              <td>{l.stats.rebonds}</td>
                              <td>{l.stats.passes}</td>
                              <td>{l.stats.interceptions}</td>
                              <td>{l.stats.contres}</td>
                              <td>{l.stats.ballesPerdues}</td>
                              <td>{l.stats.evaluation}</td>
                            </>
                          ) : (
                            <td colSpan={9} className="text-encre-douce">
                              points seulement
                            </td>
                          ))}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
          {f.meilleuresPerfs.length > 0 && (
            <aside>
              <h2 className="titre mb-4 text-2xl font-extrabold italic">Records personnels</h2>
              <ListePerformances performances={f.meilleuresPerfs} avecDate />
            </aside>
          )}
        </div>
      </Conteneur>
    </>
  );
}

function Moyenne({ libelle, valeur }: { libelle: string; valeur: number }) {
  return (
    <div className="text-center">
      <dd className="titre chiffres text-4xl font-extrabold">{nombre(valeur)}</dd>
      <dt className="text-xs text-white/60">{libelle}</dt>
    </div>
  );
}

function Total({ libelle, valeur }: { libelle: string; valeur: number }) {
  return (
    <div className="text-center">
      <dd className="titre chiffres text-4xl font-extrabold">{valeur}</dd>
      <dt className="text-xs text-white/60">{libelle}</dt>
    </div>
  );
}
