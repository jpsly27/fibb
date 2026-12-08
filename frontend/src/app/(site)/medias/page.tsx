import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { api } from "@/lib/api";
import type { AlbumResume, Page, Video } from "@/lib/types";
import { CarteVideo } from "@/components/CartesContenus";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur, Vide } from "@/components/Section";
import { dateSimple } from "@/lib/format";

export const metadata: Metadata = { title: "FIBB TV et photothèque" };

export default async function PageMedias({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page } = await searchParams;
  const numero = Math.max(0, Number(page) || 0);
  const [videos, albums] = await Promise.all([
    api<Page<Video>>(`/videos?page=${numero}&taille=12`),
    api<AlbumResume[]>("/albums"),
  ]);
  return (
    <>
      <EnTetePage surtitre="Vidéos et photos" titre="FIBB TV" />
      <Conteneur className="py-12">
        {videos.elements.length === 0 ? (
          <Vide>Aucune vidéo.</Vide>
        ) : (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {videos.elements.map((v) => (
              <CarteVideo key={v.id} video={v} />
            ))}
          </div>
        )}
        {videos.pages > 1 && (
          <nav aria-label="Pagination" className="mt-10 flex justify-center gap-4">
            {numero > 0 && (
              <Link href={`?page=${numero - 1}`} className="rounded-full px-5 py-2 font-semibold ring-1 ring-ligne hover:ring-orange">
                ← Plus récentes
              </Link>
            )}
            {numero + 1 < videos.pages && (
              <Link href={`?page=${numero + 1}`} className="rounded-full px-5 py-2 font-semibold ring-1 ring-ligne hover:ring-orange">
                Plus anciennes →
              </Link>
            )}
          </nav>
        )}

        {albums.length > 0 && (
          <section className="mt-16">
            <h2 className="titre mb-5 text-4xl font-extrabold italic">Photothèque</h2>
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {albums.map((a) => (
                <Link key={a.id} href={`/medias/albums/${a.slug}`} className="group block">
                  <div className="relative aspect-[4/3] overflow-hidden rounded-xl bg-surface-douce">
                    {a.couverture && (
                      <Image src={a.couverture.vignette ?? a.couverture.src} alt="" fill unoptimized sizes="25vw" className="object-cover transition group-hover:scale-105" />
                    )}
                    <span className="absolute bottom-2 right-2 rounded-md bg-nuit/80 px-2 py-0.5 text-xs text-white">
                      {a.nombrePhotos} photos
                    </span>
                  </div>
                  <p className="mt-2 font-semibold group-hover:text-orange-fonce">{a.titre}</p>
                  <p className="text-xs text-encre-douce">{dateSimple(a.publieLe)}</p>
                </Link>
              ))}
            </div>
          </section>
        )}
      </Conteneur>
    </>
  );
}
