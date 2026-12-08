"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { CalendarClock, CalendarX, Loader2 } from "lucide-react";
import { appel, ErreurAdmin, revaliderSite } from "@/lib/admin/client";
import type { Match } from "@/lib/types";

/** Report et reprogrammation d'un match pas encore joué (secrétariat uniquement, vérifié aussi par l'API). */
export function Calendrier({ match }: { match: Match }) {
  const router = useRouter();
  const [quand, setQuand] = useState(match.dateHeure?.slice(0, 16) ?? "");
  const [salle, setSalle] = useState(match.salle ?? "");
  const [envoi, setEnvoi] = useState<"report" | "programmation" | null>(null);
  const [erreur, setErreur] = useState<string | null>(null);
  const [confirmerReport, setConfirmerReport] = useState(false);

  async function executer(type: "report" | "programmation", requete: () => Promise<void>) {
    setEnvoi(type);
    setErreur(null);
    try {
      await requete();
      await revaliderSite();
      router.refresh();
    } catch (e) {
      setErreur(e instanceof ErreurAdmin ? e.message : "Une erreur est survenue.");
    } finally {
      setEnvoi(null);
      setConfirmerReport(false);
    }
  }

  function programmer(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    executer("programmation", () =>
      appel<void>(`/admin/matchs/${match.id}/programmation`, "PUT", {
        dateHeure: `${quand}:00`,
        salle: salle.trim() || undefined,
      }),
    );
  }

  return (
    <section className="rounded-xl border border-ligne bg-white p-5">
      <h2 className="titre flex items-center gap-2 text-2xl font-bold italic">
        <CalendarClock className="size-5 text-orange-fonce" aria-hidden /> Calendrier
      </h2>
      <p className="mt-1 text-sm text-encre-douce">
        Réservé au secrétariat. Le site public et les équipes voient la nouvelle date dès l&apos;enregistrement.
      </p>
      <form onSubmit={programmer} className="mt-4 flex flex-wrap items-end gap-3">
        <label className="text-sm font-semibold">
          Date et heure
          <input
            type="datetime-local"
            required
            value={quand}
            onChange={(e) => setQuand(e.target.value)}
            className="champ mt-1 block w-56 px-2 py-2 text-left"
          />
        </label>
        <label className="text-sm font-semibold">
          Salle
          <input
            value={salle}
            maxLength={120}
            onChange={(e) => setSalle(e.target.value)}
            placeholder="Palais des sports de Treichville"
            className="champ mt-1 block w-72 px-2 py-2 text-left"
          />
        </label>
        <button type="submit" disabled={envoi !== null || !quand} className="bouton-principal">
          {envoi === "programmation" && <Loader2 className="size-4 animate-spin" aria-hidden />}
          {match.statut === "REPORTE" ? "Reprogrammer" : "Enregistrer"}
        </button>
        {match.statut !== "REPORTE" &&
          (confirmerReport ? (
            <span className="flex items-center gap-2">
              <button type="button" onClick={() => setConfirmerReport(false)} className="bouton-secondaire">
                Annuler
              </button>
              <button
                type="button"
                onClick={() => executer("report", () => appel<void>(`/admin/matchs/${match.id}/report`, "POST"))}
                disabled={envoi !== null}
                className="bouton-principal bg-rouge enabled:hover:bg-rouge/90"
              >
                {envoi === "report" && <Loader2 className="size-4 animate-spin" aria-hidden />}
                Confirmer le report
              </button>
            </span>
          ) : (
            <button type="button" onClick={() => setConfirmerReport(true)} className="bouton-secondaire text-rouge">
              <CalendarX className="size-4" aria-hidden /> Reporter sans date
            </button>
          ))}
      </form>
      {erreur && (
        <p role="alert" className="mt-3 rounded-lg bg-rouge-doux px-3 py-2 text-sm text-rouge">
          {erreur}
        </p>
      )}
    </section>
  );
}
