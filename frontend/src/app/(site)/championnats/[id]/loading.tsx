import { SquelettesCartes } from "@/components/Squelette";

// L'en-tête du championnat et ses onglets (layout) restent affichés : seul le contenu de l'onglet attend.
export default function ChargementOnglet() {
  return (
    <div role="status" aria-label="Chargement">
      <SquelettesCartes />
    </div>
  );
}
