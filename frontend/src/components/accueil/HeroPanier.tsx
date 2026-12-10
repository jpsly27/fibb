"use client";

import dynamic from "next/dynamic";
import Link from "next/link";
import { Component, useEffect, useRef, useState, useSyncExternalStore, type ReactNode } from "react";
import { ChevronDown, Play, RotateCcw } from "lucide-react";
import type { CompetitionRef, EquipeRef, JoueurRef } from "@/lib/types";
import { nombre, nomEquipe } from "@/lib/format";
import { BadgeDemo } from "@/components/BandeauDemo";
import { LogoEquipe } from "@/components/LogoEquipe";

const ScenePanier = dynamic(() => import("./ScenePanier"), { ssr: false, loading: () => <BallonStatique /> });

type Chiffres = { matchsJoues: number; pointsMarques: number; competitions: number };

/** Premier d'un championnat et meilleur marqueur, pour le deuxième message. */
export type EnTete = {
  competition: CompetitionRef;
  equipe: EquipeRef;
  victoires: number;
  defaites: number;
  serie?: string;
  marqueur?: { joueur: JoueurRef; equipe: EquipeRef; valeur: number; unite: string };
};

/** Requête média suivie en direct (fausse côté serveur, lue au montage). */
function useMedia(requete: string) {
  return useSyncExternalStore(
    (rappel) => {
      const m = window.matchMedia(requete);
      m.addEventListener("change", rappel);
      return () => m.removeEventListener("change", rappel);
    },
    () => window.matchMedia(requete).matches,
    () => false,
  );
}

/** Préférence système « réduire les animations ». */
const REQUETE_MOUVEMENT = "(prefers-reduced-motion: reduce)";
/** Téléphone : même seuil que les classes `max-md:` / `md:` de la section (hauteur sans saut au chargement). */
const REQUETE_MOBILE = "(max-width: 767px)";

/** Image figée choisie quand le mouvement est réduit : le ballon juste avant le cercle. */
const PROGRESSION_FIGEE = 0.8;

/** Fenêtres d'apparition des trois messages (en progression 0 → 1), pilotées par le défilement. */
const FENETRES: [number, number][] = [
  [-1, 0.27],
  [0.29, 0.66],
  [0.69, 2],
];

/** Téléphone : le ballon attend tenu, en haut du dernier rebond, là où le tir commence (voir `trajectoire`). */
const DEBUT_TIR = 0.52;

/**
 * Téléphone : tir seul. La présentation reste affichée jusqu'au départ du ballon, « Panier ! » apparaît quand il
 * passe dans le filet ; « Qui mène la danse ? » n'est pas repris (classements plus bas dans la page).
 */
const FENETRES_MOBILE: [number, number][] = [
  [-1, 0.6],
  [2, 2],
  [0.84, 2],
];

/** Téléphone : séquence jouée au toucher du bouton, en secondes → progression (vol du ballon, filet, sol). */
const SEQUENCE: [number, number][] = [
  [0, DEBUT_TIR],
  [1.3, 0.86],
  [1.9, 1],
];

function progressionAuTemps(t: number) {
  for (let i = 1; i < SEQUENCE.length; i++) {
    const [t0, p0] = SEQUENCE[i - 1];
    const [t1, p1] = SEQUENCE[i];
    if (t <= t1) return p0 + ((p1 - p0) * Math.max(0, t - t0)) / (t1 - t0);
  }
  return 1;
}

/**
 * Section d'accueil haute de plusieurs écrans : la scène 3D reste fixe pendant que l'on fait défiler la page, et la
 * progression du défilement pilote le ballon. Trois messages se succèdent par-dessus : la présentation, les équipes en
 * tête de la Ligue d'Or, puis la saison en chiffres.
 * Sur téléphone, la section tient dans un écran et la page défile normalement : le ballon attend le tir, joué au
 * toucher du bouton « Shoot ».
 */
