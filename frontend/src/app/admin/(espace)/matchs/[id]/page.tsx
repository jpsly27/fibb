import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft, CalendarClock, CircleCheck, ExternalLink, History } from "lucide-react";
import { BadgeDemo } from "@/components/BandeauDemo";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Calendrier } from "@/components/admin/Calendrier";
import { EditeurFeuille } from "@/components/admin/EditeurFeuille";
import { apiAdmin, compteConnecte, versConnexion } from "@/lib/admin/serveur";
import type { FeuilleSaisie } from "@/lib/admin/types";
import { heure, jourCourt, jourLong, nomEquipe } from "@/lib/format";

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }) {
  return { title: `Feuille du match ${(await params).id}` };
}

export default async function PageFeuille({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ publie?: string }>;
}) {
  const { id } = await params;
  if (!/^\d{1,12}$/.test(id)) {
    notFound();
  }
  const [feuille, compte, { publie: vientDePublier }] = await Promise.all([
    apiAdmin<FeuilleSaisie>(`/matchs/${id}/feuille`),
    compteConnecte(),
    searchParams,
  ]);
  if (!compte) {
    return versConnexion();
  }
  const { match, competition } = feuille;
  const publie = match.statut === "TERMINE" || match.statut === "FORFAIT";
  const aVenir = feuille.anomalies.some((a) => a.code === "MATCH_A_VENIR");
  const reporte = match.statut === "REPORTE";
  const admin = compte.role === "ADMINISTRATEUR";
  const semaine = match.dateHeure ? `/admin?jour=${match.dateHeure.slice(0, 10)}` : "/admin";
  // Remonte l'éditeur (état neuf) quand le résultat, le calendrier ou le brouillon changent côté serveur.
  const version = [match.statut, match.dateHeure, feuille.source, feuille.brouillon?.majLe].join("|");

  return (
    <div className="mx-auto max-w-7xl px-4 pt-6 pb-16">
      <Link href={semaine} className="inline-flex items-center gap-1 text-sm font-semibold text-vert hover:text-orange-fonce">
        <ArrowLeft className="size-4" aria-hidden /> Semaine du match
      </Link>

      <header className="mt-3 overflow-hidden rounded-2xl bg-nuit text-white">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/10 px-5 py-3 text-sm text-white/70">
          <span className="flex items-center gap-2">
            <strong className="text-white">{competition.nom}</strong>
            {competition.demo && <BadgeDemo />}
            <span>· {match.journee ? `Journée ${match.journee}` : match.phaseLibelle}</span>
          </span>
          <span>
            {reporte && "Initialement prévu le "}
            {match.dateHeure ? `${jourLong(match.dateHeure)} · ${heure(match.dateHeure)}` : "Date à fixer"}
            {match.salle ? ` · ${match.salle}` : ""}
          </span>
        </div>
        <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-4 px-5 py-6">
          {[match.domicile, match.exterieur].map((e, i) => (
            <div key={e.id} className={`flex items-center gap-3 ${i === 0 ? "justify-end text-right" : "order-3"}`}>
              {i === 1 && <LogoEquipe equipe={e} taille={48} />}
              <span className="titre text-2xl font-extrabold italic sm:text-4xl" title={e.nom}>
                {nomEquipe(e)}
              </span>
              {i === 0 && <LogoEquipe equipe={e} taille={48} />}
            </div>
          ))}
          <div className="order-2 text-center">
            {publie ? (
              <span className="titre chiffres text-4xl font-extrabold sm:text-5xl">
                {match.scoreDomicile}–{match.scoreExterieur}
              </span>
            ) : (
              <span className="titre text-2xl font-bold text-white/50">VS</span>
            )}
            <span className="mt-1 block text-xs font-semibold tracking-wide text-orange uppercase">
              {publie ? (match.statut === "FORFAIT" ? "Forfait · publié" : "Publié") : reporte ? "Reporté" : aVenir ? "À venir" : feuille.source === "BROUILLON" ? "Brouillon" : "À saisir"}
            </span>
          </div>
        </div>
      </header>

      {vientDePublier && publie && (
        <div role="status" className="mt-6 flex flex-wrap items-center gap-x-6 gap-y-3 rounded-xl bg-vert px-5 py-4 text-white">
          <CircleCheck className="size-7 shrink-0" aria-hidden />
          <div className="min-w-0 flex-1">
            <p className="titre text-2xl font-bold italic">Résultat publié</p>
            <p className="text-sm text-white/85">
              Classement, statistiques, leaders et records de la {competition.nom} sont recalculés.
            </p>
          </div>
          <span className="flex flex-wrap gap-2 text-sm font-semibold">
            <Link href={`/matchs/${match.id}`} target="_blank" className="inline-flex items-center gap-1 rounded-full bg-white px-3 py-1.5 text-vert hover:bg-vert-doux">
              Fiche du match <ExternalLink className="size-3.5" aria-hidden />
            </Link>
            <Link href={`/championnats/${competition.id}`} target="_blank" className="inline-flex items-center gap-1 rounded-full bg-white px-3 py-1.5 text-vert hover:bg-vert-doux">
              Classement <ExternalLink className="size-3.5" aria-hidden />
            </Link>
            <Link href={semaine} className="inline-flex items-center gap-1 rounded-full px-3 py-1.5 ring-1 ring-white/60 hover:bg-white/10">
              Match suivant
            </Link>
          </span>
        </div>
      )}

      <div className="mt-6 space-y-6">
        {reporte || aVenir ? (
          <p className="flex items-start gap-3 rounded-xl bg-white px-5 py-4 ring-1 ring-ligne">
            <CalendarClock className="mt-0.5 size-5 shrink-0 text-orange-fonce" aria-hidden />
            <span>
              <strong className="block">
                {reporte ? "Match reporté." : `Ce match n'a pas encore eu lieu (${jourCourt(match.dateHeure)} à ${heure(match.dateHeure)}).`}
              </strong>
              <span className="text-sm text-encre-douce">
                {reporte
                  ? admin
                    ? "Fixez la nouvelle date ci-dessous : la saisie du résultat sera possible après la rencontre."
                    : "Le secrétariat doit le reprogrammer avant toute saisie."
                  : "La saisie du résultat s'ouvre après la rencontre."}
              </span>
            </span>
          </p>
        ) : (
          <EditeurFeuille key={version} feuille={feuille} role={compte.role} />
        )}

        {admin && !publie && <Calendrier key={version} match={match} />}

        {feuille.historique.length > 0 && (
          <section className="rounded-xl border border-ligne bg-white p-5">
            <h2 className="titre flex items-center gap-2 text-2xl font-bold italic">
              <History className="size-5 text-encre-douce" aria-hidden /> Historique du match
            </h2>
            <ol className="mt-3 space-y-2 text-sm">
              {feuille.historique.map((e) => (
                <li key={e.id} className="flex flex-wrap gap-x-3">
                  <time dateTime={e.quand} className="w-32 text-encre-douce">
                    {jourCourt(e.quand)} · {heure(e.quand)}
                  </time>
                  <span className="font-semibold">{e.actionLibelle}</span>
                  <span className="text-encre-douce">par {e.auteur}</span>
                </li>
              ))}
            </ol>
          </section>
        )}
      </div>
    </div>
  );
}
