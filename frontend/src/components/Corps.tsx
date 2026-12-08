import type { Bloc } from "@/lib/types";

/** Corps d'un article ou d'une page : paragraphes, intertitres, listes, citations. */
export function Corps({ blocs }: { blocs: Bloc[] }) {
  const groupes: (Bloc | Bloc[])[] = [];
  for (const b of blocs) {
    const dernier = groupes[groupes.length - 1];
    if (b.type === "li") {
      if (Array.isArray(dernier)) dernier.push(b);
      else groupes.push([b]);
    } else {
      groupes.push(b);
    }
  }
  return (
    <div className="space-y-5 text-lg leading-relaxed text-encre/90">
      {groupes.map((g, i) =>
        Array.isArray(g) ? (
          <ul key={i} className="list-disc space-y-1.5 pl-6 marker:text-orange">
            {g.map((b, j) => (
              <li key={j}>{b.texte}</li>
            ))}
          </ul>
        ) : g.type === "h" ? (
          <h2 key={i} className="titre pt-4 text-3xl font-bold italic text-encre">
            {g.texte}
          </h2>
        ) : g.type === "quote" ? (
          <blockquote key={i} className="border-l-4 border-orange pl-5 text-xl italic text-encre">
            {g.texte}
          </blockquote>
        ) : g.type === "strong" ? (
          <p key={i} className="font-bold text-encre">
            {g.texte}
          </p>
        ) : (
          <p key={i}>{g.texte}</p>
        ),
      )}
    </div>
  );
}
