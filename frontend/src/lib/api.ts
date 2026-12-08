import { notFound } from "next/navigation";

// Appels serveur vers l'API Spring. Les données changent une fois par semaine (saisie des résultats) :
// une minute de cache suffit, l'ETag de l'API évite de retransférer ce qui n'a pas changé.
export const API = process.env.API_URL ?? "http://localhost:8086";

export class ErreurApi extends Error {
  constructor(
    public statut: number,
    public code: string,
    message: string,
  ) {
    super(message);
  }
}

export async function api<T>(chemin: string, options: { revalidate?: number } = {}): Promise<T> {
  const reponse = await fetch(`${API}/api/v1${chemin}`, {
    next: { revalidate: options.revalidate ?? 60 },
    headers: { accept: "application/json" },
  });
  // 404 : ressource inconnue ; 400 : identifiant ou paramètre invalide dans l'adresse (« /matchs/abc »).
  if (reponse.status === 404 || reponse.status === 400) {
    notFound();
  }
  if (!reponse.ok) {
    const corps = await reponse.json().catch(() => ({}));
    throw new ErreurApi(reponse.status, corps.code ?? "ERREUR", corps.message ?? `Erreur ${reponse.status}`);
  }
  return reponse.json() as Promise<T>;
}

/** Variante qui renvoie null au lieu d'une page 404 (blocs facultatifs d'une page). */
export async function apiOuNull<T>(chemin: string): Promise<T | null> {
  try {
    const reponse = await fetch(`${API}/api/v1${chemin}`, { next: { revalidate: 60 } });
    return reponse.ok ? ((await reponse.json()) as T) : null;
  } catch {
    return null;
  }
}
