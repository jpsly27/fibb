import type { Metadata } from "next";
import type { ReactNode } from "react";
import Link from "next/link";
import { api } from "@/lib/api";
import type { VueCompetition } from "@/lib/types";
import { Onglets } from "@/components/Onglets";
import { BadgeDemo } from "@/components/BandeauDemo";
import { Conteneur } from "@/components/Section";
import { nomLigue } from "@/lib/format";

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const { id } = await params;
  const c = (await api<VueCompetition>(`/competitions/${id}`)).resume.competition;
  const nom = `${c.nom} ${c.saisonId}`;
  return {
    title: { default: nom, template: `%s · ${nom} · FIBB` },
    description: `${c.nom}, saison ${c.saisonId} : classement FIBA, calendrier et résultats, statistiques des joueurs et des équipes, leaders et records.`,
  };
}

export default async function LayoutCompetition({
  children,
  params,
}: {
  children: ReactNode;
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const vue = await api<VueCompetition>(`/competitions/${id}`);
  const { competition: c, matchsJoues, matchsTotal, journeeCourante, equipes } = vue.resume;
  const base = `/championnats/${id}`;
  const aDesPlayoffs = vue.journees.length === 0 || matchsTotal > vue.journees.reduce((n, j) => n + j.total, 0);
  const onglets = [
    { href: base, libelle: "Classement" },
    { href: `${base}/calendrier`, libelle: "Calendrier" },
    { href: `${base}/statistiques`, libelle: "Statistiques" },
    { href: `${base}/leaders`, libelle: "Leaders" },
    { href: `${base}/records`, libelle: "Records" },
    ...(aDesPlayoffs || c.qualifiesPlayoffs > 0 ? [{ href: `${base}/tableau`, libelle: "Phase finale" }] : []),
  ];
  return (
    <>
      <section className="relative overflow-hidden bg-nuit text-white">
        <div
          aria-hidden
          className={`absolute inset-0 ${
            c.genre === "DAMES"
              ? "bg-[radial-gradient(ellipse_60%_80%_at_90%_0%,rgba(240,104,34,0.45),transparent_60%)]"
              : "bg-[radial-gradient(ellipse_60%_80%_at_90%_0%,rgba(0,104,55,0.6),transparent_60%)]"
          }`}
        />
        <Conteneur className="relative pt-10">
          <p className="text-sm text-white/60">
            <Link href="/championnats" className="hover:text-white">
              Championnats
            </Link>{" "}
            / Saison {c.saisonId}
          </p>
          <div className="mt-2 flex flex-wrap items-end justify-between gap-4">
            <h1 className="titre text-6xl font-extrabold italic md:text-7xl">
              {nomLigue(c)}{" "}
              <span className={c.genre === "DAMES" ? "text-orange" : "text-[#3fbf7f]"}>{c.genreLibelle}</span>
            </h1>
            {c.demo && (
              <p className="flex items-center gap-2 text-sm text-white/70">
                <BadgeDemo /> {c.note ?? "Saison simulée pour la démonstration"}
              </p>
            )}
          </div>
          <dl className="mt-5 flex flex-wrap gap-x-8 gap-y-2 text-white/75">
            <Info libelle="Équipes" valeur={equipes} />
            <Info libelle="Journée" valeur={journeeCourante ?? "–"} />
            <Info libelle="Matchs joués" valeur={`${matchsJoues} / ${matchsTotal}`} />
            {c.qualifiesPlayoffs > 0 && <Info libelle="Qualifiés play-offs" valeur={c.qualifiesPlayoffs} />}
          </dl>
          <div className="mt-6">
            <Onglets onglets={onglets} />
          </div>
        </Conteneur>
      </section>
      <Conteneur className="py-10">{children}</Conteneur>
    </>
  );
}

function Info({ libelle, valeur }: { libelle: string; valeur: string | number }) {
  return (
    <div className="flex items-baseline gap-2">
      <dt className="text-sm">{libelle}</dt>
      <dd className="titre chiffres text-2xl font-bold text-white">{valeur}</dd>
    </div>
  );
}
