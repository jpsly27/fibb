import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import type { Recherche } from "@/lib/types";
import { LogoEquipe } from "@/components/LogoEquipe";
import { Photo } from "@/components/Photo";
import { CarteActualite } from "@/components/CartesContenus";
import { BadgeDemo } from "@/components/BandeauDemo";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";

export const metadata: Metadata = { title: "Recherche" };

export default async function PageRecherche({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const { q = "" } = await searchParams;
  const texte = q.trim().slice(0, 80);
  const r = texte.length >= 2 ? await api<Recherche>(`/recherche?q=${encodeURIComponent(texte)}`) : null;
  const total = r ? r.joueurs.length + r.equipes.length + r.actualites.length : 0;
  return (
    <>
      <EnTetePage titre="Recherche">
        <form action="/recherche" role="search" className="mt-6 max-w-xl">
          <label className="sr-only" htmlFor="q">
            Joueur, équipe ou actualité
          </label>
          <input
            id="q"
            name="q"
            type="search"
            defaultValue={texte}
            placeholder="Joueur, équipe ou actualité…"
            className="h-14 w-full rounded-full bg-white px-6 text-lg text-encre outline-none ring-4 ring-transparent focus:ring-orange/40"
          />
        </form>
      </EnTetePage>
      <Conteneur className="py-12">
        {!r && <Vide>Saisissez au moins deux lettres.</Vide>}
        {r && total === 0 && <Vide>Aucun résultat pour « {texte} ».</Vide>}
        {r && r.equipes.length > 0 && (
          <section className="mb-12">
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Équipes</h2>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {r.equipes.map((e) => (
                <Link key={e.id} href={`/equipes/${e.slug}`} className="flex items-center gap-3 rounded-xl border border-ligne p-3 hover:border-orange">
                  <LogoEquipe equipe={e} taille={40} />
                  <span className="font-semibold">{e.nomClub ?? e.nom}</span>
                </Link>
              ))}
            </div>
          </section>
        )}
        {r && r.joueurs.length > 0 && (
          <section className="mb-12">
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Joueurs</h2>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {r.joueurs.map((j) => (
                <Link key={j.id} href={`/joueurs/${j.slug}`} className="flex items-center gap-3 rounded-xl border border-ligne p-3 hover:border-orange">
                  <Photo src={j.photo} nom={j.nom} taille={40} />
                  <span>
                    <span className="block font-semibold">
                      {j.nom} {j.demo && <BadgeDemo />}
                    </span>
                    {j.poste && <span className="text-sm text-encre-douce">{j.poste}</span>}
                  </span>
                </Link>
              ))}
            </div>
          </section>
        )}
        {r && r.actualites.length > 0 && (
          <section>
            <h2 className="titre mb-4 text-3xl font-extrabold italic">Actualités</h2>
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {r.actualites.map((a) => (
                <CarteActualite key={a.id} actualite={a} />
              ))}
            </div>
          </section>
        )}
      </Conteneur>
    </>
  );
}
