import type { Metadata } from "next";
import { ogBase } from "@/lib/site";
import Image from "next/image";
import { api } from "@/lib/api";
import type { Selection } from "@/lib/types";
import { Photo } from "@/components/Photo";
import { BadgeDemo } from "@/components/BandeauDemo";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";
import { dateSimple, libelleCoach } from "@/lib/format";

type Props = { params: Promise<{ id: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { id } = await params;
  const s = await api<Selection>(`/selections/${id}`);
  const description = `${s.nom}${s.surnom ? ` (${s.surnom})` : ""} : effectif, encadrement et résultats internationaux.`;
  return { title: s.nom, description, alternates: { canonical: `/selections/${s.id}` }, openGraph: { ...ogBase, title: s.nom, description } };
}

export default async function PageSelection({ params }: Props) {
  const { id } = await params;
  const s = await api<Selection>(`/selections/${id}`);
  return (
    <>
      <EnTetePage surtitre={`${s.categorie} · ${s.genre === "DAMES" ? "Dames" : "Hommes"}`} titre={s.nom}>
        <p className="mt-3 flex flex-wrap items-center gap-3 text-white/75">
          {s.surnom && <span className="text-lg">{s.surnom}</span>}
          {s.entraineur && (
            <span>
              {libelleCoach(s.entraineur)} : {s.entraineur}
            </span>
          )}
          {s.demo && (
            <span className="flex items-center gap-1.5">
              <BadgeDemo /> effectif de démonstration
            </span>
          )}
        </p>
        {s.description && <p className="mt-4 max-w-2xl text-white/70">{s.description}</p>}
      </EnTetePage>
      <Conteneur className="py-12">
        <h2 className="titre mb-5 text-3xl font-extrabold italic">Effectif</h2>
        {s.joueurs.length === 0 ? (
          <Vide>Effectif à venir.</Vide>
        ) : (
          <div className="grid grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
            {s.joueurs.map((j, i) => (
              <div key={i} className="overflow-hidden rounded-2xl border border-ligne bg-white">
                <div className="relative flex aspect-[4/3] items-end justify-center bg-[linear-gradient(160deg,var(--orange-doux),var(--surface-douce))]">
                  {j.photo ? (
                    <Image src={j.photo.src} alt="" fill unoptimized sizes="(min-width: 1024px) 25vw, 50vw" className="object-cover object-top" />
                  ) : (
                    <div className="mb-4 sm:mb-6">
                      <Photo nom={j.nom} taille={96} />
                    </div>
                  )}
                  {j.numero !== undefined && (
                    <span className="titre absolute left-3 top-2 text-4xl font-extrabold sm:text-5xl italic text-orange-fonce drop-shadow">
                      {j.numero}
                    </span>
                  )}
                </div>
                <div className="p-3 sm:p-4">
                  <p className="text-sm font-bold sm:text-base">
                    {j.nom} {j.demo && <BadgeDemo className="ml-1" />}
                  </p>
                  <p className="mt-1 text-sm text-encre-douce">
                    {[j.poste, j.tailleCm && `${j.tailleCm} cm`, j.age && `${j.age} ans`].filter(Boolean).join(" · ")}
                  </p>
                  {j.club && <p className="mt-1 text-sm text-encre-douce">{j.club}</p>}
                </div>
              </div>
            ))}
          </div>
        )}

        {s.matchs.length > 0 && (
          <section className="mt-14">
            <h2 className="titre mb-5 text-3xl font-extrabold italic">Résultats</h2>
            <ul className="divide-y divide-ligne rounded-2xl border border-ligne">
              {s.matchs.map((m) => {
                const victoire = (m.scoreCiv ?? 0) > (m.scoreAdversaire ?? 0);
                return (
                  <li key={m.id} className="flex flex-wrap items-center gap-4 px-5 py-4">
                    <span className={`titre flex size-9 items-center justify-center rounded-lg text-lg font-bold text-white ${victoire ? "bg-vert" : "bg-rouge/85"}`}>
                      {victoire ? "V" : "D"}
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="font-semibold">
                        {m.domicile ? `Côte d'Ivoire – ${m.adversaire}` : `${m.adversaire} – Côte d'Ivoire`}{" "}
                        {m.demo && <BadgeDemo className="ml-1" />}
                      </p>
                      <p className="text-sm text-encre-douce">
                        {m.competition}
                        {m.lieu && ` · ${m.lieu}`}
                        {m.date && ` · ${dateSimple(m.date)}`}
                      </p>
                    </div>
                    <span className="titre chiffres text-3xl font-extrabold">
                      {m.domicile ? `${m.scoreCiv}-${m.scoreAdversaire}` : `${m.scoreAdversaire}-${m.scoreCiv}`}
                    </span>
                  </li>
                );
              })}
            </ul>
          </section>
        )}
      </Conteneur>
    </>
  );
}
