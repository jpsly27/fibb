import { Conteneur } from "@/components/Section";

// Squelette affiché pendant le chargement d'un onglet de championnat (réseau mobile lent).
// Pas de loading.tsx à la racine : il ferait répondre 200 aux pages introuvables (streaming avant le notFound).

function Bloc({ className = "" }: { className?: string }) {
  return <div className={`animate-pulse rounded-lg bg-ligne/70 motion-reduce:animate-none ${className}`} />;
}

/** Contenu d'un onglet de championnat : l'en-tête et les onglets restent affichés au-dessus. */
export function SquelettesCartes() {
  return (
    <Conteneur className="py-10" aria-hidden>
      <Bloc className="h-8 w-56" />
      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }, (_, i) => (
          <Bloc key={i} className="h-28" />
        ))}
      </div>
      <div className="mt-8 space-y-2">
        {Array.from({ length: 6 }, (_, i) => (
          <Bloc key={i} className="h-10" />
        ))}
      </div>
    </Conteneur>
  );
}
