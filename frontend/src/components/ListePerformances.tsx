import Link from "next/link";
import type { Performance } from "@/lib/types";
import { dateSimple, nombre, nomEquipe } from "@/lib/format";
import { Photo } from "./Photo";

/** Performances individuelles sur un match (meilleurs de la journée, records). */
export function ListePerformances({ performances, avecDate = false }: { performances: Performance[]; avecDate?: boolean }) {
  return (
    <ul className="divide-y divide-ligne rounded-xl border border-ligne bg-white">
      {performances.map((p, i) => (
        <li key={i} className="flex items-center gap-3 px-4 py-3">
          {p.joueur && <Photo src={p.joueur.photo} nom={p.joueur.nom} taille={40} />}
          <div className="min-w-0 flex-1">
            {p.joueur ? (
              <Link href={`/joueurs/${p.joueur.slug}`} className="block truncate font-semibold hover:text-orange-fonce">
                {p.joueur.nom}
              </Link>
            ) : (
              <span className="font-semibold">{nomEquipe(p.equipe)}</span>
            )}
            <p className="truncate text-xs text-encre-douce">
              {p.joueur && `${nomEquipe(p.equipe)} `}
              {p.adversaire && `contre ${nomEquipe(p.adversaire)}`}
              {avecDate && p.date ? ` · ${dateSimple(p.date)}` : ""}
            </p>
          </div>
          {p.matchId ? (
            <Link href={`/matchs/${p.matchId}`} className="text-right hover:text-orange-fonce">
              <Valeur p={p} />
            </Link>
          ) : (
            <Valeur p={p} />
          )}
        </li>
      ))}
    </ul>
  );
}

function Valeur({ p }: { p: Performance }) {
  return (
    <span className="block text-right">
      <span className="titre chiffres block text-2xl font-extrabold leading-none">
        {p.categorie.pourcentage ? nombre(p.valeur) : Math.round(p.valeur)}
      </span>
      <span className="text-xs text-encre-douce">{p.categorie.unite}</span>
    </span>
  );
}
