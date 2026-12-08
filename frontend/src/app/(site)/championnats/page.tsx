import Link from "next/link";
import type { Metadata } from "next";
import { api } from "@/lib/api";
import type { ResumeCompetition, Saison } from "@/lib/types";
import { CarteCompetition } from "@/components/CarteCompetition";
import { Conteneur } from "@/components/Section";

export const metadata: Metadata = { title: "Championnats" };

export default async function PageChampionnats({ searchParams }: { searchParams: Promise<{ saison?: string }> }) {
  const { saison } = await searchParams;
  const [saisons, competitions] = await Promise.all([
    api<Saison[]>("/saisons"),
    api<ResumeCompetition[]>(`/competitions${saison ? `?saison=${encodeURIComponent(saison)}` : ""}`),
  ]);
  const courante = saisons.find((s) => (saison ? s.id === saison : s.courante)) ?? saisons[0];
  const parGenre = (g: string) => competitions.filter((c) => c.competition.genre === g);

  return (
    <>
      <section className="bg-nuit pb-10 pt-12 text-white">
        <Conteneur>
          <p className="titre text-sm font-semibold tracking-wider text-orange">Fédération Ivoirienne de Basket-Ball</p>
          <h1 className="titre mt-2 text-6xl font-extrabold italic md:text-7xl">Championnats</h1>
          <nav aria-label="Saisons" className="mt-6 flex flex-wrap gap-2">
            {saisons.map((s) => (
              <Link
                key={s.id}
                href={s.courante ? "/championnats" : `/championnats?saison=${s.id}`}
                aria-current={s.id === courante?.id ? "page" : undefined}
                className={`titre rounded-full px-4 py-1.5 text-lg font-semibold ring-1 ${
                  s.id === courante?.id ? "bg-orange font-semibold text-nuit ring-orange" : "text-white/75 ring-white/25 hover:text-white"
                }`}
              >
                {s.libelle}
              </Link>
            ))}
          </nav>
        </Conteneur>
      </section>
      <Conteneur className="py-12">
        {["HOMMES", "DAMES"].map((g) =>
          parGenre(g).length ? (
            <section key={g} className="mb-12">
              <h2 className={`titre mb-5 text-4xl font-extrabold italic ${g === "DAMES" ? "text-orange-fonce" : "text-vert"}`}>
                {g === "DAMES" ? "Dames" : "Hommes"}
              </h2>
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
                {parGenre(g).map((r) => (
                  <CarteCompetition key={r.competition.id} resume={r} />
                ))}
              </div>
            </section>
          ) : null,
        )}
      </Conteneur>
    </>
  );
}
