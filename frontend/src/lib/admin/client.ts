// Appels du back-office depuis le navigateur, en même origine (/api/* est relayé vers Spring par next.config.ts).
// Session : cookie HttpOnly FIBB_SESSION. CSRF : le cookie XSRF-TOKEN est renvoyé dans l'en-tête X-XSRF-TOKEN.

export class ErreurAdmin extends Error {
  constructor(
    public readonly statut: number,
    public readonly code: string,
    message: string,
    public readonly details: Record<string, unknown> = {},
  ) {
    super(message);
  }

  /** Messages listés dans details[nom] (ex. « erreurs » d'une feuille non publiable). */
  liste(nom: string): string[] {
    const valeur = this.details[nom];
    return Array.isArray(valeur) ? valeur.filter((v): v is string => typeof v === "string") : [];
  }
}

type Methode = "GET" | "POST" | "PUT" | "DELETE";

function lireCookie(nom: string): string | undefined {
  return document.cookie
    .split("; ")
    .find((c) => c.startsWith(`${nom}=`))
    ?.slice(nom.length + 1);
}

async function jetonCsrf(): Promise<string> {
  let jeton = lireCookie("XSRF-TOKEN");
  if (!jeton) {
    await fetch("/api/v1/auth/csrf", { credentials: "same-origin", cache: "no-store" });
    jeton = lireCookie("XSRF-TOKEN");
  }
  return decodeURIComponent(jeton ?? "");
}

export function appel<T>(chemin: string, methode: Methode = "GET", corps?: unknown): Promise<T> {
  return executer<T>(chemin, methode, corps, true);
}

async function executer<T>(chemin: string, methode: Methode, corps: unknown, reessayer: boolean): Promise<T> {
  const enTetes: Record<string, string> = { Accept: "application/json" };
  if (corps !== undefined) enTetes["Content-Type"] = "application/json";
  if (methode !== "GET") enTetes["X-XSRF-TOKEN"] = await jetonCsrf();

  let reponse: Response;
  try {
    reponse = await fetch(`/api/v1${chemin}`, {
      method: methode,
      headers: enTetes,
      body: corps === undefined ? undefined : JSON.stringify(corps),
      credentials: "same-origin",
      cache: "no-store",
    });
  } catch {
    throw new ErreurAdmin(0, "RESEAU", "Connexion impossible. Vérifiez le réseau puis réessayez : la saisie reste sur la page.");
  }

  const texte = await reponse.text();
  let donnees: unknown = undefined;
  try {
    donnees = texte ? JSON.parse(texte) : undefined;
  } catch {
    // Réponse non JSON (API arrêtée derrière le relais de Next)
  }

  if (!reponse.ok) {
    const erreur = (donnees ?? {}) as { code?: string; message?: string; details?: Record<string, unknown> };
    // Jeton périmé (nouvelle session ouverte dans un autre onglet…) : on le renouvelle une fois.
    if (reponse.status === 403 && erreur.code === "JETON_CSRF_INVALIDE" && reessayer) {
      document.cookie = "XSRF-TOKEN=; Max-Age=0; path=/";
      return executer<T>(chemin, methode, corps, false);
    }
    throw new ErreurAdmin(
      reponse.status,
      erreur.code ?? "ERREUR",
      reponse.status === 401 && erreur.code === "NON_CONNECTE"
        ? "Votre session a expiré. Reconnectez-vous dans un autre onglet, puis réessayez : la saisie reste sur cette page."
        : (erreur.message ??
            (reponse.status >= 500
              ? "Le service ne répond pas pour le moment. Réessayez dans un instant."
              : "Une erreur est survenue.")),
      erreur.details ?? {},
    );
  }
  return donnees as T;
}

/**
 * Après une publication : les pages du site (mises en cache une minute) sont recalculées à la visite suivante.
 * Sans effet bloquant si l'appel échoue, le cache expire de lui-même.
 */
export async function revaliderSite(): Promise<void> {
  try {
    await fetch("/admin/revalidation", {
      method: "POST",
      headers: { "X-XSRF-TOKEN": await jetonCsrf() },
      credentials: "same-origin",
      cache: "no-store",
    });
  } catch {
    // le cache du site expire de toute façon en 60 s
  }
}
