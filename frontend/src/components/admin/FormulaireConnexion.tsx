"use client";

import { useRouter } from "next/navigation";
import { useRef, useState, type FormEvent } from "react";
import { Eye, EyeOff, LogIn } from "lucide-react";
import { appel, ErreurAdmin } from "@/lib/admin/client";
import type { Compte } from "@/lib/admin/types";

export function FormulaireConnexion({ suite }: { suite: string }) {
  const router = useRouter();
  const [erreur, setErreur] = useState<string | null>(null);
  const [envoi, setEnvoi] = useState(false);
  const [visible, setVisible] = useState(false);
  const motDePasse = useRef<HTMLInputElement>(null);

  async function soumettre(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const champs = new FormData(e.currentTarget);
    setEnvoi(true);
    setErreur(null);
    try {
      await appel<Compte>("/auth/connexion", "POST", {
        email: String(champs.get("email") ?? "").trim(),
        motDePasse: String(champs.get("motDePasse") ?? ""),
      });
      // Le bouton reste désactivé pendant la navigation vers le tableau de bord.
      router.replace(suite);
      router.refresh();
    } catch (err) {
      setErreur(err instanceof ErreurAdmin ? err.message : "Connexion impossible. Réessayez.");
      setEnvoi(false);
      motDePasse.current?.select();
    }
  }

  return (
    <form onSubmit={soumettre} className="mt-6 space-y-4">
      <div>
        <label htmlFor="email" className="text-sm font-semibold">
          Adresse e-mail
        </label>
        <input
          id="email"
          name="email"
          type="email"
          required
          autoComplete="username"
          autoFocus
          maxLength={200}
          className="mt-1 w-full rounded-lg border border-ligne-forte px-3 py-2.5 outline-none focus:border-orange focus:ring-2 focus:ring-orange/30"
        />
      </div>
      <div>
        <label htmlFor="motDePasse" className="text-sm font-semibold">
          Mot de passe
        </label>
        <div className="relative mt-1">
          <input
            ref={motDePasse}
            id="motDePasse"
            name="motDePasse"
            type={visible ? "text" : "password"}
            required
            autoComplete="current-password"
            maxLength={200}
            className="w-full rounded-lg border border-ligne-forte py-2.5 pr-11 pl-3 outline-none focus:border-orange focus:ring-2 focus:ring-orange/30"
          />
          <button
            type="button"
            onClick={() => setVisible((v) => !v)}
            aria-label={visible ? "Masquer le mot de passe" : "Afficher le mot de passe"}
            aria-pressed={visible}
            className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-encre-douce hover:text-encre"
          >
            {visible ? <EyeOff className="size-4" aria-hidden /> : <Eye className="size-4" aria-hidden />}
          </button>
        </div>
      </div>
      <p role="alert" aria-live="assertive" className={erreur ? "rounded-lg bg-rouge-doux px-3 py-2 text-sm text-rouge" : "sr-only"}>
        {erreur}
      </p>
      <button
        type="submit"
        disabled={envoi}
        className="titre flex w-full items-center justify-center gap-2 rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white transition hover:bg-orange disabled:cursor-wait disabled:opacity-70"
      >
        <LogIn className="size-5" aria-hidden />
        {envoi ? "Connexion…" : "Se connecter"}
      </button>
    </form>
  );
}
