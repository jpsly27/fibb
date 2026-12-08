import Link from "next/link";
import type { Categorie, Leader } from "@/lib/types";
import { nombre, nomEquipe } from "@/lib/format";
import { LogoEquipe } from "./LogoEquipe";
import { Photo } from "./Photo";

/** Top d'une catégorie : le premier en grand, les suivants en liste. */
export function CarteLeaders({ categorie, leaders }: { categorie: Categorie; leaders: Leader[] }) {
  const [premier, ...autres] = leaders;
  if (!premier) return null;
  return (
    <div className="revele overflow-hidden rounded-xl border border-ligne bg-white">
      <div className="flex items-center gap-4 bg-[linear-gradient(135deg,var(--orange-doux),white)] p-4">
        <Photo src={premier.joueur.photo} nom={premier.joueur.nom} taille={64} />
        <div className="min-w-0 flex-1">
          <p className="titre text-sm font-semibold tracking-wide text-orange-fonce">{categorie.libelle}</p>
          <Link href={`/joueurs/${premier.joueur.slug}`} className="block truncate font-bold hover:text-orange-fonce">
            {premier.joueur.nom}
          </Link>
          <p className="flex items-center gap-1.5 text-xs text-encre-douce">
            <LogoEquipe equipe={premier.equipe} taille={16} />
            {nomEquipe(premier.equipe)}
          </p>
        </div>
        <p className="text-right">
          <span className="titre chiffres block text-4xl font-extrabold text-encre">{nombre(premier.valeur)}</span>
          <span className="text-xs text-encre-douce">{categorie.unite}{categorie.pourcentage ? "" : " / match"}</span>
        </p>
      </div>
      <ol className="divide-y divide-ligne text-sm">
        {autres.map((l) => (
          <li key={l.joueur.id} className="flex items-center gap-3 px-4 py-2">
            <span className="titre chiffres w-4 text-encre-douce">{l.rang}</span>
            <Link href={`/joueurs/${l.joueur.slug}`} className="min-w-0 flex-1 truncate hover:text-orange-fonce">
              {l.joueur.nom}
              <span className="ml-1.5 text-xs text-encre-douce">{nomEquipe(l.equipe)}</span>
            </Link>
            <span className="chiffres font-semibold">{nombre(l.valeur)}</span>
          </li>
        ))}
      </ol>
    </div>
  );
}
