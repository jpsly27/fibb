import Link from "next/link";
import { api } from "@/lib/api";
import type { Accueil } from "@/lib/types";
import { HeroPanier, type EnTete } from "@/components/accueil/HeroPanier";
import { BandeauScores } from "@/components/BandeauScores";
import { CarteMatch } from "@/components/CarteMatch";
import { TableClassement } from "@/components/TableClassement";
import { CarteLeaders } from "@/components/CarteLeaders";
import { CarteCompetition } from "@/components/CarteCompetition";
import { CarteActualite, CarteEvenement, CarteVideo } from "@/components/CartesContenus";
import { Conteneur, TitreSection, Vide } from "@/components/Section";
import { JsonLd } from "@/components/JsonLd";
import { absolu, nomFederation } from "@/lib/site";

export default async function PageAccueil() {
  const accueil = await api<Accueil>("/accueil");
  const saison = accueil.saison?.libelle.replace(/^Saison\s+/i, "") ?? "2026-2027";
  const categoriesAccueil = ["POINTS", "REBONDS", "PASSES", "EVALUATION"];
  const [aLaUne, ...autresActualites] = accueil.actualites;
  // Premier de la Ligue d'Or (Hommes, Dames) mis en avant et son meilleur marqueur.
  const enTete: EnTete[] = accueil.classements.flatMap((c) => {
    const premier = c.groupes[0]?.lignes[0];
    if (!premier || premier.joues === 0) return [];
    const points = accueil.leaders
      .find((l) => l.competition.id === c.competition.id)
      ?.categories.find((k) => k.categorie.code === "POINTS");
    const marqueur = points?.leaders[0];
    return [
      {
        competition: c.competition,
        equipe: premier.equipe,
        victoires: premier.victoires,
        defaites: premier.defaites,
        serie: premier.serie,
        marqueur: marqueur && points && { ...marqueur, unite: points.categorie.unite },
      },
    ];
  });

  return (
    <>
      <JsonLd
        donnees={{
          "@graph": [
            {
              "@type": "SportsOrganization",
              "@id": absolu("/#federation"),
              name: nomFederation,
              alternateName: "FIBB",
              sport: "Basketball",
              url: absolu("/"),
              logo: absolu("/logo-fibb.png"),
              email: "secretariat@fibb.basketball",
              telephone: "+225 05 05 80 37 51",
              address: { "@type": "PostalAddress", streetAddress: "Palais des sports de Treichville", addressLocality: "Abidjan", addressCountry: "CI" },
              memberOf: { "@type": "SportsOrganization", name: "FIBA Afrique" },
            },
            {
              "@type": "WebSite",
              name: `FIBB · ${nomFederation}`,
              url: absolu("/"),
              inLanguage: "fr",
              publisher: { "@id": absolu("/#federation") },
              potentialAction: {
                "@type": "SearchAction",
                target: { "@type": "EntryPoint", urlTemplate: `${absolu("/recherche")}?q={q}` },
                "query-input": "required name=q",
              },
            },
          ],
        }}
      />
      <HeroPanier
        saison={saison}
        chiffres={
          accueil.chiffres && {
            competitions: accueil.competitions.length,
            matchsJoues: accueil.chiffres.matchsJoues,
            pointsMarques: accueil.chiffres.pointsMarques,
          }
        }
        enTete={enTete}
      />
      <div id="saison" className="scroll-mt-16">
        <BandeauScores matchs={accueil.resultats} />
      </div>

      <Conteneur className="py-16">
        <div className="grid gap-12 lg:grid-cols-2">
          <section>
            <TitreSection surtitre="Cette semaine" titre="Derniers résultats" lien="/resultats" />
            {accueil.resultats.length ? (
              <div className="grid gap-3 sm:grid-cols-2">
                {accueil.resultats.slice(0, 6).map((m) => (
                  <CarteMatch key={m.id} match={m} avecCompetition />
                ))}
              </div>
            ) : (
              <Vide>Aucun résultat cette semaine.</Vide>
            )}
          </section>
          <section>
            <TitreSection surtitre="À l'affiche" titre="Prochains matchs" lien="/resultats" libelleLien="Calendrier" />
            {accueil.aVenir.length ? (
              <div className="grid gap-3 sm:grid-cols-2">
                {accueil.aVenir.slice(0, 6).map((m) => (
                  <CarteMatch key={m.id} match={m} avecCompetition />
                ))}
              </div>
            ) : (
              <Vide>Pas de match programmé pour le moment.</Vide>
            )}
          </section>
        </div>
      </Conteneur>

      {accueil.classements.length > 0 && (
        <section className="bg-surface-douce py-16">
          <Conteneur>
            <TitreSection surtitre="Ligue d'Or" titre="Classements" lien="/championnats" libelleLien="Tous les championnats" />
            <div className="grid gap-8 lg:grid-cols-2">
              {accueil.classements.map((c) => (
                // min-w-0 : sans lui, la colonne de la grille s'élargit au tableau et la page déborde sur téléphone.
                <div key={c.competition.id} className="min-w-0">
                  <div className="mb-3 flex items-baseline justify-between">
                    <h3 className="titre text-2xl font-bold italic">{c.competition.nom}</h3>
                    <Link href={`/championnats/${c.competition.id}`} className="text-sm font-semibold text-vert hover:text-orange-fonce">
                      Classement complet
                    </Link>
                  </div>
                  <TableClassement lignes={c.groupes[0]?.lignes ?? []} compact competitionId={c.competition.id} />
                </div>
              ))}
            </div>
            <p className="mt-4 flex items-center gap-2 text-sm text-encre-douce">
              <span className="inline-block size-3 rounded-sm bg-vert" /> Qualifiés pour les play-offs. Victoire 2 points,
              défaite 1 point, forfait 0 (règlement FIBA).
            </p>
          </Conteneur>
        </section>
      )}

      {accueil.leaders.length > 0 && (
        <Conteneur className="py-16">
          {accueil.leaders.map((l) => (
            <section key={l.competition.id} className="mb-12 last:mb-0">
              <TitreSection
                surtitre="Les meilleurs de la saison"
                titre={`Leaders ${l.competition.nom}`}
                lien={`/championnats/${l.competition.id}/leaders`}
              />
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                {l.categories
                  .filter((c) => categoriesAccueil.includes(c.categorie.code))
                  .map((c) => (
                    <CarteLeaders key={c.categorie.code} categorie={c.categorie} leaders={c.leaders.slice(0, 4)} />
                  ))}
              </div>
            </section>
          ))}
        </Conteneur>
      )}

      <section className="bg-nuit py-16 text-white">
        <Conteneur>
          <TitreSection surtitre={`Saison ${saison}`} titre="Les championnats" lien="/championnats" clair />
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
            {accueil.competitions.map((r) => (
              <CarteCompetition key={r.competition.id} resume={r} />
            ))}
          </div>
        </Conteneur>
      </section>

      {accueil.actualites.length > 0 && (
        <Conteneur className="py-16">
          <TitreSection surtitre="FIBB" titre="Actualités" lien="/actualites" />
          <div className="grid gap-8 lg:grid-cols-[1.3fr_1fr]">
            {aLaUne && <CarteActualite actualite={aLaUne} grande />}
            <div className="grid gap-6 sm:grid-cols-2">
              {autresActualites.slice(0, 4).map((a) => (
                <CarteActualite key={a.id} actualite={a} />
              ))}
            </div>
          </div>
        </Conteneur>
      )}

      {accueil.evenements.length > 0 && (
        <section className="bg-surface-douce py-16">
          <Conteneur>
            <TitreSection surtitre="BAL, international, 3x3" titre="Événements" lien="/evenements" />
            <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
              {accueil.evenements.slice(0, 3).map((e) => (
                <CarteEvenement key={e.id} evenement={e} />
              ))}
            </div>
          </Conteneur>
        </section>
      )}

      {accueil.videos.length > 0 && (
        <Conteneur className="py-16">
          <TitreSection surtitre="Vidéos" titre="FIBB TV" lien="/medias" />
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {accueil.videos.slice(0, 4).map((v) => (
              <CarteVideo key={v.id} video={v} />
            ))}
          </div>
        </Conteneur>
      )}
    </>
  );
}
