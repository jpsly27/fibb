import Link from "next/link";
import { CalendarClock, ChevronLeft, ChevronRight, CircleCheck, FilePen, Hourglass, ListChecks } from "lucide-react";
import { BadgeDemo } from "@/components/BandeauDemo";
import { LigneMatch } from "@/components/admin/LigneMatch";
import { ordreCompetitions } from "@/components/admin/Pastilles";
import { apiAdmin } from "@/lib/admin/serveur";
import type { LigneSemaine, Semaine } from "@/lib/admin/types";
import type { CompetitionRef } from "@/lib/types";

export const metadata = { title: "Semaine" };

const fmt = (iso: string, options: Intl.DateTimeFormatOptions) =>
  new Intl.DateTimeFormat("fr-FR", { ...options, timeZone: "UTC" }).format(new Date(`${iso}T00:00:00Z`));

/** « 30 novembre – 6 décembre 2026 » */
function periode(debut: string, fin: string): string {
  const memeMois = debut.slice(0, 7) === fin.slice(0, 7);
  return `${fmt(debut, memeMois ? { day: "numeric" } : { day: "numeric", month: "long" })} – ${fmt(fin, {
    day: "numeric",
    month: "long",
    year: "numeric",
  })}`;
}

export default async function PageSemaine({ searchParams }: { searchParams: Promise<{ jour?: string }> }) {
  const { jour } = await searchParams;
  const semaine = await apiAdmin<Semaine>(
    `/semaine${jour && /^\d{4}-\d{2}-\d{2}$/.test(jour) ? `?jour=${jour}` : ""}`,
  );
  const { matchs, enRetard } = semaine;
  const compte = (etat: LigneSemaine["etat"]) => matchs.filter((l) => l.etat === etat).length;
  const aSaisir = compte("A_SAISIR");
  const brouillons = compte("BROUILLON");
  const publies = compte("PUBLIE");
  const joues = aSaisir + brouillons + publies;
  const bloques = matchs.filter((l) => l.etat === "BROUILLON" && l.erreurs > 0).length;
  const avancement = joues === 0 ? 0 : Math.round((publies / joues) * 100);

  const competitions = [...semaine.competitions].sort(ordreCompetitions);
  const parCompetition = new Map<string, LigneSemaine[]>();
  for (const l of matchs) {
    parCompetition.set(l.match.competitionId, [...(parCompetition.get(l.match.competitionId) ?? []), l]);
  }
  const groupes = competitions
    .map((c): [CompetitionRef, LigneSemaine[]] => [c, parCompetition.get(c.id) ?? []])
    .filter(([, l]) => l.length > 0);

  return (
    <div className="mx-auto max-w-7xl px-4 pt-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="titre text-sm font-semibold tracking-wider text-orange-fonce">SAISIE DE LA SEMAINE</p>
          <h1 className="titre mt-1 text-4xl font-extrabold italic md:text-5xl">{periode(semaine.debut, semaine.fin)}</h1>
        </div>
        <nav aria-label="Changer de semaine" className="flex items-center gap-2">
          <Link
            href={`/admin?jour=${semaine.precedente}`}
            className="inline-flex items-center gap-1 rounded-full bg-white px-3 py-2 text-sm font-semibold ring-1 ring-ligne-forte hover:ring-orange"
          >
            <ChevronLeft className="size-4" aria-hidden /> Précédente
          </Link>
          {jour && (
            <Link href="/admin" className="rounded-full px-3 py-2 text-sm font-semibold text-vert hover:bg-white">
              Dernier week-end
            </Link>
          )}
          <Link
            href={`/admin?jour=${semaine.suivante}`}
            className="inline-flex items-center gap-1 rounded-full bg-white px-3 py-2 text-sm font-semibold ring-1 ring-ligne-forte hover:ring-orange"
          >
            Suivante <ChevronRight className="size-4" aria-hidden />
          </Link>
        </nav>
      </div>

      <div className="mt-6 grid grid-cols-2 gap-3 lg:grid-cols-4">
        <Tuile icone={FilePen} valeur={aSaisir} libelle="à saisir" accent={aSaisir > 0 ? "text-orange-fonce" : undefined} />
        <Tuile
          icone={ListChecks}
          valeur={brouillons}
          libelle={brouillons > 1 ? "brouillons" : "brouillon"}
          detail={bloques > 0 ? `${bloques} bloqué${bloques > 1 ? "s" : ""} par une erreur` : undefined}
          accent={brouillons > 0 ? "text-amber-800" : undefined}
        />
        <Tuile icone={CircleCheck} valeur={publies} libelle={`publié${publies > 1 ? "s" : ""} sur ${joues} joué${joues > 1 ? "s" : ""}`} accent="text-vert">
          <span className="mt-3 block h-1.5 overflow-hidden rounded-full bg-ligne" aria-hidden>
            <span className="block h-full rounded-full bg-vert" style={{ width: `${avancement}%` }} />
          </span>
        </Tuile>
        <Tuile
          icone={Hourglass}
          valeur={enRetard.length}
          libelle="en retard (semaines passées)"
          accent={enRetard.length > 0 ? "text-rouge" : undefined}
        />
      </div>

      {enRetard.length > 0 && (
        <section className="mt-8 overflow-hidden rounded-xl border border-rouge/30 bg-white">
          <h2 className="titre flex items-center gap-2 bg-rouge-doux px-4 py-2.5 text-xl font-bold text-rouge">
            <CalendarClock className="size-5" aria-hidden /> Résultats en retard
          </h2>
          <ul className="divide-y divide-ligne">
            {enRetard.map((l) => (
              <LigneMatch key={l.match.id} ligne={l} avecCompetition />
            ))}
          </ul>
        </section>
      )}

      <div className="mt-8 grid gap-8 lg:grid-cols-[1fr_18rem]">
        <div className="space-y-6">
          {groupes.length === 0 && (
            <p className="rounded-xl border border-dashed border-ligne-forte bg-white px-4 py-10 text-center text-encre-douce">
              Aucun match programmé cette semaine.
            </p>
          )}
          {groupes.map(([competition, lignes]) => {
            const faits = lignes.filter((l) => l.etat === "PUBLIE").length;
            return (
              <section key={competition.id} className="overflow-hidden rounded-xl border border-ligne bg-white">
                <h2 className="flex flex-wrap items-center justify-between gap-2 border-b border-ligne px-4 py-2.5">
                  <span className="titre flex items-center gap-2 text-2xl font-bold italic">
                    {competition.nom}
                    {competition.demo && <BadgeDemo />}
                  </span>
                  <span className="text-xs text-encre-douce">
                    {faits}/{lignes.length} publié{faits > 1 ? "s" : ""}
                  </span>
                </h2>
                <ul className="divide-y divide-ligne">
                  {lignes.map((l) => (
                    <LigneMatch key={l.match.id} ligne={l} />
                  ))}
                </ul>
              </section>
            );
          })}
        </div>

        <aside className="h-fit rounded-xl bg-nuit p-5 text-sm text-white/80 lg:sticky lg:top-20">
          <p className="titre text-xl font-bold italic text-white">Le lundi, en trois temps</p>
          <ol className="mt-3 space-y-3">
            <li>
              <strong className="text-orange">1. Saisir</strong> la feuille de match, ou le score seul si la feuille
              n&apos;est pas encore arrivée. Le brouillon reste invisible sur le site.
            </li>
            <li>
              <strong className="text-orange">2. Contrôler</strong> : total des points, quarts-temps, prolongations,
              joueurs de l&apos;effectif… Une erreur bloque la publication.
            </li>
            <li>
              <strong className="text-orange">3. Publier</strong> : classements, statistiques, leaders et records se
              recalculent aussitôt.
            </li>
          </ol>
          <p className="mt-4 border-t border-white/10 pt-3 text-xs text-white/60">
            Chaque action est tracée dans le journal. Corriger un résultat déjà publié, reporter ou reprogrammer un
            match est réservé au secrétariat.
          </p>
        </aside>
      </div>
    </div>
  );
}

function Tuile({
  icone: Icone,
  valeur,
  libelle,
  detail,
  accent = "text-encre",
  children,
}: {
  icone: typeof FilePen;
  valeur: number;
  libelle: string;
  detail?: string;
  accent?: string;
  children?: React.ReactNode;
}) {
  return (
    <div className="rounded-xl border border-ligne bg-white p-4">
      <Icone className={`size-5 ${accent}`} aria-hidden />
      <p className="mt-2 flex items-baseline gap-2">
        <span className={`titre chiffres text-4xl font-extrabold ${accent}`}>{valeur}</span>
        <span className="text-sm text-encre-douce">{libelle}</span>
      </p>
      {detail && <p className="mt-1 text-xs font-semibold text-rouge">{detail}</p>}
      {children}
    </div>
  );
}
