import type { Metadata } from "next";
import Link from "next/link";
import { api } from "@/lib/api";
import { libelleCoach } from "@/lib/format";
import type { Selection } from "@/lib/types";
import { BadgeDemo } from "@/components/BandeauDemo";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";

export const metadata: Metadata = { title: "Équipes nationales" };

export default async function PageSelections() {
  const selections = await api<Selection[]>("/selections");
  const parGenre = (g: string) => selections.filter((s) => s.genre === g).sort((a, b) => a.ordre - b.ordre);
  return (
    <>
      <EnTetePage surtitre="Côte d'Ivoire" titre="Équipes nationales">
        <p className="mt-4 max-w-2xl text-lg text-white/75">
          Les Éléphants et les Éléphantes, des seniors aux catégories jeunes : effectifs, encadrement et résultats.
        </p>
      </EnTetePage>
      <Conteneur className="py-12">
        {selections.length === 0 && <Vide>Les sélections seront publiées prochainement.</Vide>}
        {["HOMMES", "DAMES"].map((g) =>
          parGenre(g).length ? (
            <section key={g} className="mb-12">
              <h2 className={`titre mb-5 text-4xl font-extrabold italic ${g === "DAMES" ? "text-orange-fonce" : "text-vert"}`}>
                {g === "DAMES" ? "Dames" : "Hommes"}
              </h2>
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                {parGenre(g).map((s) => (
                  <Link
                    key={s.id}
                    href={`/selections/${s.id}`}
                    className="group relative overflow-hidden rounded-2xl bg-nuit p-6 text-white transition hover:-translate-y-0.5"
                  >
                    <div aria-hidden className={`absolute -right-10 -top-10 size-40 rounded-full blur-2xl ${g === "DAMES" ? "bg-orange/40" : "bg-vert/60"}`} />
                    <p className="relative flex items-center gap-2">
                      <span className="titre text-sm font-semibold tracking-wider text-orange">{s.categorie}</span>
                      {s.demo && <BadgeDemo />}
                    </p>
                    <p className="titre relative mt-2 text-4xl font-extrabold italic group-hover:text-orange">{s.nom}</p>
                    {s.surnom && <p className="relative text-white/70">{s.surnom}</p>}
                    <p className="relative mt-4 text-sm text-white/60">
                      {s.joueurs.length} {g === "DAMES" ? "joueuses" : "joueurs"}
                      {s.entraineur ? ` · ${libelleCoach(s.entraineur)} : ${s.entraineur}` : ""}
                    </p>
                  </Link>
                ))}
              </div>
            </section>
          ) : null,
        )}
      </Conteneur>
    </>
  );
}
