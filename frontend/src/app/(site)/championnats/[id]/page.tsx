import type { Metadata } from "next";
import Link from "next/link";
import { api, apiOuNull } from "@/lib/api";
import type { Classement, VueCompetition, VueJournee } from "@/lib/types";
import { TableClassement } from "@/components/TableClassement";
import { CarteMatch } from "@/components/CarteMatch";
import { ListePerformances } from "@/components/ListePerformances";
import { TitreSection, Vide } from "@/components/Section";

// Même segment que le layout : son modèle de titre ne s'applique pas ici.
export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const { id } = await params;
  const c = (await api<VueCompetition>(`/competitions/${id}`)).resume.competition;
  return { title: `Classement ${c.nom} ${c.saisonId}` };
}

export default async function PageClassement({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const [classement, vue] = await Promise.all([
    api<Classement>(`/competitions/${id}/classement`),
    api<VueCompetition>(`/competitions/${id}`),
  ]);
  const numero = vue.resume.journeeCourante;
  const journee = numero ? await apiOuNull<VueJournee>(`/competitions/${id}/journees/${numero}`) : null;

  return (
    <div className="grid gap-12 xl:grid-cols-[1fr_340px]">
      <div className="min-w-0">
        {classement.groupes.length === 0 || classement.groupes.every((g) => g.lignes.length === 0) ? (
          <Vide>Le classement apparaîtra après la première journée.</Vide>
        ) : (
          classement.groupes.map((g) => (
            <section key={g.groupe} className="mb-10">
              {classement.groupes.length > 1 && <h2 className="titre mb-3 text-3xl font-bold italic">{g.groupe}</h2>}
              <TableClassement lignes={g.lignes} competitionId={id} />
            </section>
          ))
        )}
        <div className="mt-4 space-y-1.5 text-sm text-encre-douce">
          {classement.qualifies ? (
            <p className="flex items-center gap-2">
              <span className="inline-block size-3 rounded-sm bg-vert" /> Les {classement.qualifies} premiers sont qualifiés
              pour les play-offs.
            </p>
          ) : null}
          <p>
            Victoire 2 points, défaite 1 point, forfait 0. À égalité, départage aux confrontations directes (points, puis
            différence, puis points marqués), puis à la différence générale — règlement FIBA D.1.3.
          </p>
        </div>
      </div>

      {journee && (
        <aside>
          <TitreSection surtitre="Dernière journée" titre={`Journée ${journee.numero}`} />
          <div className="space-y-3">
            {journee.matchs.map((m) => (
              <CarteMatch key={m.id} match={m} />
            ))}
          </div>
          {journee.meilleurs.length > 0 && (
            <div className="mt-8">
              <h3 className="titre mb-3 text-2xl font-bold italic">Meilleures performances</h3>
              <ListePerformances performances={journee.meilleurs} />
            </div>
          )}
          <Link
            href={`/championnats/${id}/calendrier?journee=${journee.numero}`}
            className="mt-4 inline-block font-semibold text-vert hover:text-orange-fonce"
          >
            Tout le calendrier →
          </Link>
        </aside>
      )}
    </div>
  );
}
