"use client";

import { useRouter } from "next/navigation";
import { useEffect, useMemo, useRef, useState, type KeyboardEvent } from "react";
import {
  AlertTriangle,
  Check,
  CircleCheck,
  CircleX,
  ClipboardList,
  Flag,
  ListOrdered,
  Loader2,
  Lock,
  Minus,
  Plus,
  Save,
  Send,
  Trash2,
  Trophy,
  type LucideIcon,
} from "lucide-react";
import { LogoEquipe } from "@/components/LogoEquipe";
import { appel, ErreurAdmin, revaliderSite } from "@/lib/admin/client";
import type { EquipeFeuille, FeuilleSaisie, LigneSaisie, ResultatSaisie, Role, Saisie } from "@/lib/admin/types";
import { heure, jourCourt, nomEquipe } from "@/lib/format";
import type { Anomalie } from "@/lib/types";

type Mode = "FEUILLE" | "POINTS" | "SCORE" | "FORFAIT";
type Champ = Exclude<keyof LigneSaisie, "equipeId" | "joueurId" | "titulaire" | "plusMoins" | "points">;

/** Colonnes de la feuille de match FIBA, dans l'ordre du papier. */
const colonnes: { cle: Champ; libelle: string; titre: string }[] = [
  { cle: "minutes", libelle: "MIN", titre: "Minutes jouées" },
  { cle: "tirs2Reussis", libelle: "2R", titre: "Tirs à 2 points réussis" },
  { cle: "tirs2Tentes", libelle: "2T", titre: "Tirs à 2 points tentés" },
  { cle: "tirs3Reussis", libelle: "3R", titre: "Tirs à 3 points réussis" },
  { cle: "tirs3Tentes", libelle: "3T", titre: "Tirs à 3 points tentés" },
  { cle: "lfReussis", libelle: "LFR", titre: "Lancers francs réussis" },
  { cle: "lfTentes", libelle: "LFT", titre: "Lancers francs tentés" },
  { cle: "rebondsOffensifs", libelle: "RO", titre: "Rebonds offensifs" },
  { cle: "rebondsDefensifs", libelle: "RD", titre: "Rebonds défensifs" },
  { cle: "passes", libelle: "PD", titre: "Passes décisives" },
  { cle: "interceptions", libelle: "INT", titre: "Interceptions" },
  { cle: "contres", libelle: "CT", titre: "Contres" },
  { cle: "ballesPerdues", libelle: "BP", titre: "Balles perdues" },
  { cle: "fautes", libelle: "F", titre: "Fautes commises" },
  { cle: "fautesProvoquees", libelle: "FP", titre: "Fautes provoquées" },
];

/** Paires réussis / tentés : un « réussis » supérieur au « tentés » est forcément une faute de frappe. */
const paires: [Champ, Champ][] = [
  ["tirs2Reussis", "tirs2Tentes"],
  ["tirs3Reussis", "tirs3Tentes"],
  ["lfReussis", "lfTentes"],
];

interface LigneForm {
  titulaire: boolean;
  valeurs: Partial<Record<Champ, string>>;
  /** Pas saisi ici (calculé par un logiciel de match), conservé tel quel. */
  plusMoins?: number;
}

interface PeriodeForm {
  numero: number;
  domicile: string;
  exterieur: string;
}

type Controle =
  | { etat: "attente" }
  | { etat: "encours"; precedent: Anomalie[] }
  | { etat: "pret"; anomalies: Anomalie[]; publiable: boolean }
  | { etat: "invalide"; message: string };

type Message = { genre: "erreur" | "succes"; texte: string; liste?: string[] };

const nombre = (v?: string) => (v === undefined || v === "" ? undefined : Number(v));
const texte = (n?: number) => (n === undefined || n === null ? "" : String(n));
const chiffres = (v: string) => v.replace(/\D/g, "").slice(0, 3);
const n0 = (v?: string) => nombre(v) ?? 0;

function remplie(l?: LigneForm): boolean {
  return !!l && (l.titulaire || colonnes.some((c) => (l.valeurs[c.cle] ?? "") !== ""));
}

function points(l?: LigneForm): number {
  if (!l) return 0;
  return 2 * n0(l.valeurs.tirs2Reussis) + 3 * n0(l.valeurs.tirs3Reussis) + n0(l.valeurs.lfReussis);
}

const types: Record<Mode, { valeur: Mode; libelle: string; icone: LucideIcon }> = {
  FEUILLE: { valeur: "FEUILLE", libelle: "Feuille complète", icone: ClipboardList },
  POINTS: { valeur: "POINTS", libelle: "Points par joueur", icone: ListOrdered },
  SCORE: { valeur: "SCORE", libelle: "Score seul", icone: Trophy },
  FORFAIT: { valeur: "FORFAIT", libelle: "Forfait", icone: Flag },
};

/** La feuille attendue dans le championnat en premier : complète en Ligue d'Or, points par joueur ailleurs. */
function typesDeSaisie(feuillesDetaillees: boolean) {
  const ordre: Mode[] = feuillesDetaillees ? ["FEUILLE", "POINTS", "SCORE", "FORFAIT"] : ["POINTS", "FEUILLE", "SCORE", "FORFAIT"];
  return ordre.map((m) => types[m]);
}

function libellePeriode(numero: number): string {
  return numero <= 4 ? `Q${numero}` : `P${numero - 4}`;
}

/**
 * Type de saisie à l'ouverture : celui de la saisie reprise, sinon celui du championnat (feuille complète en Ligue
 * d'Or, points par joueur ailleurs).
 */
