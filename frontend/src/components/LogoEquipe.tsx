import Image from "next/image";
import type { EquipeRef } from "@/lib/types";

const teintes = ["#a8380c", "#006837", "#c33301", "#0f5132", "#b45309", "#14532d"];

/** Couleur de la pastille d'une équipe sans logo (stable d'une page à l'autre). */
export function teinteEquipe(equipe: EquipeRef) {
  return teintes[equipe.id % teintes.length];
}

/** Sigle affiché quand l'équipe n'a pas de logo : « Dabou BC » → « DB », « ASA » → « ASA ». */
export function sigleEquipe(equipe: EquipeRef) {
  const mots = (equipe.nomCourt ?? equipe.nom).split(/\s+/).filter(Boolean);
  const sigle = mots.length === 1 ? mots[0].slice(0, 3) : mots.map((m) => m[0]).join("").slice(0, 3);
  return sigle.toUpperCase();
}

/** Logo de l'équipe, ou ses initiales sur une pastille de couleur quand le club n'en a pas fourni. */
export function LogoEquipe({ equipe, taille = 36 }: { equipe?: EquipeRef; taille?: number }) {
  if (!equipe) {
    return <span className="inline-block shrink-0 rounded-full bg-ligne" style={{ width: taille, height: taille }} />;
  }
  if (equipe.logo) {
    return (
      <Image
        src={equipe.logo}
        alt=""
        width={taille}
        height={taille}
        unoptimized
        className="shrink-0 rounded-full bg-white object-contain ring-1 ring-ligne"
        style={{ width: taille, height: taille }}
      />
    );
  }
  const sigle = sigleEquipe(equipe);
  return (
    <span
      aria-hidden
      className="titre inline-flex shrink-0 items-center justify-center rounded-full font-bold text-white"
      style={{ width: taille, height: taille, background: teinteEquipe(equipe), fontSize: taille * 0.38 }}
    >
      {sigle}
    </span>
  );
}
