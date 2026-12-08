"use client";

import { usePathname } from "next/navigation";
import { useEffect, useRef, type ReactNode } from "react";
import { Menu, X } from "lucide-react";

/**
 * Menu des petits écrans. L'en-tête reste monté d'une page à l'autre : sans ce composant, le menu resterait ouvert
 * après un clic sur un lien. Il se ferme au changement de page, au clic sur un lien ou en dehors, et avec Échap.
 */
export function MenuMobile({ children }: { children: ReactNode }) {
  const menu = useRef<HTMLDetailsElement>(null);
  const chemin = usePathname();

  useEffect(() => {
    if (menu.current) menu.current.open = false;
  }, [chemin]);

  useEffect(() => {
    const surClic = (e: MouseEvent) => {
      const d = menu.current;
      const cible = e.target as Element | null;
      if (!d?.open || !cible) return;
      if (!d.contains(cible) || cible.closest("a")) d.open = false;
    };
    const surTouche = (e: KeyboardEvent) => {
      const d = menu.current;
      if (e.key !== "Escape" || !d?.open) return;
      d.open = false;
      d.querySelector("summary")?.focus();
    };
    document.addEventListener("click", surClic);
    document.addEventListener("keydown", surTouche);
    return () => {
      document.removeEventListener("click", surClic);
      document.removeEventListener("keydown", surTouche);
    };
  }, []);

  return (
    <details ref={menu} className="group relative xl:hidden">
      <summary className="flex size-10 cursor-pointer list-none items-center justify-center rounded-md hover:bg-surface-douce [&::-webkit-details-marker]:hidden">
        <Menu className="size-6 group-open:hidden" aria-hidden />
        <X className="hidden size-6 group-open:block" aria-hidden />
        <span className="sr-only">Menu</span>
      </summary>
      {children}
    </details>
  );
}
