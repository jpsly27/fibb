"use client";

import { useEffect } from "react";

export default function ErreurAdmin({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);
  return (
    <div className="mx-auto max-w-xl px-4 py-24 text-center">
      <p className="titre text-6xl font-extrabold italic text-orange">Temps mort</p>
      <h1 className="titre mt-3 text-3xl font-extrabold italic">Le serveur des résultats ne répond pas</h1>
      <p className="mt-3 text-encre-douce">
        Rien n&apos;a été perdu : les brouillons sont enregistrés côté serveur. Réessayez dans un instant.
        {error.digest && <span className="mt-2 block text-xs">Référence : {error.digest}</span>}
      </p>
      <button
        type="button"
        onClick={reset}
        className="titre mt-8 rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white hover:bg-orange"
      >
        Réessayer
      </button>
    </div>
  );
}
