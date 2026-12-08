/** Rappel visible sur toutes les pages : ce site est une proposition, pas le site officiel. */
export function BandeauDemo() {
  return (
    <div className="bg-nuit text-white/85 text-xs sm:text-[13px]">
      <div className="mx-auto max-w-7xl px-4 py-1.5 flex flex-wrap items-center justify-center gap-x-3 gap-y-0.5 text-center">
        <span className="font-semibold text-white">Concept de refonte — démo</span>
        <span aria-hidden className="hidden sm:inline text-white/60">•</span>
        <span>
          Données du site actuel ; les éléments marqués <BadgeDemo /> sont des données de démonstration.
        </span>
      </div>
    </div>
  );
}

export function BadgeDemo({ className = "" }: { className?: string }) {
  return (
    <span
      title="Donnée de démonstration"
      className={`inline-flex items-center rounded-full bg-amber-300 px-1.5 py-px align-middle text-[10px] font-bold uppercase tracking-wide text-amber-950 ${className}`}
    >
      Démo
    </span>
  );
}
