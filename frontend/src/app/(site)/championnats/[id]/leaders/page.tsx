import type { Metadata } from "next";
import { api } from "@/lib/api";
import type { Leaders } from "@/lib/types";
import { CarteLeaders } from "@/components/CarteLeaders";
import { Vide } from "@/components/Section";

export const metadata: Metadata = { title: "Leaders" };

export default async function PageLeaders({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const leaders = await api<Leaders>(`/competitions/${id}/leaders?nombre=5`);
  const categories = leaders.categories.filter((c) => c.leaders.length > 0);
  return (
    <>
      {categories.length === 0 ? (
        <Vide>Pas encore de statistiques pour cette compétition.</Vide>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {categories.map((c) => (
            <CarteLeaders key={c.categorie.code} categorie={c.categorie} leaders={c.leaders} />
          ))}
        </div>
      )}
      <p className="mt-6 max-w-3xl text-sm text-encre-douce">
        Moyennes par match. Pour figurer au classement, un joueur doit avoir joué au moins 40 % des matchs de son équipe ;
        pour les pourcentages, un minimum de tirs réussis par match est aussi exigé (2,5 tirs, 0,8 tir à 3 points, 1,2
        lancer franc).
      </p>
    </>
  );
}
