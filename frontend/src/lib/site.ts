// Adresse publique du site et mode démo, réglés par l'environnement au déploiement.

/** URL publique (liens absolus des cartes de partage, du sitemap et des données structurées). */
export const urlSite = (process.env.SITE_URL ?? "http://localhost:3002").replace(/\/$/, "");

/** Démo de refonte : pas d'indexation par les moteurs tant que SITE_DEMO ne vaut pas "false". */
export const estDemo = process.env.SITE_DEMO !== "false";

export const nomFederation = "Fédération Ivoirienne de Basket-Ball";

export function absolu(chemin: string) {
  return new URL(chemin, `${urlSite}/`).toString();
}

/** Base des cartes de partage : Next.js ne fusionne pas `openGraph` d'un layout à la page, chaque page la reprend. */
export const ogBase = {
  type: "website",
  siteName: `FIBB · ${nomFederation}`,
  locale: "fr_FR",
} as const;
