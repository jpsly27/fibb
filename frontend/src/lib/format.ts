// Mise en forme française. Les dates de l'API sont des heures locales d'Abidjan (UTC+0, sans heure d'été).
const fuseau = "UTC";

function date(iso: string): Date {
  return new Date(/[zZ]|[+-]\d\d:\d\d$/.test(iso) ? iso : iso.length === 10 ? `${iso}T00:00:00Z` : `${iso}Z`);
}

export function jourCourt(iso?: string): string {
  if (!iso) return "Date à fixer";
  return new Intl.DateTimeFormat("fr-FR", { weekday: "short", day: "numeric", month: "short", timeZone: fuseau })
    .format(date(iso))
    .replace(".", "");
}

export function jourLong(iso?: string): string {
  if (!iso) return "Date à fixer";
  return new Intl.DateTimeFormat("fr-FR", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
    timeZone: fuseau,
  }).format(date(iso));
}

export function dateSimple(iso?: string): string {
  if (!iso) return "";
  return new Intl.DateTimeFormat("fr-FR", { day: "numeric", month: "long", year: "numeric", timeZone: fuseau }).format(
    date(iso),
  );
}

export function heure(iso?: string): string {
  if (!iso) return "";
  return new Intl.DateTimeFormat("fr-FR", { hour: "2-digit", minute: "2-digit", timeZone: fuseau }).format(date(iso));
}

export function nombre(n?: number, decimales = 1): string {
  if (n === undefined || n === null || Number.isNaN(n)) return "–";
  return new Intl.NumberFormat("fr-FR", { minimumFractionDigits: decimales, maximumFractionDigits: decimales }).format(
    n,
  );
}

export function entier(n?: number): string {
  if (n === undefined || n === null) return "–";
  return new Intl.NumberFormat("fr-FR").format(n);
}

export function pct(n?: number): string {
  return n === undefined || n === null ? "–" : `${nombre(n)} %`;
}

export function signe(n?: number): string {
  if (n === undefined || n === null) return "–";
  return n > 0 ? `+${n}` : String(n);
}

export function tirs(reussis: number, tentes: number): string {
  return `${reussis}/${tentes}`;
}

/** Nom affiché d'une équipe dans une compétition : le sigle suffit (la compétition dit déjà Hommes/Dames). */
/**
 * Nom de la ligue sans le genre : « Ligue d'Or Hommes » → « Ligue d'Or » ; les saisons passées gardent leur
 * appellation d'origine (« N1 Hommes » → « N1 »).
 */
export function nomLigue(c: { nom: string; genreLibelle: string }): string {
  const suffixe = ` ${c.genreLibelle}`.toLowerCase();
  return c.nom.toLowerCase().endsWith(suffixe) ? c.nom.slice(0, -suffixe.length).trim() : c.nom;
}

export function nomEquipe(e?: { nomCourt?: string; nom: string }): string {
  return e ? (e.nomCourt ?? e.nom) : "À déterminer";
}

/**
 * Match joué (coup d'envoi passé depuis plus de deux heures) dont le résultat n'est pas encore publié : le site
 * l'annonce « en attente » plutôt que « à venir ».
 */
export function resultatEnAttente(m: { statut: string; dateHeure?: string }): boolean {
  return m.statut === "PROGRAMME" && !!m.dateHeure && date(m.dateHeure).getTime() + 2 * 3_600_000 < Date.now();
}

/** « Coach » (un nom) ou « Coachs » (« A et B ») : libellé neutre, l'encadrement des sélections est mixte. */
export function libelleCoach(entraineur: string): string {
  return entraineur.includes(" et ") ? "Coachs" : "Coach";
}