export function HeroPanier({ saison, chiffres, enTete = [] }: { saison: string; chiffres?: Chiffres; enTete?: EnTete[] }) {
  const section = useRef<HTMLElement>(null);
  const progression = useRef(0);
  const messages = useRef<(HTMLDivElement | null)[]>([]);
  const indice = useRef<HTMLDivElement>(null);
  const animation = useRef(0);
  /** Demande à la scène de placer le ballon directement, sans le lissage qui rejouerait la trajectoire. */
  const saut = useRef(false);
  const [visible, setVisible] = useState(true);
  const [lecture, setLecture] = useState<"attente" | "en-cours" | "finie">("attente");
  const reduit = useMedia(REQUETE_MOUVEMENT);
  const mobile = useMedia(REQUETE_MOBILE);

  /** Affiche les messages et l'indice de défilement pour la progression p. */
  const afficher = (p: number, fenetres = FENETRES) => {
    fenetres.forEach(([debut, fin], i) => {
      const m = messages.current[i];
      if (!m) return;
      const entree = Math.min(1, (p - debut) / 0.07);
      const sortie = Math.min(1, (fin - p) / 0.07);
      const o = Math.max(0, Math.min(entree, sortie));
      m.style.opacity = String(o);
      m.style.transform = `translateY(${(1 - o) * (p < (debut + fin) / 2 ? 24 : -24)}px)`;
      m.style.visibility = o < 0.01 ? "hidden" : "visible";
    });
    if (indice.current) indice.current.style.opacity = String(Math.max(0, 1 - p * 12));
  };

  /** Téléphone : ballon remis en position de tir, sans afficher le trajet. */
  const preparerTir = () => {
    progression.current = DEBUT_TIR;
    saut.current = true;
    afficher(DEBUT_TIR, FENETRES_MOBILE);
  };

  /** Téléphone : joue le tir, quel que soit le défilement. */
  const lancer = () => {
    cancelAnimationFrame(animation.current);
    setLecture("en-cours");
    preparerTir();
    const debut = performance.now();
    const image = (maintenant: number) => {
      const p = progressionAuTemps((maintenant - debut) / 1000);
      progression.current = p;
      afficher(p, FENETRES_MOBILE);
      if (p < 1) {
        animation.current = requestAnimationFrame(image);
      } else {
        setLecture("finie");
      }
    };
    animation.current = requestAnimationFrame(image);
  };

  useEffect(() => () => cancelAnimationFrame(animation.current), []);

  useEffect(() => {
    const el = section.current;
    if (!el) return;
    if (reduit) {
      // Pas de séquence au défilement : une seule hauteur d'écran, premier message affiché, ballon figé.
      progression.current = PROGRESSION_FIGEE;
      messages.current.forEach((m, i) => {
        if (!m) return;
        m.style.opacity = i === 0 ? "1" : "0";
        m.style.transform = "none";
        m.style.visibility = i === 0 ? "visible" : "hidden";
      });
      return;
    }
    // La scène ne calcule rien quand elle est hors de l'écran.
    const observateur = new IntersectionObserver(([e]) => setVisible(e.isIntersecting), { rootMargin: "100px" });
    observateur.observe(el);
    if (mobile) {
      // Le défilement ne pilote rien : le tir part du bouton (lancer), la page défile normalement. Ballon posé
      // directement en position de tir.
      progression.current = DEBUT_TIR;
      saut.current = true;
      afficher(DEBUT_TIR, FENETRES_MOBILE);
      return () => observateur.disconnect();
    }
    cancelAnimationFrame(animation.current);
    let image = 0;
    const calculer = () => {
      image = 0;
      const rect = el.getBoundingClientRect();
      const course = rect.height - window.innerHeight;
      const p = Math.min(1, Math.max(0, -rect.top / Math.max(1, course)));
      progression.current = p;
      afficher(p);
    };
    const surDefilement = () => {
      if (!image) image = requestAnimationFrame(calculer);
    };
    calculer();
    window.addEventListener("scroll", surDefilement, { passive: true });
    window.addEventListener("resize", surDefilement);
    return () => {
      window.removeEventListener("scroll", surDefilement);
      window.removeEventListener("resize", surDefilement);
      cancelAnimationFrame(image);
      observateur.disconnect();
    };
  }, [reduit, mobile]);

  return (
    <section
      ref={section}
      aria-label="Présentation"
      // Pas de bouton « Haut de page » par-dessus la scène : le lien « Passer l'animation » occupe ce coin.
      data-sans-haut-de-page
      className={`relative bg-nuit ${reduit ? "h-[calc(100svh-4rem)]" : "h-[calc(100svh-4rem)] md:h-[330svh]"}`}
    >
      <div className="sticky top-16 h-[calc(100svh-4rem)] overflow-hidden">
        {/* Fond : halo orange et vert, couleurs de la fédération */}
        <div
          aria-hidden
          className="absolute inset-0 bg-[radial-gradient(ellipse_70%_60%_at_78%_30%,rgba(240,104,34,0.32),transparent_60%),radial-gradient(ellipse_60%_50%_at_10%_90%,rgba(0,104,55,0.35),transparent_60%)]"
        />
        <div className="absolute inset-0">
          <Garde>
            <ScenePanier progression={progression} sautRef={saut} actif={visible} immobile={reduit} />
          </Garde>
        </div>

        <div className="pointer-events-none absolute inset-0 mx-auto max-w-7xl px-4">
          <div
            ref={(e) => {
              messages.current[0] = e;
            }}
            className="absolute inset-x-4 top-[8%] max-w-2xl md:top-[16%]"
          >
            <p className="titre mb-4 inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-1.5 text-sm font-semibold tracking-wider text-orange ring-1 ring-white/15">
              <span className="size-2 animate-pulse rounded-full bg-orange motion-reduce:animate-none" />
              Saison {saison}
            </p>
            <h1 className="titre text-[clamp(2.9rem,7.5vw,6.2rem)] font-extrabold italic text-white">
              Le basket ivoirien,
              <br />
              <span className="text-orange">match après match</span>
            </h1>
            <p className="mt-5 max-w-lg text-lg text-white/75">
              Scores, classements et meilleurs joueurs des Ligues d&apos;Or, d&apos;Argent, de Bronze et de Platine et du
              championnat Espoirs, et toute l&apos;actualité des sélections nationales.
            </p>
            <div className="pointer-events-auto mt-7 flex flex-wrap gap-3">
              <Link
                href="/championnats"
                className="titre rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white shadow-lg shadow-orange/30 hover:bg-orange"
              >
                Voir les championnats
              </Link>
              <Link
                href="/resultats"
                className="titre rounded-full px-6 py-3 text-lg font-bold text-white ring-1 ring-white/40 hover:bg-white/10"
              >
                Derniers résultats
              </Link>
            </div>
            {/* Téléphone : la séquence se lance au toucher, la page défile normalement */}
            {!reduit && lecture === "attente" && (
              <button
                type="button"
                onClick={lancer}
                className="pointer-events-auto mt-6 flex items-center gap-3 md:hidden"
              >
                <span className="relative flex size-12 items-center justify-center rounded-full bg-orange text-nuit shadow-lg shadow-orange/40">
                  <span aria-hidden className="absolute inset-0 animate-ping rounded-full bg-orange/50" />
                  <Play className="relative size-5 translate-x-px fill-current" aria-hidden />
                </span>
                <span className="titre text-xl font-bold text-white">Shoot</span>
              </button>
            )}
          </div>

          <div
            ref={(e) => {
              messages.current[1] = e;
            }}
            className="invisible absolute inset-x-4 top-[6%] max-w-xl opacity-0 md:top-[16%]"
          >
            {enTete.length > 0 ? (
              <>
                <p className="titre text-sm font-semibold tracking-wider text-orange">Ligue d&apos;Or · saison {saison}</p>
                <h2 className="titre mt-2 text-[clamp(2.3rem,5vw,4rem)] font-extrabold italic text-white">
                  Qui mène la danse ?
                </h2>
                {/* Colonne étroite à gauche : le panier, à droite (au centre sur téléphone, plus bas), reste visible. */}
                <ul className="mt-4 grid max-w-sm gap-2 sm:mt-5">
                  {enTete.map((t) => (
                    <CarteEnTete key={t.competition.id} enTete={t} />
                  ))}
                </ul>
              </>
            ) : (
              <>
                <p className="titre text-sm font-semibold tracking-wider text-orange">Saison {saison}</p>
                <h2 className="titre mt-3 text-[clamp(2.4rem,5.5vw,4.5rem)] font-extrabold italic text-white">
                  Quatre ligues, une seule passion
                </h2>
                <p className="mt-5 max-w-md text-lg text-white/75">
                  Suivez votre club de la Ligue d&apos;Or aux Espoirs, chez les hommes comme chez les dames.
                </p>
              </>
            )}
          </div>

          <div
            ref={(e) => {
              messages.current[2] = e;
            }}
            className="invisible absolute inset-x-4 top-[8%] max-w-xl opacity-0 md:top-[18%]"
          >
            <p className="titre text-7xl font-extrabold italic text-orange md:text-8xl">Panier !</p>
            <p className="mt-2 text-lg text-white/75">La saison {saison} en chiffres</p>
            {chiffres && (
              <dl className="mt-6 grid max-w-md grid-cols-3 gap-4 text-white">
                <Chiffre valeur={chiffres.competitions} libelle="championnats" />
                <Chiffre valeur={chiffres.matchsJoues} libelle="matchs joués" />
                <Chiffre valeur={chiffres.pointsMarques} libelle="points marqués" />
              </dl>
            )}
            <div className="pointer-events-auto mt-7 flex flex-wrap items-center gap-3">
              <a
                href="#saison"
                className="titre inline-flex rounded-full bg-white px-6 py-3 text-lg font-bold text-nuit hover:bg-orange-doux"
              >
                Toute la saison ↓
              </a>
              {lecture === "finie" && (
                <button
                  type="button"
                  onClick={lancer}
                  className="titre flex items-center gap-2 rounded-full px-5 py-3 text-lg font-bold text-white ring-1 ring-white/40 md:hidden"
                >
                  <RotateCcw className="size-4" aria-hidden />
                  Rejouer
                </button>
              )}
            </div>
          </div>
        </div>

        {!reduit && (
          <>
            {/* Ordinateur : le défilement pilote la séquence */}
            <div
              ref={indice}
              className="pointer-events-none absolute inset-x-0 bottom-6 hidden flex-col items-center text-sm text-white/70 md:flex"
            >
              Faites défiler
              <ChevronDown className="mt-1 size-5 animate-bounce" aria-hidden />
            </div>
            <a
              href="#saison"
              className="absolute bottom-4 right-4 hidden rounded-full px-3 py-1.5 text-xs text-white/60 ring-1 ring-white/20 hover:text-white md:block"
            >
              Passer l’animation
            </a>
          </>
        )}
      </div>
    </section>
  );
}