function modeInitial(f: FeuilleSaisie): Mode {
  if (f.saisie.statut === "FORFAIT") return "FORFAIT";
  if (f.source !== "NOUVELLE" && f.saisie.lignes.length === 0) return "SCORE";
  if (f.saisie.lignes.length > 0) return f.saisie.lignes.some((l) => l.points != null) ? "POINTS" : "FEUILLE";
  return f.competition.feuillesDetaillees ? "FEUILLE" : "POINTS";
}

function pointsInitiaux(f: FeuilleSaisie): Record<number, string> {
  return Object.fromEntries(f.saisie.lignes.filter((l) => l.points != null).map((l) => [l.joueurId, texte(l.points)]));
}

function periodesInitiales(f: FeuilleSaisie): PeriodeForm[] {
  const res = f.saisie.periodes.map((p) => ({
    numero: p.numero,
    domicile: texte(p.domicile),
    exterieur: texte(p.exterieur),
  }));
  for (let n = 1; n <= 4; n++) {
    if (!res.some((p) => p.numero === n)) res.push({ numero: n, domicile: "", exterieur: "" });
  }
  return res.sort((a, b) => a.numero - b.numero);
}

function lignesInitiales(f: FeuilleSaisie): Record<number, LigneForm> {
  const res: Record<number, LigneForm> = {};
  for (const l of f.saisie.lignes) {
    res[l.joueurId] = {
      titulaire: !!l.titulaire,
      plusMoins: l.plusMoins,
      valeurs: Object.fromEntries(colonnes.map((c) => [c.cle, texte(l[c.cle])])),
    };
  }
  return res;
}

function messageErreur(e: unknown): Message {
  if (e instanceof ErreurAdmin) {
    return { genre: "erreur", texte: e.message, liste: e.liste("erreurs") };
  }
  return { genre: "erreur", texte: "Une erreur est survenue. Réessayez." };
}

