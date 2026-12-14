import type { Metadata } from "next";
import Link from "next/link";
import { AlertTriangle, CheckCircle2, MapPin, XCircle } from "lucide-react";
import { api } from "@/lib/api";
import type { FicheMatch, Totaux } from "@/lib/types";
import { LogoEquipe } from "@/components/LogoEquipe";
import { FeuilleMatch } from "@/components/FeuilleMatch";
import { CarteMatch } from "@/components/CarteMatch";
import { BadgeDemo } from "@/components/BandeauDemo";
import { Conteneur, Vide } from "@/components/Section";
import { JsonLd } from "@/components/JsonLd";
import { heure, jourLong, nomEquipe, resultatEnAttente } from "@/lib/format";
import { absolu, nomFederation, ogBase } from "@/lib/site";

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const { id } = await params;
  const f = await api<FicheMatch>(`/matchs/${id}`);
  const m = f.match;
  const joue = m.statut === "TERMINE" || m.statut === "FORFAIT";
  const affiche = joue
    ? `${nomEquipe(m.domicile)} ${m.scoreDomicile}-${m.scoreExterieur} ${nomEquipe(m.exterieur)}`
    : `${nomEquipe(m.domicile)} – ${nomEquipe(m.exterieur)}`;
  const contexte = [f.competition?.nom ?? m.competitionNom, f.competition?.saisonId, m.journee ? `journée ${m.journee}` : (m.libelle ?? m.phaseLibelle)]
    .filter(Boolean)
    .join(", ");
  const description = joue
    ? `${m.domicile.nom} ${m.scoreDomicile}-${m.scoreExterieur} ${m.exterieur.nom} (${contexte}). Score par quart-temps et feuille de match : ${detaillee(f) ? "points, rebonds, passes et évaluation de chaque joueur" : "points de chaque joueur"}.`
    : `${m.domicile.nom} contre ${m.exterieur.nom} (${contexte}), ${jourLong(m.dateHeure)}${m.salle ? `, ${m.salle}` : ""}.`;
  return { title: affiche, description, alternates: { canonical: `/matchs/${m.id}` }, openGraph: { ...ogBase, title: affiche, description } };
}

