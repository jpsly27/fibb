import Link from "next/link";
import Image from "next/image";
import { LogIn, Search } from "lucide-react";
import { MenuMobile } from "./MenuMobile";

export const navigation = [
  { href: "/championnats", libelle: "Championnats" },
  { href: "/resultats", libelle: "Résultats" },
  { href: "/selections", libelle: "Équipes nationales" },
  { href: "/evenements", libelle: "Événements" },
  { href: "/actualites", libelle: "Actualités" },
  { href: "/medias", libelle: "FIBB TV" },
  { href: "/federation", libelle: "La Fédération" },
];

export function EnTete() {
  return (
    <header className="sticky top-0 z-40 border-b border-ligne bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center gap-6 px-4">
        <Link href="/" className="flex shrink-0 items-center" aria-label="FIBB — accueil">
          <Image src="/logo-fibb.png" alt="FIBB — Fédération Ivoirienne de Basket-Ball" width={101} height={50} priority />
        </Link>
        <nav aria-label="Navigation principale" className="hidden flex-1 xl:block">
          <ul className="flex items-center gap-1">
            {navigation.map((n) => (
              <li key={n.href}>
                <Link
                  href={n.href}
                  className="titre whitespace-nowrap rounded-md px-3 py-2 text-[17px] font-semibold text-encre hover:bg-orange-doux hover:text-orange-fonce"
                >
                  {n.libelle}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
        <div className="ml-auto flex items-center gap-2 xl:ml-0">
          <form action="/recherche" role="search" className="hidden md:block">
            <label className="relative block">
              <span className="sr-only">Rechercher un joueur, une équipe, une actualité</span>
              <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-encre-douce" aria-hidden />
              <input
                name="q"
                type="search"
                placeholder="Joueur, équipe…"
                className="h-10 w-44 rounded-full border border-ligne bg-surface-douce pl-9 pr-3 text-sm outline-none focus:border-orange 2xl:w-56"
              />
            </label>
          </form>
          {/* Espace fédération : saisie des résultats (redirige vers la connexion si besoin) */}
          <Link
            href="/admin"
            title="Espace fédération : saisie des résultats"
            className="titre flex h-10 shrink-0 items-center gap-2 whitespace-nowrap rounded-full bg-orange px-3 text-[17px] font-semibold text-nuit hover:bg-orange-fonce hover:text-white sm:px-4"
          >
            <LogIn className="size-4" aria-hidden />
            <span className="sr-only sm:not-sr-only">Connexion</span>
          </Link>
          <MenuMobile>
            <nav
              aria-label="Navigation mobile"
              className="absolute right-0 top-12 w-64 rounded-xl border border-ligne bg-white p-2 shadow-xl"
            >
              <form action="/recherche" role="search" className="p-2 md:hidden">
                <input
                  name="q"
                  type="search"
                  aria-label="Rechercher"
                  placeholder="Rechercher…"
                  className="h-10 w-full rounded-full border border-ligne bg-surface-douce px-4 text-sm"
                />
              </form>
              <ul>
                {navigation.map((n) => (
                  <li key={n.href}>
                    <Link href={n.href} className="titre block rounded-md px-3 py-2.5 text-lg font-semibold hover:bg-orange-doux">
                      {n.libelle}
                    </Link>
                  </li>
                ))}
              </ul>
            </nav>
          </MenuMobile>
        </div>
      </div>
    </header>
  );
}