export function EditeurFeuille({ feuille, role }: { feuille: FeuilleSaisie; role: Role }) {
  const router = useRouter();
  const { match, domicile, exterieur } = feuille;
  const publie = match.statut === "TERMINE" || match.statut === "FORFAIT";
  const lectureSeule = publie && role !== "ADMINISTRATEUR";

  const [mode, setMode] = useState<Mode>(() => modeInitial(feuille));
  const [scoreDom, setScoreDom] = useState(texte(feuille.saisie.scoreDomicile));
  const [scoreExt, setScoreExt] = useState(texte(feuille.saisie.scoreExterieur));
  const [forfait, setForfait] = useState<number | undefined>(feuille.saisie.forfaitEquipeId);
  const [periodes, setPeriodes] = useState<PeriodeForm[]>(() => periodesInitiales(feuille));
  const [lignes, setLignes] = useState<Record<number, LigneForm>>(() => lignesInitiales(feuille));
  // Feuille « points par joueur » : points marqués par joueur, vide = pas entré en jeu.
  const [pointsJoueurs, setPointsJoueurs] = useState<Record<number, string>>(() => pointsInitiaux(feuille));

  const [modifie, setModifie] = useState(false);
  const [controle, setControle] = useState<Controle>(() =>
    feuille.source === "NOUVELLE" ? { etat: "attente" } : { etat: "pret", anomalies: feuille.anomalies, publiable: !feuille.anomalies.some((a) => a.gravite === "ERREUR") },
  );
  const [action, setAction] = useState<"brouillon" | "publication" | "abandon" | null>(null);
  const [confirmation, setConfirmation] = useState<"publier" | "abandonner" | null>(null);
  const [message, setMessage] = useState<Message | null>(null);
  const [brouillonEnregistre, setBrouillonEnregistre] = useState<string | null>(null);

  const saisie: Saisie = useMemo(() => {
    if (mode === "FORFAIT") {
      return { statut: "FORFAIT", forfaitEquipeId: forfait, periodes: [], lignes: [] };
    }
    const saisies = periodes
      .filter((p) => p.domicile !== "" || p.exterieur !== "")
      .map((p) => ({ numero: p.numero, domicile: nombre(p.domicile), exterieur: nombre(p.exterieur) }));
    const lignesSaisies: LigneSaisie[] =
      mode === "POINTS"
        ? [domicile, exterieur].flatMap((eq) =>
            eq.effectif
              .filter((j) => (pointsJoueurs[j.joueur.id] ?? "") !== "")
              .map((j) => ({ equipeId: eq.equipe.id, joueurId: j.joueur.id, points: n0(pointsJoueurs[j.joueur.id]) })),
          )
        : mode !== "FEUILLE"
        ? []
        : [domicile, exterieur].flatMap((eq) =>
            eq.effectif
              .filter((j) => remplie(lignes[j.joueur.id]))
              .map((j) => {
                const l = lignes[j.joueur.id];
                return {
                  equipeId: eq.equipe.id,
                  joueurId: j.joueur.id,
                  titulaire: l.titulaire,
                  plusMoins: l.plusMoins,
                  ...Object.fromEntries(colonnes.map((c) => [c.cle, n0(l.valeurs[c.cle])])),
                };
              }),
          );
    return {
      statut: "TERMINE",
      scoreDomicile: nombre(scoreDom),
      scoreExterieur: nombre(scoreExt),
      periodes: saisies,
      lignes: lignesSaisies,
    };
  }, [mode, forfait, periodes, lignes, pointsJoueurs, scoreDom, scoreExt, domicile, exterieur]);

  // Contrôle en direct : 600 ms après la dernière frappe, la saisie part au serveur (mêmes règles qu'à la publication).
  const derniereSaisie = useRef(saisie);
  const minuteur = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const sequence = useRef(0);
  useEffect(() => {
    derniereSaisie.current = saisie;
  }, [saisie]);
  useEffect(() => () => clearTimeout(minuteur.current), []);

  // Quitter la page avec une saisie non enregistrée : le navigateur demande confirmation.
  useEffect(() => {
    if (!modifie) return;
    const avertir = (e: BeforeUnloadEvent) => e.preventDefault();
    window.addEventListener("beforeunload", avertir);
    return () => window.removeEventListener("beforeunload", avertir);
  }, [modifie]);

  async function controler() {
    const n = ++sequence.current;
    try {
      const r = await appel<ResultatSaisie>(`/admin/matchs/${match.id}/controle`, "POST", derniereSaisie.current);
      if (n === sequence.current) setControle({ etat: "pret", anomalies: r.anomalies, publiable: r.publiable });
    } catch (e) {
      if (n === sequence.current) setControle({ etat: "invalide", message: messageErreur(e).texte });
    }
  }

  function aChange() {
    setModifie(true);
    setMessage(null);
    setConfirmation(null);
    setControle((c) => ({
      etat: "encours",
      precedent: c.etat === "pret" ? c.anomalies : c.etat === "encours" ? c.precedent : [],
    }));
    clearTimeout(minuteur.current);
    minuteur.current = setTimeout(controler, 600);
  }

  function changerValeur(joueurId: number, cle: Champ, valeur: string) {
    setLignes((ls) => {
      const l = ls[joueurId] ?? { titulaire: false, valeurs: {} };
      return { ...ls, [joueurId]: { ...l, valeurs: { ...l.valeurs, [cle]: chiffres(valeur) } } };
    });
    aChange();
  }

  function changerPoints(joueurId: number, valeur: string) {
    setPointsJoueurs((ps) => ({ ...ps, [joueurId]: chiffres(valeur) }));
    aChange();
  }

  function changerTitulaire(joueurId: number, titulaire: boolean) {
    setLignes((ls) => ({ ...ls, [joueurId]: { ...(ls[joueurId] ?? { valeurs: {} }), titulaire } }));
    aChange();
  }

  function changerPeriode(numero: number, cote: "domicile" | "exterieur", valeur: string) {
    setPeriodes((ps) => ps.map((p) => (p.numero === numero ? { ...p, [cote]: chiffres(valeur) } : p)));
    aChange();
  }

  function ajouterProlongation() {
    setPeriodes((ps) => [...ps, { numero: ps.length + 1, domicile: "", exterieur: "" }]);
    aChange();
  }

  function retirerProlongation() {
    setPeriodes((ps) => (ps.length > 4 ? ps.slice(0, -1) : ps));
    aChange();
  }

  async function enregistrer() {
    clearTimeout(minuteur.current);
    sequence.current++;
    setAction("brouillon");
    setMessage(null);
    try {
      const r = await appel<ResultatSaisie>(`/admin/matchs/${match.id}/brouillon`, "PUT", saisie);
      setControle({ etat: "pret", anomalies: r.anomalies, publiable: r.publiable });
      setModifie(false);
      setBrouillonEnregistre(heure(new Date().toISOString()));
    } catch (e) {
      setMessage(messageErreur(e));
    } finally {
      setAction(null);
    }
  }

  async function publier() {
    clearTimeout(minuteur.current);
    sequence.current++;
    setAction("publication");
    setConfirmation(null);
    setMessage(null);
    try {
      await appel<ResultatSaisie>(`/admin/matchs/${match.id}/publication`, "POST", saisie);
      setModifie(false);
      await revaliderSite();
      router.replace(`/admin/matchs/${match.id}?publie=1`);
    } catch (e) {
      setMessage(messageErreur(e));
      setAction(null);
    }
  }

  async function abandonner() {
    setAction("abandon");
    setConfirmation(null);
    try {
      await appel<void>(`/admin/matchs/${match.id}/brouillon`, "DELETE");
      setModifie(false);
      router.refresh();
    } catch (e) {
      setMessage(messageErreur(e));
      setAction(null);
    }
  }

  const anomalies = controle.etat === "pret" ? controle.anomalies : controle.etat === "encours" ? controle.precedent : [];
  const erreurs = anomalies.filter((a) => a.gravite === "ERREUR");
  const alertes = anomalies.filter((a) => a.gravite === "ALERTE");
  const joueursSignales = new Map(anomalies.filter((a) => a.joueur).map((a) => [a.joueur!.id, a.gravite]));
  const aBrouillon = feuille.source === "BROUILLON" || brouillonEnregistre !== null;
  // Rien de neuf depuis l'ouverture (feuille vierge ou résultat publié intact) : ni brouillon vide, ni correction à blanc.
  const inchange = !modifie && !aBrouillon;
  const publiable =
    controle.etat === "pret" && controle.publiable && action === null && !(inchange && feuille.source === "PUBLIEE");
  const sommes = {
    domicile: periodes.reduce((s, p) => s + n0(p.domicile), 0),
    exterieur: periodes.reduce((s, p) => s + n0(p.exterieur), 0),
  };
  const periodesCompletes = periodes.every((p) => p.domicile !== "" && p.exterieur !== "");
  const forfaitEquipe = [domicile.equipe, exterieur.equipe].find((e) => e.id === forfait);

  return (
    <div>
      {lectureSeule && (
        <p className="mb-6 flex items-center gap-2 rounded-xl bg-white px-4 py-3 text-sm ring-1 ring-ligne">
          <Lock className="size-4 shrink-0 text-encre-douce" aria-hidden />
          Résultat publié. Seul le secrétariat de la fédération peut le corriger ; la feuille est affichée en lecture.
        </p>
      )}
      {publie && !lectureSeule && (
        <p className="mb-6 flex items-center gap-2 rounded-xl bg-orange-doux px-4 py-3 text-sm text-orange-fonce ring-1 ring-orange/25">
          <AlertTriangle className="size-4 shrink-0" aria-hidden />
          Correction d&apos;un résultat déjà publié : la nouvelle version remplacera l&apos;ancienne sur le site et la
          correction sera tracée au journal.
        </p>
      )}

      <fieldset disabled={lectureSeule} className="min-w-0 space-y-6">
        <legend className="sr-only">Résultat du match</legend>

        {/* Type de saisie */}
        <div role="radiogroup" aria-label="Type de saisie" className="inline-flex flex-wrap gap-1 rounded-full bg-white p-1 ring-1 ring-ligne">
          {typesDeSaisie(feuille.competition.feuillesDetaillees).map(({ valeur, libelle, icone: Icone }) => (
            <button
              key={valeur}
              type="button"
              role="radio"
              aria-checked={mode === valeur}
              onClick={() => {
                setMode(valeur);
                aChange();
              }}
              className={`titre inline-flex items-center gap-1.5 rounded-full px-4 py-1.5 text-base font-bold transition disabled:cursor-not-allowed ${
                mode === valeur ? "bg-nuit text-white" : "text-encre-douce hover:bg-surface-douce hover:text-encre"
              }`}
            >
              <Icone className="size-4" aria-hidden />
              {libelle}
            </button>
          ))}
        </div>

        {mode === "FORFAIT" ? (
          <section className="rounded-xl border border-ligne bg-white p-5">
            <h2 className="titre text-2xl font-bold italic">Quelle équipe a déclaré forfait ?</h2>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {[domicile.equipe, exterieur.equipe].map((e) => (
                <button
                  key={e.id}
                  type="button"
                  aria-pressed={forfait === e.id}
                  onClick={() => {
                    setForfait(e.id);
                    aChange();
                  }}
                  className={`flex items-center gap-3 rounded-xl px-4 py-3 text-left ring-2 transition ${
                    forfait === e.id ? "bg-rouge-doux ring-rouge" : "ring-ligne hover:ring-ligne-forte"
                  }`}
                >
                  <LogoEquipe equipe={e} taille={36} />
                  <span className="font-semibold">{e.nom}</span>
                  {forfait === e.id && <Flag className="ml-auto size-5 text-rouge" aria-hidden />}
                </button>
              ))}
            </div>
            <p className="mt-4 text-sm text-encre-douce">
              {forfaitEquipe
                ? `Résultat officiel : 20-0 pour ${nomEquipe([domicile.equipe, exterieur.equipe].find((e) => e.id !== forfait))}. `
                : "Le résultat officiel est 20-0 pour l'adversaire. "}
              Aucune feuille de match n&apos;est publiée.
            </p>
          </section>
        ) : (
          <section className="overflow-hidden rounded-xl border border-ligne bg-white">
            <h2 className="titre border-b border-ligne px-5 py-3 text-2xl font-bold italic">Score et quarts-temps</h2>
            <div className="overflow-x-auto px-5 py-4">
              <table className="w-full min-w-[36rem] border-separate border-spacing-y-1.5 text-sm">
                <thead>
                  <tr className="text-xs text-encre-douce">
                    <th className="text-left font-semibold">Équipe</th>
                    {periodes.map((p) => (
                      <th key={p.numero} className="w-14 font-semibold">
                        {libellePeriode(p.numero)}
                      </th>
                    ))}
                    <th className="w-20 font-semibold">Somme</th>
                    <th className="w-24 font-semibold text-encre">Score final</th>
                  </tr>
                </thead>
                <tbody>
                  {(
                    [
                      { cote: "domicile", equipe: domicile.equipe, score: scoreDom, setScore: setScoreDom },
                      { cote: "exterieur", equipe: exterieur.equipe, score: scoreExt, setScore: setScoreExt },
                    ] as const
                  ).map(({ cote, equipe, score, setScore }) => {
                    const somme = sommes[cote];
                    const ecart = periodesCompletes && score !== "" && somme !== Number(score);
                    return (
                      <tr key={cote}>
                        <th scope="row" className="pr-3 text-left">
                          <span className="flex items-center gap-2 font-semibold">
                            <LogoEquipe equipe={equipe} taille={26} />
                            <span className="truncate">{nomEquipe(equipe)}</span>
                          </span>
                        </th>
                        {periodes.map((p) => (
                          <td key={p.numero} className="text-center">
                            <input
                              inputMode="numeric"
                              aria-label={`${nomEquipe(equipe)}, ${libellePeriode(p.numero)}`}
                              value={p[cote]}
                              onChange={(e) => changerPeriode(p.numero, cote, e.target.value)}
                              onFocus={(e) => e.currentTarget.select()}
                              className="champ w-12"
                            />
                          </td>
                        ))}
                        <td className={`chiffres text-center font-semibold ${ecart ? "text-rouge" : "text-encre-douce"}`}>
                          {periodes.some((p) => p[cote] !== "") ? somme : "–"}
                        </td>
                        <td className="text-center">
                          <input
                            inputMode="numeric"
                            aria-label={`Score final de ${nomEquipe(equipe)}`}
                            value={score}
                            onChange={(e) => {
                              setScore(chiffres(e.target.value));
                              aChange();
                            }}
                            onFocus={(e) => e.currentTarget.select()}
                            className="champ titre w-20 py-1.5 text-2xl font-bold"
                          />
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              <div className={`mt-2 flex flex-wrap items-center gap-2 text-sm ${lectureSeule ? "hidden" : ""}`}>
                <button type="button" onClick={ajouterProlongation} className="bouton-discret">
                  <Plus className="size-4" aria-hidden /> Prolongation
                </button>
                {periodes.length > 4 && (
                  <button type="button" onClick={retirerProlongation} className="bouton-discret">
                    <Minus className="size-4" aria-hidden /> Retirer la dernière
                  </button>
                )}
                <span className="text-xs text-encre-douce">
                  Les quarts-temps sont facultatifs ; s&apos;ils sont saisis, leur somme doit donner le score final.
                </span>
              </div>
            </div>
          </section>
        )}

        {mode === "SCORE" && (
          <p className="rounded-xl bg-white px-4 py-3 text-sm text-encre-douce ring-1 ring-ligne">
            Le score suffit pour mettre le classement à jour. Les statistiques individuelles du match s&apos;ajouteront
            quand la feuille de match sera saisie.
          </p>
        )}

        {/* Contrôles */}
        <section id="controles" aria-live="polite" className="scroll-mt-24 rounded-xl border border-ligne bg-white p-5">
          <h2 className="titre flex flex-wrap items-center gap-2 text-2xl font-bold italic">
            Contrôles automatiques
            <EtatControle controle={controle} erreurs={erreurs.length} alertes={alertes.length} />
          </h2>
          {controle.etat === "attente" && (
            <p className="mt-2 text-sm text-encre-douce">
              Chaque modification est vérifiée aussitôt : total des points, quarts-temps, prolongations, joueurs de
              l&apos;effectif, tirs réussis et tentés…
            </p>
          )}
          {controle.etat === "invalide" && (
            <p className="mt-3 flex gap-2 rounded-lg bg-rouge-doux px-3 py-2 text-sm text-rouge">
              <CircleX className="mt-0.5 size-4 shrink-0" aria-hidden /> {controle.message}
            </p>
          )}
          {anomalies.length > 0 && (
            <ul className={`mt-3 space-y-1.5 text-sm transition ${controle.etat === "encours" ? "opacity-60" : ""}`}>
              {[...erreurs, ...alertes].map((a, i) => (
                <li
                  key={`${a.code}-${a.joueur?.id ?? a.equipe?.id ?? ""}-${i}`}
                  className={`flex gap-2 rounded-lg px-3 py-2 ${a.gravite === "ERREUR" ? "bg-rouge-doux text-rouge" : "bg-ambre-doux text-amber-900"}`}
                >
                  {a.gravite === "ERREUR" ? (
                    <CircleX className="mt-0.5 size-4 shrink-0" aria-hidden />
                  ) : (
                    <AlertTriangle className="mt-0.5 size-4 shrink-0" aria-hidden />
                  )}
                  <span>
                    {a.message}
                    {a.joueur && (
                      <a href={`#joueur-${a.joueur.id}`} className="ml-1 font-semibold underline">
                        Voir la ligne
                      </a>
                    )}
                  </span>
                </li>
              ))}
            </ul>
          )}
          {controle.etat === "pret" && anomalies.length === 0 && (
            <p className="mt-2 flex items-center gap-2 text-sm font-semibold text-vert">
              <CircleCheck className="size-4" aria-hidden /> Feuille cohérente, prête à être publiée.
            </p>
          )}
        </section>

        {mode === "POINTS" && (
          <div className="grid gap-6 lg:grid-cols-2">
            {[
              { feuilleEquipe: domicile, score: scoreDom },
              { feuilleEquipe: exterieur, score: scoreExt },
            ].map(({ feuilleEquipe, score }) => (
              <TablePoints
                key={feuilleEquipe.equipe.id}
                feuilleEquipe={feuilleEquipe}
                score={score}
                points={pointsJoueurs}
                signales={joueursSignales}
                onPoints={changerPoints}
              />
            ))}
          </div>
        )}

        {mode === "FEUILLE" &&
          [
            { feuilleEquipe: domicile, score: scoreDom },
            { feuilleEquipe: exterieur, score: scoreExt },
          ].map(({ feuilleEquipe, score }) => (
            <TableEquipe
              key={feuilleEquipe.equipe.id}
              feuilleEquipe={feuilleEquipe}
              score={score}
              lignes={lignes}
              signales={joueursSignales}
              onValeur={changerValeur}
              onTitulaire={changerTitulaire}
            />
          ))}
      </fieldset>

      {!lectureSeule && (
        <div className="fixed inset-x-0 bottom-0 z-30 border-t border-ligne bg-white/95 shadow-[0_-8px_24px_rgb(0_0_0/0.08)] backdrop-blur">
          <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-3 px-4 py-3">
            <div className="min-w-0 flex-1 text-sm">
              {message ? (
                <div className={message.genre === "erreur" ? "text-rouge" : "text-vert"} role="alert">
                  <p className="font-semibold">{message.texte}</p>
                  {message.liste && message.liste.length > 0 && (
                    <ul className="list-inside list-disc text-xs">
                      {message.liste.map((m) => (
                        <li key={m}>{m}</li>
                      ))}
                    </ul>
                  )}
                </div>
              ) : confirmation === "publier" ? (
                <p className="font-semibold">
                  Publier {nomEquipe(domicile.equipe)}{" "}
                  {mode === "FORFAIT" ? "– forfait –" : `${scoreDom || "?"}-${scoreExt || "?"}`} {nomEquipe(exterieur.equipe)} ?
                  <span className="block text-xs font-normal text-encre-douce">
                    Le résultat apparaît sur le site ; classements et statistiques sont recalculés.
                  </span>
                </p>
              ) : confirmation === "abandonner" ? (
                <p className="font-semibold">
                  Supprimer le brouillon ?
                  <span className="block text-xs font-normal text-encre-douce">
                    {publie ? "Le résultat publié reste inchangé." : "Le match redevient « à saisir »."}
                  </span>
                </p>
              ) : (
                <p className="text-encre-douce">
                  {modifie
                    ? "Modifications non enregistrées."
                    : brouillonEnregistre
                      ? `Brouillon enregistré à ${brouillonEnregistre}. Invisible sur le site tant qu'il n'est pas publié.`
                      : feuille.brouillon
                        ? `Brouillon de ${feuille.brouillon.auteur}, ${jourCourt(feuille.brouillon.majLe)} ${heure(feuille.brouillon.majLe)}.`
                        : publie
                          ? "Résultat publié."
                          : "Rien n'est visible sur le site avant la publication."}
                </p>
              )}
            </div>

            {confirmation ? (
              <>
                <button type="button" onClick={() => setConfirmation(null)} className="bouton-secondaire">
                  Annuler
                </button>
                {confirmation === "publier" ? (
                  <button type="button" onClick={publier} className="bouton-principal bg-vert hover:bg-vert-fonce">
                    <Send className="size-4" aria-hidden /> Confirmer la publication
                  </button>
                ) : (
                  <button type="button" onClick={abandonner} className="bouton-principal bg-rouge hover:bg-rouge/90">
                    <Trash2 className="size-4" aria-hidden /> Supprimer le brouillon
                  </button>
                )}
              </>
            ) : (
              <>
                {aBrouillon && (
                  <button
                    type="button"
                    onClick={() => setConfirmation("abandonner")}
                    disabled={action !== null}
                    className="bouton-secondaire text-rouge"
                  >
                    {action === "abandon" ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Trash2 className="size-4" aria-hidden />}
                    <span className="hidden sm:inline">Abandonner</span>
                  </button>
                )}
                <button type="button" onClick={enregistrer} disabled={action !== null || inchange} className="bouton-secondaire">
                  {action === "brouillon" ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Save className="size-4" aria-hidden />}
                  Enregistrer le brouillon
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmation("publier")}
                  disabled={!publiable}
                  title={
                    publiable
                      ? undefined
                      : inchange
                        ? "Modifiez la feuille pour publier."
                        : "Corrigez les erreurs signalées pour publier."
                  }
                  className="bouton-principal"
                >
                  {action === "publication" ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Send className="size-4" aria-hidden />}
                  {publie ? "Publier la correction" : "Publier"}
                </button>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

function EtatControle({ controle, erreurs, alertes }: { controle: Controle; erreurs: number; alertes: number }) {
  if (controle.etat === "attente") return null;
  if (controle.etat === "encours") {
    return (
      <span className="inline-flex items-center gap-1 font-sans text-xs font-semibold not-italic text-encre-douce">
        <Loader2 className="size-3.5 animate-spin" aria-hidden /> vérification…
      </span>
    );
  }
  if (controle.etat === "invalide") {
    return <span className="rounded-full bg-rouge-doux px-2.5 py-0.5 font-sans text-xs font-bold not-italic text-rouge">Saisie invalide</span>;
  }
  return (
    <span className="flex gap-1.5 font-sans text-xs font-bold not-italic">
      {erreurs > 0 ? (
        <span className="rounded-full bg-rouge-doux px-2.5 py-0.5 text-rouge">
          {erreurs} erreur{erreurs > 1 ? "s" : ""} · publication bloquée
        </span>
      ) : (
        <span className="inline-flex items-center gap-1 rounded-full bg-vert-doux px-2.5 py-0.5 text-vert">
          <Check className="size-3.5" aria-hidden /> Publiable
        </span>
      )}
      {alertes > 0 && (
        <span className="rounded-full bg-ambre-doux px-2.5 py-0.5 text-amber-900">
          {alertes} alerte{alertes > 1 ? "s" : ""}
        </span>
      )}
    </span>
  );
}

/** Flèches haut/bas et Entrée : même colonne, joueur précédent ou suivant (saisie au clavier depuis la feuille papier). */
function naviguer(e: KeyboardEvent<HTMLInputElement>) {
  const sens = e.key === "ArrowDown" || e.key === "Enter" ? 1 : e.key === "ArrowUp" ? -1 : 0;
  if (sens === 0) return;
  const { equipe, ligne, colonne } = e.currentTarget.dataset;
  const cible = document.querySelector<HTMLInputElement>(
    `input[data-equipe="${equipe}"][data-ligne="${Number(ligne) + sens}"][data-colonne="${colonne}"]`,
  );
  if (cible) {
    e.preventDefault();
    cible.focus();
  }
}

function TableEquipe({
  feuilleEquipe,
  score,
  lignes,
  signales,
  onValeur,
  onTitulaire,
}: {
  feuilleEquipe: EquipeFeuille;
  score: string;
  lignes: Record<number, LigneForm>;
  signales: Map<number, Anomalie["gravite"]>;
  onValeur: (joueurId: number, cle: Champ, valeur: string) => void;
  onTitulaire: (joueurId: number, titulaire: boolean) => void;
}) {
  const { equipe, effectif } = feuilleEquipe;
  const joues = effectif.filter((j) => remplie(lignes[j.joueur.id]));
  const total = (cle: Champ) => joues.reduce((s, j) => s + n0(lignes[j.joueur.id].valeurs[cle]), 0);
  const totalPoints = joues.reduce((s, j) => s + points(lignes[j.joueur.id]), 0);
  const titulaires = joues.filter((j) => lignes[j.joueur.id].titulaire).length;
  const accord = score !== "" && joues.length > 0 ? totalPoints === Number(score) : null;

  return (
    <section className="overflow-hidden rounded-xl border border-ligne bg-white">
      <h2 className="flex flex-wrap items-center gap-x-4 gap-y-1 border-b border-ligne px-5 py-3">
        <span className="flex items-center gap-2.5">
          <LogoEquipe equipe={equipe} taille={32} />
          <span className="titre text-2xl font-bold italic">{equipe.nom}</span>
        </span>
        <span className="ml-auto flex flex-wrap items-center gap-3 text-sm">
          <span className="text-encre-douce">
            {joues.length} joueur{joues.length > 1 ? "s" : ""} · {titulaires} titulaire{titulaires > 1 ? "s" : ""}
          </span>
          {accord !== null && (
            <span
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold ${
                accord ? "bg-vert-doux text-vert" : "bg-rouge-doux text-rouge"
              }`}
            >
              {accord ? <Check className="size-3.5" aria-hidden /> : <CircleX className="size-3.5" aria-hidden />}
              {totalPoints} pts {accord ? "= score" : `≠ score (${score})`}
            </span>
          )}
        </span>
      </h2>
      <div className="overflow-x-auto">
        <table className="w-full min-w-[68rem] text-sm">
          <caption className="sr-only">Statistiques individuelles de {equipe.nom}</caption>
          <thead>
            <tr className="border-b border-ligne text-xs text-encre-douce">
              <th scope="col" className="sticky left-0 z-10 w-10 bg-white py-2 pl-4 text-left font-semibold">
                N°
              </th>
              <th scope="col" className="sticky left-10 z-10 min-w-44 bg-white py-2 pl-2 text-left font-semibold">
                Joueur
              </th>
              <th scope="col" className="px-1 font-semibold">
                <abbr title="Cinq de départ">5D</abbr>
              </th>
              {colonnes.map((c) => (
                <th key={c.cle} scope="col" className="px-0.5 font-semibold">
                  <abbr title={c.titre} className="no-underline">
                    {c.libelle}
                  </abbr>
                </th>
              ))}
              <th scope="col" className="px-2 font-bold text-encre">
                PTS
              </th>
              <th scope="col" className="pr-4 pl-1 font-semibold">
                <abbr title="Rebonds (offensifs + défensifs)">REB</abbr>
              </th>
            </tr>
          </thead>
          <tbody>
            {effectif.map((j, indice) => {
              const l = lignes[j.joueur.id];
              const actif = remplie(l);
              const signal = signales.get(j.joueur.id);
              const incoherent = new Set(
                paires
                  .filter(([r, t]) => l && l.valeurs[r] && l.valeurs[t] !== undefined && n0(l.valeurs[r]) > n0(l.valeurs[t]))
                  .flat(),
              );
              // Fond opaque : les colonnes N° et Joueur restent figées pendant le défilement horizontal.
              const fond = signal === "ERREUR" ? "bg-rouge-doux" : signal === "ALERTE" ? "bg-ambre-doux" : "bg-white";
              return (
                <tr
                  key={j.joueur.id}
                  id={`joueur-${j.joueur.id}`}
                  className={`scroll-mt-28 border-b border-ligne/70 ${fond} ${actif ? "" : "text-encre-douce"}`}
                >
                  <td className={`titre chiffres sticky left-0 z-10 py-1 pl-4 text-base font-bold ${fond}`}>{j.numero ?? "–"}</td>
                  <th scope="row" className={`sticky left-10 z-10 py-1 pl-2 text-left font-medium ${fond}`}>
                    <span className="block max-w-52 truncate" title={j.joueur.nom}>
                      {j.joueur.nom}
                    </span>
                  </th>
                  <td className="px-1 text-center">
                    <input
                      type="checkbox"
                      aria-label={`${j.joueur.nom} dans le cinq de départ`}
                      checked={!!l?.titulaire}
                      onChange={(e) => onTitulaire(j.joueur.id, e.target.checked)}
                      className="size-4 accent-orange-fonce"
                    />
                  </td>
                  {colonnes.map((c, ic) => (
                    <td key={c.cle} className="px-0.5 py-1 text-center">
                      <input
                        inputMode="numeric"
                        aria-label={`${j.joueur.nom}, ${c.titre}`}
                        value={l?.valeurs[c.cle] ?? ""}
                        onChange={(e) => onValeur(j.joueur.id, c.cle, e.target.value)}
                        onFocus={(e) => e.currentTarget.select()}
                        onKeyDown={naviguer}
                        data-equipe={equipe.id}
                        data-ligne={indice}
                        data-colonne={ic}
                        className={`champ w-10 ${incoherent.has(c.cle) ? "border-rouge bg-rouge-doux text-rouge" : ""}`}
                      />
                    </td>
                  ))}
                  <td className="titre chiffres px-2 text-center text-lg font-bold">{actif ? points(l) : ""}</td>
                  <td className="chiffres pr-4 pl-1 text-center">
                    {actif ? n0(l.valeurs.rebondsOffensifs) + n0(l.valeurs.rebondsDefensifs) : ""}
                  </td>
                </tr>
              );
            })}
          </tbody>
          <tfoot>
            <tr className="bg-surface-douce font-semibold">
              <td className="sticky left-0 z-10 bg-surface-douce py-2 pl-4" />
              <th scope="row" className="sticky left-10 z-10 bg-surface-douce py-2 pl-2 text-left">
                Total équipe
              </th>
              <td className="chiffres text-center">{titulaires}</td>
              {colonnes.map((c) => (
                <td key={c.cle} className="chiffres text-center">
                  {total(c.cle)}
                </td>
              ))}
              <td className={`titre chiffres px-2 text-center text-lg font-bold ${accord === false ? "text-rouge" : ""}`}>
                {totalPoints}
              </td>
              <td className="chiffres pr-4 pl-1 text-center">{total("rebondsOffensifs") + total("rebondsDefensifs")}</td>
            </tr>
          </tfoot>
        </table>
      </div>
      <p className="border-t border-ligne px-5 py-2 text-xs text-encre-douce">
        R / T : réussis / tentés. Une ligne laissée vide = joueur qui n&apos;est pas entré en jeu. Flèches ↑ ↓ ou Entrée
        pour passer d&apos;un joueur à l&apos;autre dans la même colonne.
      </p>
    </section>
  );
}

/**
 * Feuille « points par joueur » (ligues sans FIBA LiveStats) : on recopie les points de chaque joueur entré en jeu,
 * dans l'ordre des numéros, comme sur la feuille remplie à la main.
 */
function TablePoints({
  feuilleEquipe,
  score,
  points,
  signales,
  onPoints,
}: {
  feuilleEquipe: EquipeFeuille;
  score: string;
  points: Record<number, string>;
  signales: Map<number, Anomalie["gravite"]>;
  onPoints: (joueurId: number, valeur: string) => void;
}) {
  const { equipe, effectif } = feuilleEquipe;
  const joues = effectif.filter((j) => (points[j.joueur.id] ?? "") !== "");
  const total = joues.reduce((s, j) => s + n0(points[j.joueur.id]), 0);
  const accord = score !== "" && joues.length > 0 ? total === Number(score) : null;

  return (
    <section className="overflow-hidden rounded-xl border border-ligne bg-white">
      <h2 className="flex flex-wrap items-center gap-x-4 gap-y-1 border-b border-ligne px-5 py-3">
        <span className="flex min-w-0 items-center gap-2.5">
          <LogoEquipe equipe={equipe} taille={32} />
          <span className="titre truncate text-2xl font-bold italic">{equipe.nom}</span>
        </span>
        <span className="ml-auto flex flex-wrap items-center gap-3 text-sm">
          <span className="text-encre-douce">
            {joues.length} joueur{joues.length > 1 ? "s" : ""}
          </span>
          {accord !== null && (
            <span
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold ${
                accord ? "bg-vert-doux text-vert" : "bg-rouge-doux text-rouge"
              }`}
            >
              {accord ? <Check className="size-3.5" aria-hidden /> : <CircleX className="size-3.5" aria-hidden />}
              {total} pts {accord ? "= score" : `≠ score (${score})`}
            </span>
          )}
        </span>
      </h2>
      <table className="w-full text-sm">
        <caption className="sr-only">Points marqués par les joueurs de {equipe.nom}</caption>
        <thead>
          <tr className="border-b border-ligne text-xs text-encre-douce">
            <th scope="col" className="w-12 py-2 pl-5 text-left font-semibold">
              N°
            </th>
            <th scope="col" className="py-2 pl-2 text-left font-semibold">
              Joueur
            </th>
            <th scope="col" className="w-24 py-2 pr-5 font-bold text-encre">
              PTS
            </th>
          </tr>
        </thead>
        <tbody>
          {effectif.map((j, indice) => {
            const valeur = points[j.joueur.id] ?? "";
            const signal = signales.get(j.joueur.id);
            const fond = signal === "ERREUR" ? "bg-rouge-doux" : signal === "ALERTE" ? "bg-ambre-doux" : "";
            return (
              <tr
                key={j.joueur.id}
                id={`joueur-${j.joueur.id}`}
                className={`scroll-mt-28 border-b border-ligne/70 ${fond} ${valeur === "" ? "text-encre-douce" : ""}`}
              >
                <td className="titre chiffres py-1 pl-5 text-base font-bold">{j.numero ?? "–"}</td>
                <th scope="row" className="py-1 pl-2 text-left font-medium">
                  <span className="block max-w-64 truncate" title={j.joueur.nom}>
                    {j.joueur.nom}
                  </span>
                </th>
                <td className="py-1 pr-5 text-center">
                  <input
                    inputMode="numeric"
                    aria-label={`Points de ${j.joueur.nom}`}
                    value={valeur}
                    onChange={(e) => onPoints(j.joueur.id, e.target.value)}
                    onFocus={(e) => e.currentTarget.select()}
                    onKeyDown={naviguer}
                    data-equipe={equipe.id}
                    data-ligne={indice}
                    data-colonne="points"
                    className="champ titre w-16 text-lg font-bold"
                  />
                </td>
              </tr>
            );
          })}
        </tbody>
        <tfoot>
          <tr className="bg-surface-douce font-semibold">
            <td className="py-2 pl-5" />
            <th scope="row" className="py-2 pl-2 text-left">
              Total équipe
            </th>
            <td className={`titre chiffres py-2 pr-5 text-center text-lg font-bold ${accord === false ? "text-rouge" : ""}`}>
              {total}
            </td>
          </tr>
        </tfoot>
      </table>
      <p className="border-t border-ligne px-5 py-2 text-xs text-encre-douce">
        Une case vide = joueur qui n&apos;est pas entré en jeu ; 0 = entré en jeu sans marquer. Flèches ↑ ↓ ou Entrée
        pour passer au joueur suivant.
      </p>
    </section>
  );
}
