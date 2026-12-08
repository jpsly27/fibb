import type { Metadata } from "next";
import Image from "next/image";
import { CalendarDays, ExternalLink, MapPin } from "lucide-react";
import { api } from "@/lib/api";
import type { Evenement } from "@/lib/types";
import { Corps } from "@/components/Corps";
import { BadgeDemo } from "@/components/BandeauDemo";
import { EnTetePage } from "@/components/EnTetePage";
import { libelleTypeEvenement } from "@/components/CartesContenus";
import { Conteneur } from "@/components/Section";
import { dateSimple } from "@/lib/format";
import { JsonLd } from "@/components/JsonLd";
import { absolu, nomFederation, ogBase } from "@/lib/site";

type Props = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const e = await api<Evenement>(`/evenements/${slug}`);
  return {
    title: e.titre,
    description: e.resume,
    alternates: { canonical: `/evenements/${e.slug}` },
    openGraph: { ...ogBase,
      title: e.titre,
      description: e.resume,
    },
  };
}

export default async function PageEvenement({ params }: Props) {
  const { slug } = await params;
  const e = await api<Evenement>(`/evenements/${slug}`);
  return (
    <>
      <JsonLd
        donnees={{
          "@type": "SportsEvent",
          name: e.titre,
          sport: "Basketball",
          description: e.resume,
          startDate: e.debut,
          endDate: e.fin ?? e.debut,
          eventStatus: "https://schema.org/EventScheduled",
          ...(e.image ? { image: [absolu(e.image.src)] } : {}),
          ...(e.lieu || e.ville
            ? { location: { "@type": "Place", name: e.lieu ?? e.ville, address: { "@type": "PostalAddress", addressLocality: e.ville } } }
            : {}),
          organizer: { "@type": "SportsOrganization", name: nomFederation, url: absolu("/") },
        }}
      />
      <EnTetePage surtitre={libelleTypeEvenement(e.type)} titre={e.titre}>
        <p className="mt-4 flex flex-wrap gap-x-5 gap-y-1 text-white/80">
          <span className="flex items-center gap-1.5">
            <CalendarDays className="size-4" aria-hidden />
            {dateSimple(e.debut)}
            {e.fin && e.fin !== e.debut && ` – ${dateSimple(e.fin)}`}
          </span>
          {(e.lieu || e.ville) && (
            <span className="flex items-center gap-1.5">
              <MapPin className="size-4" aria-hidden />
              {[e.lieu, e.ville].filter(Boolean).join(", ")}
            </span>
          )}
          {e.demo && (
            <span className="flex items-center gap-1.5">
              <BadgeDemo /> événement de démonstration
            </span>
          )}
        </p>
      </EnTetePage>
      <Conteneur className="max-w-3xl py-12">
        {e.image && (
          <Image
            src={e.image.src}
            alt=""
            width={e.image.largeur ?? 1200}
            height={e.image.hauteur ?? 800}
            unoptimized
            // Affiche en hauteur : montrée entière, à taille d'affiche, plutôt qu'étirée sur toute la colonne.
            className={`mb-8 w-full rounded-2xl ${(e.image.hauteur ?? 0) > (e.image.largeur ?? 0) ? "mx-auto max-w-md" : ""}`}
          />
        )}
        {e.resume && <p className="mb-6 text-xl text-encre-douce">{e.resume}</p>}
        <Corps blocs={e.description} />
        {e.lien && (
          <a href={e.lien} target="_blank" rel="noopener noreferrer" className="mt-8 inline-flex items-center gap-2 font-semibold text-vert hover:text-orange-fonce">
            En savoir plus <ExternalLink className="size-4" aria-hidden />
          </a>
        )}
      </Conteneur>
    </>
  );
}
