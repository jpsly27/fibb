import type { EtatSaisie } from "@/lib/admin/types";
import type { CompetitionRef } from "@/lib/types";

const etats: Record<EtatSaisie, { libelle: string; classe: string }> = {
  A_SAISIR: { libelle: "À saisir", classe: "bg-orange-doux text-orange-fonce ring-orange/30" },
  BROUILLON: { libelle: "Brouillon", classe: "bg-ambre-doux text-amber-900 ring-amber-400/40" },
  PUBLIE: { libelle: "Publié", classe: "bg-vert-doux text-vert ring-vert/25" },
  A_VENIR: { libelle: "À venir", classe: "bg-white text-encre-douce ring-ligne-forte" },
  REPORTE: { libelle: "Reporté", classe: "bg-rouge-doux text-rouge ring-rouge/25" },
};

export function PastilleEtat({ etat }: { etat: EtatSaisie }) {
  const { libelle, classe } = etats[etat];
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-bold whitespace-nowrap ring-1 ${classe}`}>
      {libelle}
    </span>
  );
}

const divisions = ["N1", "N2", "N3", "N4", "ESPOIRS"];

/** Ordre du championnat : N1 → Espoirs, Hommes puis Dames. */
export function ordreCompetitions(a: CompetitionRef, b: CompetitionRef): number {
  const rang = (c: CompetitionRef) => {
    const i = divisions.indexOf(c.division);
    return (i < 0 ? divisions.length : i) * 2 + (c.genre === "HOMMES" ? 0 : 1);
  };
  return rang(a) - rang(b) || a.nom.localeCompare(b.nom, "fr");
}