export default async function PageMatch({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const fiche = await api<FicheMatch>(`/matchs/${id}`);
  const m = fiche.match;
  const joue = m.statut === "TERMINE" || m.statut === "FORFAIT";
  const erreurs = fiche.anomalies.filter((a) => a.gravite === "ERREUR");
  const alertes = fiche.anomalies.filter((a) => a.gravite === "ALERTE");

  return (
    <>
      <JsonLd
        donnees={{
          "@type": "SportsEvent",
          name: `${m.domicile.nom} – ${m.exterieur.nom}`,
          sport: "Basketball",
          startDate: m.dateHeure,
          eventStatus: m.statut === "REPORTE" ? "https://schema.org/EventPostponed" : "https://schema.org/EventScheduled",
          ...(m.salle ? { location: { "@type": "Place", name: m.salle, address: { "@type": "PostalAddress", addressCountry: "CI" } } } : {}),
          homeTeam: { "@type": "SportsTeam", name: m.domicile.nom, url: absolu(`/equipes/${m.domicile.slug}`) },
          awayTeam: { "@type": "SportsTeam", name: m.exterieur.nom, url: absolu(`/equipes/${m.exterieur.slug}`) },
          organizer: { "@type": "SportsOrganization", name: nomFederation, url: absolu("/") },
          superEvent: { "@type": "SportsEvent", name: `${fiche.competition?.nom ?? m.competitionNom} ${fiche.competition?.saisonId ?? ""}`.trim() },
        }}
      />
      <section className="relative overflow-hidden bg-nuit text-white">
        <div aria-hidden className="absolute inset-0 bg-[radial-gradient(ellipse_50%_90%_at_50%_0%,rgba(240,104,34,0.35),transparent_70%)]" />
        <Conteneur className="relative py-10">
          <h1 className="sr-only">
            {joue
              ? `${m.domicile.nom} ${m.scoreDomicile} – ${m.scoreExterieur} ${m.exterieur.nom}`
              : `${m.domicile.nom} – ${m.exterieur.nom}`}
          </h1>
          <p className="text-center text-sm text-white/70">
            <Link href={`/championnats/${m.competitionId}`} className="font-semibold text-white hover:text-orange">
              {fiche.competition?.nom ?? m.competitionNom}
            </Link>{" "}
            · {fiche.competition?.saisonId} · {m.journee ? `Journée ${m.journee}` : (m.libelle ?? m.phaseLibelle)}
            {m.demo && <BadgeDemo className="ml-2" />}
          </p>
          <div className="mt-6 grid grid-cols-[1fr_auto_1fr] items-center gap-4">
            <EquipeEntete equipe={m.domicile} gagnant={joue && m.vainqueurId === m.domicile.id} />
            <div className="text-center">
              {joue ? (
                <p className="titre chiffres flex items-center gap-3 text-6xl font-extrabold italic md:text-8xl">
                  <span className={m.vainqueurId === m.domicile.id ? "" : "text-white/50"}>{m.scoreDomicile}</span>
                  <span className="text-3xl text-white/40">–</span>
                  <span className={m.vainqueurId === m.exterieur.id ? "" : "text-white/50"}>{m.scoreExterieur}</span>
                </p>
              ) : (
                <p className="titre text-4xl font-extrabold">{m.statut === "REPORTE" ? "Reporté" : heure(m.dateHeure)}</p>
              )}
              <p className="mt-1 text-sm text-white/70">
                {m.statut === "FORFAIT" ? "Victoire par forfait" : joue ? (m.prolongations ? `Final après ${m.prolongations} prolongation(s)` : "Final") : resultatEnAttente(m) ? "Résultat en attente de publication" : "À venir"}
              </p>
            </div>
            <EquipeEntete equipe={m.exterieur} gagnant={joue && m.vainqueurId === m.exterieur.id} />
          </div>
          <p className="mt-6 flex flex-wrap justify-center gap-x-4 text-sm text-white/70 first-letter:uppercase">
            <span className="first-letter:uppercase">{jourLong(m.dateHeure)}</span>
            {m.salle && (
              <span className="flex items-center gap-1">
                <MapPin className="size-4" aria-hidden /> {m.salle}
              </span>
            )}
          </p>
          {m.periodes.length > 0 && (
            <div className="mx-auto mt-6 w-fit overflow-hidden rounded-lg ring-1 ring-white/15">
              <table className="chiffres text-center text-sm">
                <thead className="bg-white/10 text-white/70">
                  <tr>
                    <th className="px-3 py-1.5 text-left font-semibold">Quart-temps</th>
                    {m.periodes.map((p) => (
                      <th key={p.numero} className="w-12 px-2 py-1.5 font-semibold">
                        {p.libelle.replace(/^Q/, "")}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {[
                    { e: m.domicile, v: m.periodes.map((p) => p.domicile) },
                    { e: m.exterieur, v: m.periodes.map((p) => p.exterieur) },
                  ].map(({ e, v }) => (
                    <tr key={e.id} className="border-t border-white/10">
                      <td className="px-3 py-1.5 text-left font-semibold">{nomEquipe(e)}</td>
                      {v.map((x, i) => (
                        <td key={i} className="px-2 py-1.5">
                          {x}
                        </td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteneur>
      </section>

      <Conteneur className="py-10">
        {joue && (
          <div className="mb-10">
            {m.feuille && erreurs.length === 0 && alertes.length === 0 && (
              <p className="flex items-center gap-2 rounded-xl bg-vert-doux px-4 py-3 text-vert">
                <CheckCircle2 className="size-5 shrink-0" aria-hidden />
                {detaillee(fiche)
                  ? "Feuille de match contrôlée : scores, minutes et tirs cohérents."
                  : "Feuille de match contrôlée : les points des joueurs donnent bien le score."}
              </p>
            )}
            {(erreurs.length > 0 || alertes.length > 0) && (
              <div className={`rounded-xl px-4 py-3 ${erreurs.length ? "bg-rouge-doux" : "bg-ambre-doux"}`}>
                <p className={`flex items-center gap-2 font-semibold ${erreurs.length ? "text-rouge" : "text-amber-800"}`}>
                  {erreurs.length ? <XCircle className="size-5" aria-hidden /> : <AlertTriangle className="size-5" aria-hidden />}
                  Contrôle automatique de la feuille de match
                </p>
                <ul className="mt-2 list-disc space-y-1 pl-10 text-sm">
                  {fiche.anomalies.map((a, i) => (
                    <li key={i}>
                      {a.message}
                      {a.equipe && ` (${nomEquipe(a.equipe)})`}
                    </li>
                  ))}
                </ul>
                {erreurs.length > 0 && !m.demo && (
                  <p className="mt-2 text-sm text-encre-douce">
                    Feuille reprise telle quelle du site actuel : dans le nouveau site, elle serait bloquée avant publication
                    jusqu&apos;à correction.
                  </p>
                )}
              </div>
            )}
            {!m.feuille && (
              <Vide>Seul le score est disponible pour ce match : pas de feuille de match détaillée.</Vide>
            )}
          </div>
        )}

        {detaillee(fiche) && fiche.domicile.totaux && fiche.exterieur.totaux && (
          <Comparaison
            domicile={fiche.domicile.totaux}
            exterieur={fiche.exterieur.totaux}
            noms={[nomEquipe(m.domicile), nomEquipe(m.exterieur)]}
          />
        )}

        {m.feuille && (
          <div className="mt-12 space-y-10">
            <FeuilleMatch feuille={fiche.domicile} />
            <FeuilleMatch feuille={fiche.exterieur} />
            {detaillee(fiche) && (
              <p className="text-sm text-encre-douce">* titulaire. Points et évaluation recalculés à partir des tirs.</p>
            )}
          </div>
        )}

        {fiche.confrontations.length > 0 && (
          <section className="mt-14">
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Confrontations</h2>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {fiche.confrontations.map((c) => (
                <CarteMatch key={c.id} match={c} avecCompetition />
              ))}
            </div>
          </section>
        )}
      </Conteneur>
    </>
  );
}

/** Feuille complète (sinon : seuls les points de chaque joueur). */
function detaillee(f: FicheMatch): boolean {
  return [...f.domicile.joueurs, ...f.exterieur.joueurs].some((l) => l.detaillee);
}

function EquipeEntete({ equipe, gagnant }: { equipe: FicheMatch["match"]["domicile"]; gagnant: boolean }) {
  return (
    <Link href={`/equipes/${equipe.slug}`} className="group flex flex-col items-center gap-3 text-center">
      <LogoEquipe equipe={equipe} taille={88} />
      <span className={`titre text-2xl font-bold italic group-hover:text-orange md:text-4xl ${gagnant ? "" : "text-white/75"}`}>
        {nomEquipe(equipe)}
      </span>
      {equipe.nomClub && equipe.nomClub !== equipe.nomCourt && (
        <span className="hidden text-sm text-white/60 md:block">{equipe.nomClub}</span>
      )}
    </Link>
  );
}

function Comparaison({ domicile, exterieur, noms }: { domicile: Totaux; exterieur: Totaux; noms: [string, string] }) {
  const lignes: { libelle: string; a: number; b: number; pct?: boolean; inverse?: boolean }[] = [
    { libelle: "Adresse aux tirs", a: domicile.pctTirs ?? 0, b: exterieur.pctTirs ?? 0, pct: true },
    { libelle: "Adresse à 3 points", a: domicile.pct3 ?? 0, b: exterieur.pct3 ?? 0, pct: true },
    { libelle: "Lancers francs", a: domicile.pctLf ?? 0, b: exterieur.pctLf ?? 0, pct: true },
    { libelle: "Rebonds", a: domicile.rebonds, b: exterieur.rebonds },
    { libelle: "Rebonds offensifs", a: domicile.rebondsOffensifs, b: exterieur.rebondsOffensifs },
    { libelle: "Passes décisives", a: domicile.passes, b: exterieur.passes },
    { libelle: "Interceptions", a: domicile.interceptions, b: exterieur.interceptions },
    { libelle: "Contres", a: domicile.contres, b: exterieur.contres },
    { libelle: "Balles perdues", a: domicile.ballesPerdues, b: exterieur.ballesPerdues, inverse: true },
    { libelle: "Évaluation", a: domicile.evaluation, b: exterieur.evaluation },
  ];
  return (
    <section className="rounded-2xl border border-ligne p-6">
      <div className="mb-4 flex justify-between">
        <span className="titre text-xl font-bold">{noms[0]}</span>
        <h2 className="titre text-xl font-bold italic text-encre-douce">Duel statistique</h2>
        <span className="titre text-xl font-bold">{noms[1]}</span>
      </div>
      <ul className="space-y-3">
        {lignes.map((l) => {
          const total = l.a + l.b || 1;
          const aMieux = l.inverse ? l.a < l.b : l.a > l.b;
          const bMieux = l.inverse ? l.b < l.a : l.b > l.a;
          const fmt = (v: number) => (l.pct ? `${v.toLocaleString("fr-FR", { maximumFractionDigits: 1 })} %` : v);
          return (
            <li key={l.libelle}>
              <div className="flex justify-between text-sm">
                <span className={`chiffres ${aMieux ? "font-bold" : "text-encre-douce"}`}>{fmt(l.a)}</span>
                <span className="text-encre-douce">{l.libelle}</span>
                <span className={`chiffres ${bMieux ? "font-bold" : "text-encre-douce"}`}>{fmt(l.b)}</span>
              </div>
              <div className="mt-1 flex h-2 gap-1">
                <div className="flex flex-1 justify-end overflow-hidden rounded-full bg-surface-douce">
                  <div className={`rounded-full ${aMieux ? "bg-orange" : "bg-ligne-forte"}`} style={{ width: `${(l.a / total) * 100}%` }} />
                </div>
                <div className="flex-1 overflow-hidden rounded-full bg-surface-douce">
                  <div className={`h-full rounded-full ${bMieux ? "bg-vert" : "bg-ligne-forte"}`} style={{ width: `${(l.b / total) * 100}%` }} />
                </div>
              </div>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
