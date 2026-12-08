import { api } from "@/lib/api";
import type { Evenement } from "@/lib/types";
import { cartePhoto, tailleCarte } from "@/lib/partage";
import { libelleTypeEvenement } from "@/components/CartesContenus";
import { dateSimple } from "@/lib/format";

export const alt = "Événement";
export const size = tailleCarte;
export const contentType = "image/jpeg";

export default async function Image({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  const e = await api<Evenement>(`/evenements/${slug}`);
  const dates = e.debut ? `${dateSimple(e.debut)}${e.fin && e.fin !== e.debut ? ` – ${dateSimple(e.fin)}` : ""}` : undefined;
  return cartePhoto({
    photo: e.image?.src,
    surtitre: `Événement · ${libelleTypeEvenement(e.type)}`,
    titre: e.titre,
    ligne: [dates, e.lieu ?? e.ville].filter(Boolean).join(" · "),
    demo: e.demo,
  });
}
