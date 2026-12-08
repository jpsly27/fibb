import { api } from "@/lib/api";
import type { Actualite } from "@/lib/types";
import { cartePhoto, tailleCarte } from "@/lib/partage";
import { libelleRubrique } from "@/components/CartesContenus";
import { dateSimple } from "@/lib/format";

export const alt = "Actualité de la FIBB";
export const size = tailleCarte;
export const contentType = "image/jpeg";

export default async function Image({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  const a = await api<Actualite>(`/actualites/${slug}`);
  return cartePhoto({
    photo: a.image?.src,
    surtitre: `Actualité · ${libelleRubrique(a.rubrique)}`,
    titre: a.titre,
    ligne: dateSimple(a.publieLe),
    demo: a.demo,
  });
}
