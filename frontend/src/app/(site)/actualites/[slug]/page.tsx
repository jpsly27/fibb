import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { api } from "@/lib/api";
import type { Actualite, ActualiteResume, Page } from "@/lib/types";
import { Corps } from "@/components/Corps";
import { CarteActualite, libelleRubrique } from "@/components/CartesContenus";
import { BadgeDemo } from "@/components/BandeauDemo";
import { Conteneur } from "@/components/Section";
import { JsonLd } from "@/components/JsonLd";
import { dateSimple } from "@/lib/format";
import { absolu, nomFederation, ogBase } from "@/lib/site";

type Props = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const a = await api<Actualite>(`/actualites/${slug}`);
  return {
    title: a.titre,
    description: a.chapo,
    alternates: { canonical: `/actualites/${a.slug}` },
    openGraph: { ...ogBase,
      type: "article",
      title: a.titre,
      description: a.chapo,
      publishedTime: a.publieLe,
      tags: a.etiquettes,
    },
  };
}

export default async function PageActualite({ params }: Props) {
  const { slug } = await params;
  const a = await api<Actualite>(`/actualites/${slug}`);
  const autres = a.rubrique
    ? (await api<Page<ActualiteResume>>(`/actualites?taille=4&rubrique=${encodeURIComponent(a.rubrique)}`)).elements.filter((x) => x.slug !== slug).slice(0, 3)
    : [];
  return (
    <article>
      <JsonLd
        donnees={{
          "@type": "NewsArticle",
          headline: a.titre,
          description: a.chapo,
          datePublished: a.publieLe,
          ...(a.image ? { image: [absolu(a.image.src)] } : {}),
          mainEntityOfPage: absolu(`/actualites/${a.slug}`),
          publisher: { "@type": "SportsOrganization", name: nomFederation, logo: absolu("/logo-fibb.png") },
        }}
      />
      <Conteneur className="max-w-4xl pt-10">
        <p className="text-sm text-encre-douce">
          <Link href={`/actualites?rubrique=${a.rubrique ?? ""}`} className="titre text-base font-bold text-orange-fonce">
            {libelleRubrique(a.rubrique)}
          </Link>{" "}
          · {dateSimple(a.publieLe)} {a.demo && <BadgeDemo className="ml-1" />}
        </p>
        <h1 className="titre mt-3 text-5xl font-extrabold italic leading-[0.95] md:text-6xl">{a.titre}</h1>
        {a.chapo && <p className="mt-5 text-xl text-encre-douce">{a.chapo}</p>}
      </Conteneur>
      {a.image && (
        <Conteneur className="mt-8 max-w-5xl">
          <Image
            src={a.image.src}
            alt=""
            width={a.image.largeur ?? 1200}
            height={a.image.hauteur ?? 800}
            unoptimized
            priority
            // Affiche en hauteur : entière et centrée (le recadrage en bandeau la couperait).
            className={`w-full rounded-2xl ${(a.image.hauteur ?? 0) > (a.image.largeur ?? 0) ? "mx-auto max-w-md" : "max-h-[70vh] object-cover"}`}
          />
        </Conteneur>
      )}
      <Conteneur className="mt-10 max-w-3xl">
        <Corps blocs={a.corps} />
        {a.etiquettes && a.etiquettes.length > 0 && (
          <p className="mt-10 flex flex-wrap gap-2">
            {a.etiquettes.map((e) => (
              <span key={e} className="rounded-full bg-surface-douce px-3 py-1 text-sm text-encre-douce">
                {e}
              </span>
            ))}
          </p>
        )}
      </Conteneur>
      {autres.length > 0 && (
        <Conteneur className="mt-16">
          <h2 className="titre mb-6 text-3xl font-extrabold italic">À lire aussi</h2>
          <div className="grid gap-6 md:grid-cols-3">
            {autres.map((x) => (
              <CarteActualite key={x.id} actualite={x} />
            ))}
          </div>
        </Conteneur>
      )}
    </article>
  );
}
