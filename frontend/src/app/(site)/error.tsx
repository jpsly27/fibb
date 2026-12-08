"use client";

import Link from "next/link";
import { useEffect } from "react";
import { Conteneur } from "@/components/Section";

/** Erreur inattendue (API injoignable, réponse invalide) : on propose de réessayer plutôt qu'une page blanche. */
export default function Erreur({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <Conteneur className="py-24 text-center">
      <p className="titre text-8xl font-extrabold italic text-orange">Temps mort</p>
      <h1 className="titre mt-3 text-4xl font-extrabold italic">Les données sont momentanément indisponibles</h1>
      <p className="mx-auto mt-3 max-w-md text-encre-douce">
        Le serveur des résultats ne répond pas. Réessayez dans un instant.
        {error.digest && <span className="mt-2 block text-xs">Référence : {error.digest}</span>}
      </p>
      <div className="mt-8 flex flex-wrap justify-center gap-3">
        <button
          type="button"
          onClick={reset}
          className="titre rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white hover:bg-orange"
        >
          Réessayer
        </button>
        <Link href="/" className="titre rounded-full px-6 py-3 text-lg font-bold text-encre ring-1 ring-ligne-forte hover:bg-surface-douce">
          Retour à l&apos;accueil
        </Link>
      </div>
    </Conteneur>
  );
}
