import type { Metadata } from "next";
import { api } from "@/lib/api";
import type { EvenementResume } from "@/lib/types";
import { CarteEvenement } from "@/components/CartesContenus";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";

export const metadata: Metadata = { title: "Événements" };

export default async function PageEvenements() {
  const evenements = await api<EvenementResume[]>("/evenements");
  const aujourdhui = new Date().toISOString().slice(0, 10);
  const aVenir = evenements.filter((e) => (e.fin ?? e.debut ?? "") >= aujourdhui).reverse();
  const passes = evenements.filter((e) => (e.fin ?? e.debut ?? "") < aujourdhui);
  return (
    <>
      <EnTetePage surtitre="BAL, international, 3x3, finales" titre="Événements" />
      <Conteneur className="py-12">
        {evenements.length === 0 && <Vide>Aucun événement annoncé.</Vide>}
        {aVenir.length > 0 && (
          <section className="mb-12">
            <h2 className="titre mb-5 text-3xl font-extrabold italic">À venir</h2>
            <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
              {aVenir.map((e) => (
                <CarteEvenement key={e.id} evenement={e} />
              ))}
            </div>
          </section>
        )}
        {passes.length > 0 && (
          <section>
            <h2 className="titre mb-5 text-3xl font-extrabold italic">Passés</h2>
            <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
              {passes.map((e) => (
                <CarteEvenement key={e.id} evenement={e} />
              ))}
            </div>
          </section>
        )}
      </Conteneur>
    </>
  );
}
