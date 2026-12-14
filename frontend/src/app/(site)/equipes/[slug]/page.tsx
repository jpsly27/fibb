import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { FicheEquipe } from "@/lib/types";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Photo } from "@/components/Photo";
import { CarteMatch } from "@/components/CarteMatch";
import { Forme } from "@/components/TableClassement";
import { BadgeDemo } from "@/components/BandeauDemo";
import { Conteneur, Vide } from "@/components/Section";
import { nombre, pct } from "@/lib/format";
import { JsonLd } from "@/components/JsonLd";
import { absolu, nomFederation, ogBase } from "@/lib/site";

type Props = { params: Promise<{ slug: string }>; searchParams: Promise<{ competition?: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const f = await api<FicheEquipe>(`/equipes/${slug}`);
  const nom = f.nomClub ?? f.equipe.nom;
  const c = f.competition;
  const l = f.classement;
  const description = [
    `${nom} (${f.genre === "DAMES" ? "Dames" : "Hommes"}) : effectif, résultats, calendrier et statistiques${c ? ` en ${c.nom} ${c.saisonId}` : ""}.`,
    l ? `${l.rang}${l.rang === 1 ? "er" : "e"} avec ${l.victoires} victoire${l.victoires > 1 ? "s" : ""} et ${l.defaites} défaite${l.defaites > 1 ? "s" : ""}.` : "",
  ].join(" ").trim();
  return { title: nom, description, alternates: { canonical: `/equipes/${f.equipe.slug}` }, openGraph: { ...ogBase, title: nom, description } };
}

export default async function PageEquipe({ params, searchParams }: Props) {
  const { slug } = await params;
  const { competition } = await searchParams;
  const f = await api<FicheEquipe>(`/equipes/${slug}${competition ? `?competition=${encodeURIComponent(competition)}` : ""}`);
  const c = f.competition;
  const joues = f.calendrier.filter((m) => m.statut === "TERMINE" || m.statut === "FORFAIT");
  const aVenir = f.calendrier.filter((m) => m.statut === "PROGRAMME");
  const statsParJoueur = new Map(f.statsJoueurs.map((s) => [s.joueur.id, s]));
  // Feuilles « points par joueur » (hors Ligue d'Or) : rebonds, passes, adresse et évaluation ne sont pas relevés.
  const detail = f.statsJoueurs.some((s) => s.totaux.matchsDetailles > 0);
  const effectif = [...f.effectif].sort(
    (a, b) => (statsParJoueur.get(b.joueur.id)?.moyennes.points ?? -1) - (statsParJoueur.get(a.joueur.id)?.moyennes.points ?? -1),
  );

  return (
    <>
      <JsonLd
        donnees={{
          "@type": "SportsTeam",
          name: f.nomClub ?? f.equipe.nom,
          sport: "Basketball",
          gender: f.genre === "DAMES" ? "Female" : "Male",
          url: absolu(`/equipes/${f.equipe.slug}`),
          ...(f.equipe.logo ? { logo: absolu(f.equipe.logo) } : {}),
          ...(f.equipe.ville ? { location: { "@type": "Place", name: f.equipe.ville, address: { "@type": "PostalAddress", addressCountry: "CI" } } } : {}),
          memberOf: { "@type": "SportsOrganization", name: nomFederation },
          athlete: f.effectif.slice(0, 20).map((e) => ({ "@type": "Person", name: e.joueur.nom, url: absolu(`/joueurs/${e.joueur.slug}`) })),
        }}
      />
      <section className="relative overflow-hidden bg-nuit text-white">
        <div aria-hidden className="absolute inset-0 bg-[radial-gradient(ellipse_60%_100%_at_100%_0%,rgba(240,104,34,0.4),transparent_60%)]" />
        <Conteneur className="relative flex flex-wrap items-center gap-8 py-12">
          <LogoEquipe equipe={f.equipe} taille={120} />
          <div className="min-w-0 flex-1">
            <p className="titre text-sm font-semibold tracking-wider text-orange">
              {f.genre === "DAMES" ? "Dames" : "Hommes"}
              {f.equipe.ville && ` · ${f.equipe.ville}`}
            </p>
            <h1 className="titre mt-1 text-5xl font-extrabold italic md:text-7xl">{f.nomClub ?? f.equipe.nom}</h1>
            <p className="mt-1 text-white/70">
              {f.equipe.nomCourt} {f.equipe.demo && <BadgeDemo className="ml-1" />}
            </p>
            {f.competitions.length > 1 && (
              <nav aria-label="Compétitions" className="mt-4 flex flex-wrap gap-2">
                {f.competitions.map((k) => (
                  <Link
                    key={k.id}
                    href={`?competition=${k.id}`}
                    className={`rounded-full px-3 py-1 text-sm ring-1 ${
                      k.id === c?.id ? "bg-orange font-semibold text-nuit ring-orange" : "text-white/75 ring-white/25 hover:text-white"
                    }`}
                  >
                    {k.nom} {k.saisonId}
                  </Link>
                ))}
              </nav>
            )}
          </div>
          {f.classement && (
            <div className="grid grid-cols-3 gap-6 rounded-2xl bg-white/5 p-5 ring-1 ring-white/10">
              <Bloc libelle="Classement" valeur={`${f.classement.rang}e`} />
              <Bloc libelle="Bilan" valeur={`${f.classement.victoires}-${f.classement.defaites}`} />
              <Bloc libelle="Points" valeur={f.classement.points} />
              <div className="col-span-3 flex items-center justify-between gap-3 text-sm text-white/70">
                Forme <Forme forme={f.classement.forme} />
              </div>
            </div>
          )}
        </Conteneur>
      </section>

      <Conteneur className="py-10">
        {c && (
          <p className="mb-8 text-encre-douce">
            <Link href={`/championnats/${c.id}`} className="font-semibold text-vert hover:text-orange-fonce">
              {c.nom} · saison {c.saisonId}
            </Link>
          </p>
        )}
        <div className="grid gap-12 xl:grid-cols-[1fr_360px]">
          <div className="min-w-0">
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Effectif</h2>
            {effectif.length === 0 ? (
              <Vide>Effectif non communiqué.</Vide>
            ) : (
              <div className="defile rounded-xl border border-ligne">
                <table className="table-stats text-sm">
                  <thead>
                    <tr>
                      <th className="gauche">#</th>
                      <th className="gauche">Joueur</th>
                      <th className="gauche">Poste</th>
                      <th>Taille</th>
                      <th>Âge</th>
                      <th>MJ</th>
                      <th className="tri" title="Points par match">
                        Pts
                      </th>
                      {detail ? (
                        <>
                          <th>Reb</th>
                          <th>Pd</th>
                          <th>%Tirs</th>
                          <th>Éval</th>
                        </>
                      ) : (
                        <th title="Points marqués sur la saison">Total</th>
                      )}
                    </tr>
                  </thead>
                  <tbody>
                    {effectif.map((j) => {
                      const s = statsParJoueur.get(j.joueur.id);
                      return (
                        <tr key={j.joueur.id}>
                          <td className="gauche chiffres font-bold">{j.numero ?? ""}</td>
                          <td className="gauche">
                            <Link href={`/joueurs/${j.joueur.slug}`} className="flex items-center gap-2.5 font-semibold hover:text-orange-fonce">
                              <Photo src={j.joueur.photo} nom={j.joueur.nom} taille={32} />
                              {j.joueur.nom}
                            </Link>
                          </td>
                          <td className="gauche text-encre-douce">{j.joueur.poste ?? ""}</td>
                          <td>{j.tailleCm ? `${j.tailleCm} cm` : ""}</td>
                          <td>{j.age ?? ""}</td>
                          <td>{s?.totaux.matchs ?? 0}</td>
                          <td className="tri">{s ? nombre(s.moyennes.points) : "–"}</td>
                          {detail ? (
                            <>
                              <td>{s ? nombre(s.moyennes.rebonds) : "–"}</td>
                              <td>{s ? nombre(s.moyennes.passes) : "–"}</td>
                              <td>{s ? pct(s.totaux.pctTirs) : "–"}</td>
                              <td>{s ? nombre(s.moyennes.evaluation) : "–"}</td>
                            </>
                          ) : (
                            <td>{s ? s.totaux.points : "–"}</td>
                          )}
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {joues.length > 0 && (
              <section className="mt-12">
                <h2 className="titre mb-4 text-3xl font-extrabold italic">Résultats</h2>
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                  {[...joues].reverse().map((m) => (
                    <CarteMatch key={m.id} match={m} />
                  ))}
                </div>
              </section>
            )}
          </div>

          <aside className="space-y-10">
            {f.stats && f.stats.feuilles > 0 && (
              <section>
                <h2 className="titre mb-4 text-2xl font-extrabold italic">Statistiques d&apos;équipe</h2>
                <dl className="grid grid-cols-2 gap-3">
                  <Stat libelle="Points marqués / match" valeur={nombre(f.stats.pointsParMatch)} />
                  <Stat libelle="Points encaissés / match" valeur={nombre(f.stats.pointsEncaissesParMatch)} />
                  {f.stats.attaque.matchsDetailles > 0 && (
                    <>
                      <Stat libelle="Rebonds / match" valeur={nombre(f.stats.moyennes.rebonds)} />
                      <Stat libelle="Passes / match" valeur={nombre(f.stats.moyennes.passes)} />
                      <Stat libelle="Adresse aux tirs" valeur={pct(f.stats.attaque.pctTirs)} />
                      <Stat libelle="Adresse à 3 points" valeur={pct(f.stats.attaque.pct3)} />
                    </>
                  )}
                </dl>
              </section>
            )}
            {aVenir.length > 0 && (
              <section>
                <h2 className="titre mb-4 text-2xl font-extrabold italic">Prochains matchs</h2>
                <div className="space-y-3">
                  {aVenir.slice(0, 4).map((m) => (
                    <CarteMatch key={m.id} match={m} />
                  ))}
                </div>
              </section>
            )}
            {f.staff.length > 0 && (
              <section>
                <h2 className="titre mb-4 text-2xl font-extrabold italic">Encadrement</h2>
                <ul className="divide-y divide-ligne rounded-xl border border-ligne">
                  {f.staff.map((s, i) => (
                    <li key={i} className="flex justify-between gap-3 px-4 py-2.5 text-sm">
                      <span className="font-semibold">{s.nom}</span>
                      <span className="text-right text-encre-douce">{s.fonction}</span>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </aside>
        </div>
      </Conteneur>
    </>
  );
}

function Bloc({ libelle, valeur }: { libelle: string; valeur: string | number }) {
  return (
    <div className="text-center">
      <p className="titre chiffres text-4xl font-extrabold normal-case">{valeur}</p>
      <p className="text-xs text-white/60">{libelle}</p>
    </div>
  );
}

function Stat({ libelle, valeur }: { libelle: string; valeur: string }) {
  return (
    <div className="rounded-xl bg-surface-douce p-3">
      <dd className="titre chiffres text-3xl font-extrabold">{valeur}</dd>
      <dt className="text-xs text-encre-douce">{libelle}</dt>
    </div>
  );
}
