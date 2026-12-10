"use client";

import Image from "next/image";
import { useState, type ReactNode } from "react";

/** Nouveaux essais après un échec de chargement, avant d'afficher le visuel de repli. */
const ESSAIS = 2;

/**
 * Photo d'une carte (actualité, événement), en `fill`. Si le chargement échoue (connexion lente ou coupée en cours de
 * transfert), elle est redemandée un peu plus tard, puis remplacée par `repli` plutôt que de laisser un cadre vide.
 */
export function PhotoCarte({ src, sizes, className, repli }: { src: string; sizes: string; className?: string; repli: ReactNode }) {
  const [essai, setEssai] = useState(0);
  if (essai > ESSAIS) return repli;
  return (
    <Image
      // Nouvelle clé : nouvel élément <img>, donc nouvelle requête.
      key={essai}
      src={src}
      alt=""
      fill
      unoptimized
      sizes={sizes}
      className={className}
      onError={() => window.setTimeout(() => setEssai((e) => e + 1), 1500 * (essai + 1))}
    />
  );
}
