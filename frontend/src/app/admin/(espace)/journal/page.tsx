import Link from "next/link";
import { apiAdmin } from "@/lib/admin/serveur";
import type { ActionJournal, EntreeJournal } from "@/lib/admin/types";
import { heure, jourCourt } from "@/lib/format";

export const metadata = { title: "Journal" };

const teintes: Record<ActionJournal, string> = {
  CONNEXION: "bg-surface-douce text-encre-douce",
  BROUILLON: "bg-ambre-doux text-amber-900",
  ABANDON: "bg-surface-douce text-encre-douce",
  PUBLICATION: "bg-vert-doux text-vert",
  CORRECTION: "bg-orange-doux text-orange-fonce",
  REPORT: "bg-rouge-doux text-rouge",
  PROGRAMMATION: "bg-sky-50 text-sky-800",
};

export default async function PageJournal() {
  const entrees = await apiAdmin<EntreeJournal[]>("/journal?limite=150");
  return (
    <div className="mx-auto max-w-5xl px-4 pt-8">
      <p className="titre text-sm font-semibold tracking-wider text-orange-fonce">TRAÇABILITÉ</p>
      <h1 className="titre mt-1 text-4xl font-extrabold italic md:text-5xl">Journal des modifications</h1>
      <p className="mt-2 max-w-2xl text-sm text-encre-douce">
        Qui a saisi, publié, corrigé ou reprogrammé quoi, et quand. Les 150 dernières actions.
      </p>
      <ol className="mt-6 divide-y divide-ligne overflow-hidden rounded-xl border border-ligne bg-white">
        {entrees.length === 0 && <li className="px-4 py-10 text-center text-encre-douce">Aucune action pour le moment.</li>}
        {entrees.map((e) => (
          <li key={e.id} className="grid gap-x-4 gap-y-1 px-4 py-3 sm:grid-cols-[9rem_8.5rem_1fr]">
            <time dateTime={e.quand} className="text-sm text-encre-douce">
              <span className="font-semibold text-encre">{jourCourt(e.quand)}</span> · {heure(e.quand)}
            </time>
            <span>
              <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-bold ${teintes[e.action]}`}>
                {e.actionLibelle}
              </span>
            </span>
            <span className="min-w-0 text-sm">
              {e.matchId ? (
                <Link href={`/admin/matchs/${e.matchId}`} className="font-semibold hover:text-orange-fonce hover:underline">
                  {e.resume}
                </Link>
              ) : (
                <span className="font-semibold">{e.resume}</span>
              )}
              <span className="block text-xs text-encre-douce">{e.auteur}</span>
            </span>
          </li>
        ))}
      </ol>
    </div>
  );
}
