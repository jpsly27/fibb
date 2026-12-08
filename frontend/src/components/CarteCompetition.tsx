import Link from "next/link";
import { Trophy } from "lucide-react";
import type { ResumeCompetition } from "@/lib/types";
import { BadgeDemo } from "./BandeauDemo";
import { LogoEquipe } from "./LogoEquipe";
import { nomLigue } from "@/lib/format";

/** Carte d'une compétition : avancement de la saison et accès au classement. */
export function CarteCompetition({ resume }: { resume: ResumeCompetition }) {
  const c = resume.competition;
  const avancement = resume.matchsTotal ? Math.round((resume.matchsJoues / resume.matchsTotal) * 100) : 0;
  const dames = c.genre === "DAMES";
  return (
    <Link
      href={`/championnats/${c.id}`}
      className="revele group relative flex flex-col overflow-hidden rounded-xl border border-ligne bg-white p-5 transition hover:-translate-y-0.5 hover:border-orange hover:shadow-lg"
    >
      <span
        aria-hidden
        className={`absolute inset-y-0 left-0 w-1.5 ${dames ? "bg-orange" : "bg-vert"}`}
      />
      <div className="flex items-start justify-between gap-2">
        <div>
          <p className="titre text-3xl font-extrabold italic leading-none text-encre group-hover:text-orange-fonce">
            {nomLigue(c)}
          </p>
          <p className={`titre mt-1 text-lg font-semibold ${dames ? "text-orange-fonce" : "text-vert"}`}>
            {c.genreLibelle}
            {nomLigue(c) !== c.division && c.division !== "ESPOIRS" && (
              <span className="text-encre-douce"> · {c.division}</span>
            )}
          </p>
        </div>
        {c.demo && <BadgeDemo />}
      </div>
      <div className="mt-5 text-sm text-encre-douce">
        {resume.champion ? (
          <p className="flex items-center gap-2 font-semibold text-encre">
            <Trophy className="size-4 text-orange" aria-hidden />
            <LogoEquipe equipe={resume.champion} taille={20} />
            Champion : {resume.champion.nomCourt ?? resume.champion.nom}
          </p>
        ) : (
          <p>
            {resume.equipes} équipes · journée {resume.journeeCourante ?? "–"}
          </p>
        )}
        <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-surface-douce">
          <div className={`h-full rounded-full ${dames ? "bg-orange" : "bg-vert"}`} style={{ width: `${avancement}%` }} />
        </div>
        <p className="mt-1.5 text-xs">
          {resume.matchsJoues} / {resume.matchsTotal} matchs joués
        </p>
      </div>
    </Link>
  );
}
