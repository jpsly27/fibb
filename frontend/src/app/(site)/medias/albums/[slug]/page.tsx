import type { Metadata } from "next";
import { ogBase } from "@/lib/site";
import Image from "next/image";
import { api } from "@/lib/api";
import type { Album } from "@/lib/types";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur } from "@/components/Section";
import { dateSimple } from "@/lib/format";

type Props = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const a = await api<Album>(`/albums/${slug}`);
  const description = a.description ?? `Photothèque de la FIBB : ${a.titre} (${a.nombrePhotos} photos).`;
  return {
    title: a.titre,
    description,
    openGraph: { ...ogBase,
      title: a.titre,
      description,
      ...(a.couverture ? { images: [{ url: a.couverture.src, width: a.couverture.largeur, height: a.couverture.hauteur }] } : {}),
    },
  };
}

export default async function PageAlbum({ params }: Props) {
  const { slug } = await params;
  const a = await api<Album>(`/albums/${slug}`);
  return (
    <>
      <EnTetePage surtitre={`Photothèque · ${dateSimple(a.publieLe)}`} titre={a.titre}>
        {a.description && <p className="mt-4 max-w-2xl text-white/75">{a.description}</p>}
      </EnTetePage>
      <Conteneur className="py-12">
        <div className="columns-1 gap-4 sm:columns-2 lg:columns-3">
          {a.photos.map((p, i) => (
            <a key={i} href={p.src} target="_blank" rel="noopener noreferrer" className="mb-4 block break-inside-avoid">
              <Image
                src={p.vignette ?? p.src}
                alt={`${a.titre}, photo ${i + 1}`}
                width={p.largeur ?? 800}
                height={p.hauteur ?? 600}
                unoptimized
                className="w-full rounded-xl"
              />
            </a>
          ))}
        </div>
      </Conteneur>
    </>
  );
}
