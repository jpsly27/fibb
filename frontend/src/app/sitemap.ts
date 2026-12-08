import type { MetadataRoute } from "next";
import { apiOuNull } from "@/lib/api";
import type {
  ActualiteResume,
  AlbumResume,
  EvenementResume,
  Page,
  ResumeCompetition,
  Saison,
  Selection,
  VueCompetition,
} from "@/lib/types";
import { absolu } from "@/lib/site";

// Recalculé au plus une fois par heure : les résultats sont saisis chaque semaine.
export const revalidate = 3600;

type Entree = MetadataRoute.Sitemap[number];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const entree = (chemin: string, priorite: number, frequence: Entree["changeFrequency"], date?: string): Entree => ({
    url: absolu(chemin),
    priority: priorite,
    changeFrequency: frequence,
    ...(date ? { lastModified: new Date(date) } : {}),
  });

  const fixes: Entree[] = [
    entree("/", 1, "daily"),
    entree("/championnats", 0.9, "weekly"),
    entree("/resultats", 0.9, "daily"),
    entree("/selections", 0.7, "monthly"),
    entree("/evenements", 0.7, "weekly"),
    entree("/actualites", 0.8, "daily"),
    entree("/medias", 0.5, "weekly"),
    entree("/federation", 0.4, "yearly"),
  ];

  const saisons = (await apiOuNull<Saison[]>("/saisons")) ?? [];
  const competitions = (
    await Promise.all(saisons.map((s) => apiOuNull<ResumeCompetition[]>(`/competitions?saison=${s.id}`)))
  ).flatMap((l) => l ?? []);
  const courante = saisons.find((s) => s.courante)?.id;
  const onglets = ["", "/calendrier", "/statistiques", "/leaders", "/records"];
  const pagesCompetitions = competitions.flatMap((r) => {
    const enCours = r.competition.saisonId === courante;
    return onglets.map((o) =>
      entree(`/championnats/${r.competition.id}${o}`, enCours ? (o ? 0.7 : 0.8) : 0.4, enCours ? "weekly" : "yearly"),
    );
  });

  // Équipes engagées dans les compétitions de la saison en cours.
  const vues = await Promise.all(
    competitions
      .filter((r) => r.competition.saisonId === courante)
      .map((r) => apiOuNull<VueCompetition>(`/competitions/${r.competition.id}`)),
  );
  const equipes = [...new Set(vues.flatMap((v) => v?.equipes.map((e) => e.equipe.slug) ?? []))].map((slug) =>
    entree(`/equipes/${slug}`, 0.6, "weekly"),
  );

  const actualites: ActualiteResume[] = [];
  for (let page = 0, pages = 1; page < pages && page < 50; page++) {
    const p = await apiOuNull<Page<ActualiteResume>>(`/actualites?page=${page}&taille=48`);
    if (!p) break;
    actualites.push(...p.elements);
    pages = p.pages;
  }

  const [evenements, selections, albums] = await Promise.all([
    apiOuNull<EvenementResume[]>("/evenements"),
    apiOuNull<Selection[]>("/selections"),
    apiOuNull<AlbumResume[]>("/albums"),
  ]);

  return [
    ...fixes,
    ...pagesCompetitions,
    ...equipes,
    ...actualites.map((a) => entree(`/actualites/${a.slug}`, 0.6, "yearly", a.publieLe)),
    ...(evenements ?? []).map((e) => entree(`/evenements/${e.slug}`, 0.6, "monthly")),
    ...(selections ?? []).map((s) => entree(`/selections/${s.id}`, 0.6, "monthly")),
    ...(albums ?? []).map((a) => entree(`/medias/albums/${a.slug}`, 0.3, "yearly", a.publieLe)),
  ];
}
