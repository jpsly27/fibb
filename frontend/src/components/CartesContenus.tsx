import Image from "next/image";
import Link from "next/link";
import { CalendarDays, MapPin, Play } from "lucide-react";
import type { ActualiteResume, EvenementResume, Video } from "@/lib/types";
import { dateSimple } from "@/lib/format";
import { BadgeDemo } from "./BandeauDemo";

const rubriques: Record<string, string> = {
  BAL: "BAL",
  WBLA: "WBLA",
  "3X3": "3x3",
  SELECTIONS: "Sélections",
  CHAMPIONNAT: "Championnat",
  FORMATION: "Formation",
  FEDERATION: "Fédération",
};

export function libelleRubrique(code?: string) {
  return code ? (rubriques[code] ?? code) : "Actualité";
}

const typesEvenement: Record<string, string> = {
  BAL: "BAL",
  TROIS_X_TROIS: "3x3",
  NATIONAL: "National",
  INTERNATIONAL: "International",
};

export function libelleTypeEvenement(type: string) {
  return typesEvenement[type] ?? type.replaceAll("_", " ").toLowerCase();
}

export function CarteActualite({ actualite, grande = false }: { actualite: ActualiteResume; grande?: boolean }) {
  return (
    <Link href={`/actualites/${actualite.slug}`} className="revele group flex h-full flex-col">
      <div className={`relative overflow-hidden rounded-xl bg-surface-douce ${grande ? "aspect-[16/10]" : "aspect-[16/10]"}`}>
        {actualite.image ? (
          <Image
            src={actualite.image.src}
            alt=""
            fill
            unoptimized
            sizes="(min-width: 1024px) 33vw, 100vw"
            className="object-cover transition duration-500 group-hover:scale-105"
          />
        ) : (
          <div className="absolute inset-0 bg-[linear-gradient(135deg,var(--orange),var(--orange-fonce))]" />
        )}
        <span className="titre absolute left-3 top-3 rounded-md bg-white/95 px-2 py-0.5 text-sm font-bold text-orange-fonce">
          {libelleRubrique(actualite.rubrique)}
        </span>
      </div>
      <p className="mt-3 text-xs text-encre-douce">
        {dateSimple(actualite.publieLe)} {actualite.demo && <BadgeDemo className="ml-1" />}
      </p>
      <h3
        className={`mt-1 font-bold leading-snug group-hover:text-orange-fonce ${grande ? "titre text-3xl italic" : "text-lg"}`}
      >
        {actualite.titre}
      </h3>
      {grande && actualite.chapo && <p className="mt-2 line-clamp-3 text-encre-douce">{actualite.chapo}</p>}
    </Link>
  );
}

export function CarteEvenement({ evenement }: { evenement: EvenementResume }) {
  return (
    <Link
      href={`/evenements/${evenement.slug}`}
      className="revele group relative flex min-h-64 flex-col justify-end overflow-hidden rounded-xl bg-nuit p-5 text-white"
    >
      {evenement.image ? (
        <Image
          src={evenement.image.src}
          alt=""
          fill
          unoptimized
          sizes="(min-width: 1024px) 33vw, 100vw"
          className="object-cover opacity-55 transition duration-500 group-hover:scale-105 group-hover:opacity-45"
        />
      ) : (
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_80%_20%,rgba(240,104,34,0.6),transparent_60%)]" />
      )}
      <div className="absolute inset-0 bg-gradient-to-t from-nuit via-nuit/40 to-transparent" />
      <div className="relative">
        <p className="flex items-center gap-2">
          <span className="titre rounded bg-orange px-2 py-0.5 text-sm font-bold text-nuit">{libelleTypeEvenement(evenement.type)}</span>
          {evenement.demo && <BadgeDemo />}
        </p>
        <h3 className="titre mt-2 text-3xl font-extrabold italic">{evenement.titre}</h3>
        <p className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-sm text-white/80">
          <span className="flex items-center gap-1.5">
            <CalendarDays className="size-4" aria-hidden />
            {dateSimple(evenement.debut)}
          </span>
          {(evenement.lieu || evenement.ville) && (
            <span className="flex items-center gap-1.5">
              <MapPin className="size-4" aria-hidden />
              {[evenement.lieu, evenement.ville].filter(Boolean).join(", ")}
            </span>
          )}
        </p>
      </div>
    </Link>
  );
}

export function CarteVideo({ video }: { video: Video }) {
  const vignette = video.vignette?.src ?? (video.youtubeId ? `https://i.ytimg.com/vi/${video.youtubeId}/hqdefault.jpg` : undefined);
  return (
    <a
      href={video.youtubeId ? `https://www.youtube.com/watch?v=${video.youtubeId}` : "#"}
      target="_blank"
      rel="noopener noreferrer"
      className="revele group block"
    >
      <div className="relative aspect-video overflow-hidden rounded-xl bg-nuit">
        {vignette && (
          <Image src={vignette} alt="" fill unoptimized sizes="(min-width: 1024px) 25vw, 50vw" className="object-cover opacity-90 transition group-hover:scale-105" />
        )}
        <span className="absolute inset-0 flex items-center justify-center">
          <span className="flex size-14 items-center justify-center rounded-full bg-orange-fonce/95 text-white shadow-xl transition group-hover:scale-110">
            <Play className="ml-1 size-6" aria-hidden />
          </span>
        </span>
      </div>
      <p className="mt-2 line-clamp-2 font-semibold group-hover:text-orange-fonce">{video.titre}</p>
      <p className="text-xs text-encre-douce">{dateSimple(video.publieLe)}</p>
    </a>
  );
}
