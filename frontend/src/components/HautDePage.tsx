"use client";

import { useEffect, useState, type MouseEvent } from "react";
import { ArrowUp } from "lucide-react";

/**
 * Bouton flottant « Haut de page », en bas à droite : apparaît après un écran de défilement et ramène en haut (en
 * douceur, sauf mouvement réduit : `scroll-behavior` de globals.css). Masqué tant qu'une zone `data-sans-haut-de-page`
 * occupe le bas de l'écran (héros de l'accueil sur ordinateur, qui a son propre lien en bas à droite).
 */
export function HautDePage() {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    let image = 0;
    const calculer = () => {
      image = 0;
      const zone = document.querySelector("[data-sans-haut-de-page]");
      const masque = zone !== null && zone.getBoundingClientRect().bottom > window.innerHeight;
      setVisible(window.scrollY > window.innerHeight && !masque);
    };
    const surDefilement = () => {
      if (!image) image = requestAnimationFrame(calculer);
    };
    surDefilement();
    window.addEventListener("scroll", surDefilement, { passive: true });
    window.addEventListener("resize", surDefilement);
    return () => {
      window.removeEventListener("scroll", surDefilement);
      window.removeEventListener("resize", surDefilement);
      cancelAnimationFrame(image);
    };
  }, []);

  const remonter = (e: MouseEvent) => {
    window.scrollTo({ top: 0 });
    // Au clavier, le bouton disparaît : le focus repart du début de la page (lien « Aller au contenu »).
    if (e.detail === 0) document.querySelector<HTMLElement>('a[href="#contenu"]')?.focus({ preventScroll: true });
  };

  return (
    <button
      type="button"
      onClick={remonter}
      inert={!visible}
      aria-label="Revenir en haut de la page"
      title="Haut de page"
      className={`fixed bottom-[max(1.25rem,env(safe-area-inset-bottom))] right-4 z-40 flex size-12 items-center justify-center rounded-full bg-orange-fonce text-white shadow-lg shadow-nuit/30 ring-2 ring-white transition duration-300 hover:bg-orange motion-reduce:transition-none sm:right-6 ${
        visible ? "translate-y-0 opacity-100" : "pointer-events-none translate-y-4 opacity-0"
      }`}
    >
      <ArrowUp className="size-5" aria-hidden />
    </button>
  );
}
