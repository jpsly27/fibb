/** Données structurées schema.org (résultats enrichis des moteurs de recherche). */
export function JsonLd({ donnees }: { donnees: Record<string, unknown> }) {
  return (
    <script
      type="application/ld+json"
      // « < » échappé : un titre d'article ne peut pas fermer la balise script.
      dangerouslySetInnerHTML={{ __html: JSON.stringify({ "@context": "https://schema.org", ...donnees }).replace(/</g, "\\u003c") }}
    />
  );
}
