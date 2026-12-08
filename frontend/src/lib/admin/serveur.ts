// Lectures du back-office côté serveur (composants serveur) : le cookie de session du navigateur est relayé à
// l'API, rien n'est mis en cache. Sans session valide → page de connexion, avec retour à la page demandée.
import { cookies, headers } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { API, ErreurApi } from "@/lib/api";
import type { Compte } from "./types";

/** Posé par src/proxy.ts sur chaque requête /admin : adresse demandée, pour y revenir après la connexion. */
export const ENTETE_CHEMIN = "x-fibb-chemin";

async function lire(chemin: string): Promise<Response> {
  const jar = await cookies();
  return fetch(`${API}/api/v1${chemin}`, {
    cache: "no-store",
    headers: { accept: "application/json", cookie: jar.toString() },
  });
}

export async function versConnexion(): Promise<never> {
  const chemin = (await headers()).get(ENTETE_CHEMIN);
  redirect(chemin && chemin !== "/admin" ? `/admin/connexion?suite=${encodeURIComponent(chemin)}` : "/admin/connexion");
}

async function erreur(reponse: Response): Promise<ErreurApi> {
  const corps = await reponse.json().catch(() => ({}));
  return new ErreurApi(reponse.status, corps.code ?? "ERREUR", corps.message ?? `Erreur ${reponse.status}`);
}

/** Compte de la session, ou null si personne n'est connecté (ou si le compte a été désactivé). */
export async function compteConnecte(): Promise<Compte | null> {
  const reponse = await lire("/auth/moi");
  if (reponse.status === 401 || reponse.status === 403) return null;
  if (!reponse.ok) throw await erreur(reponse);
  return reponse.json() as Promise<Compte>;
}

export async function apiAdmin<T>(chemin: string): Promise<T> {
  const reponse = await lire(`/admin${chemin}`);
  if (reponse.status === 401) return versConnexion();
  if (reponse.status === 404 || reponse.status === 400) notFound();
  if (!reponse.ok) throw await erreur(reponse);
  return reponse.json() as Promise<T>;
}