function CarteEnTete({ enTete: t }: { enTete: EnTete }) {
  const serie = /^(\d+)V$/.exec(t.serie ?? "");
  const victoiresDeSuite = serie ? Number(serie[1]) : 0;
  const dames = t.competition.genre === "DAMES";
  return (
    <li className="pointer-events-auto rounded-xl bg-white/10 px-3 py-2.5 ring-1 ring-white/15 backdrop-blur-sm">
      <Link href={`/equipes/${t.equipe.slug}`} className="group flex items-center gap-3">
        <LogoEquipe equipe={t.equipe} taille={40} />
        <span className="min-w-0 flex-1">
          <span className="flex items-center gap-2 text-[11px] font-semibold uppercase tracking-wider text-white/60">
            {t.competition.nom}
            {t.competition.demo && <BadgeDemo />}
          </span>
          <span className="titre block truncate text-xl font-bold italic leading-tight text-white group-hover:text-orange">
            {nomEquipe(t.equipe)}
          </span>
        </span>
        <span className="shrink-0 text-right">
          <span className="titre chiffres block text-xl font-bold leading-tight text-white">
            {t.victoires} V – {t.defaites} D
          </span>
          {victoiresDeSuite >= 3 ? (
            <span className="block text-[11px] font-semibold text-orange">{victoiresDeSuite} victoires de suite</span>
          ) : (
            <span className="block text-[11px] text-white/60">
              1<sup>re</sup> place
            </span>
          )}
        </span>
      </Link>
      {t.marqueur && (
        <p className="mt-2 border-t border-white/10 pt-2 text-xs text-white/70">
          {dames ? "Meilleure marqueuse" : "Meilleur marqueur"} :{" "}
          <Link href={`/joueurs/${t.marqueur.joueur.slug}`} className="font-semibold text-white hover:text-orange">
            {t.marqueur.joueur.nom}
          </Link>{" "}
          · <span className="chiffres font-semibold text-white">{nombre(t.marqueur.valeur)}</span> {t.marqueur.unite} par
          match
        </p>
      )}
    </li>
  );
}

function Chiffre({ valeur, libelle }: { valeur: number; libelle: string }) {
  return (
    <div>
      <dt className="sr-only">{libelle}</dt>
      <dd>
        <span className="titre chiffres block text-3xl font-extrabold sm:text-4xl md:text-5xl">
          {new Intl.NumberFormat("fr-FR").format(valeur)}
        </span>
        <span className="text-sm text-white/65">{libelle}</span>
      </dd>
    </div>
  );
}

/** Image de remplacement pendant le chargement de la 3D (ou sans WebGL). */
function BallonStatique() {
  return (
    <div className="absolute bottom-[18%] right-[18%] size-40 rounded-full bg-[radial-gradient(circle_at_35%_30%,#ff9a5a,#f06822_45%,#9a3a0c)] opacity-80 shadow-[0_40px_80px_rgba(0,0,0,0.5)]" />
  );
}

/** Sans WebGL (vieux téléphone, navigateur bridé) : on garde le ballon statique plutôt qu'une erreur. */
class Garde extends Component<{ children: ReactNode }, { erreur: boolean }> {
  state = { erreur: false };

  static getDerivedStateFromError() {
    return { erreur: true };
  }

  render() {
    return this.state.erreur ? <BallonStatique /> : this.props.children;
  }
}
