import { api } from "@/lib/api";
import type { Classement, VueCompetition } from "@/lib/types";
import { Blason, carte, couleurs, Demo, imagePng, tailleCarte } from "@/lib/partage";
import { nomEquipe } from "@/lib/format";

export const alt = "Classement du championnat";
export const size = tailleCarte;
export const contentType = "image/png";

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const [vue, classement] = await Promise.all([
    api<VueCompetition>(`/competitions/${id}`),
    api<Classement>(`/competitions/${id}/classement`),
  ]);
  const c = vue.resume.competition;
  const lignes = (classement.groupes[0]?.lignes ?? []).slice(0, 6);
  const logos = await Promise.all(lignes.map((l) => imagePng(l.equipe.logo, 120)));
  const termine = vue.resume.matchsJoues >= vue.resume.matchsTotal && vue.resume.matchsTotal > 0;
  const etat = vue.resume.champion
    ? `Champion : ${vue.resume.champion.nom}`
    : termine
      ? "Saison terminée"
      : vue.resume.journeeCourante
        ? `Après la journée ${vue.resume.journeeCourante}`
        : "Saison à venir";

  return carte(
    <div style={{ display: "flex", width: "100%", alignItems: "center", gap: 48 }}>
      <div style={{ display: "flex", flexDirection: "column", width: 400, gap: 14 }}>
        <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 700, fontStyle: "italic", fontSize: 40, color: couleurs.orange }}>
          CLASSEMENT
        </div>
        <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 104, lineHeight: 0.9 }}>
          {c.nom.toUpperCase()}
        </div>
        <div style={{ display: "flex", fontSize: 30, color: "rgba(255,255,255,0.8)" }}>Saison {c.saisonId}</div>
        <div style={{ display: "flex", alignItems: "center", gap: 14, fontSize: 28, color: "rgba(255,255,255,0.7)" }}>
          {etat}
          {c.demo && <Demo />}
        </div>
      </div>
      <div style={{ display: "flex", flexDirection: "column", flex: 1, gap: 8 }}>
        <div style={{ display: "flex", fontSize: 22, color: "rgba(255,255,255,0.55)", padding: "0 18px" }}>
          <div style={{ display: "flex", width: 50 }}>#</div>
          <div style={{ display: "flex", flex: 1 }}>Équipe</div>
          <div style={{ display: "flex", width: 110, justifyContent: "flex-end" }}>V – D</div>
          <div style={{ display: "flex", width: 80, justifyContent: "flex-end" }}>Pts</div>
        </div>
        {lignes.map((l, i) => (
          <div
            key={l.equipe.id}
            style={{
              display: "flex",
              alignItems: "center",
              height: 62,
              padding: "0 18px",
              borderRadius: 14,
              background: i === 0 ? "rgba(240,104,34,0.25)" : "rgba(255,255,255,0.07)",
              fontSize: 30,
            }}
          >
            <div style={{ display: "flex", width: 50, fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 36 }}>{l.rang}</div>
            <div style={{ display: "flex", flex: 1, alignItems: "center", gap: 16 }}>
              <Blason equipe={l.equipe} logo={logos[i]} taille={44} />
              <div style={{ display: "flex", fontWeight: 600 }}>{nomEquipe(l.equipe)}</div>
            </div>
            <div style={{ display: "flex", width: 110, justifyContent: "flex-end", color: "rgba(255,255,255,0.85)" }}>
              {l.victoires} – {l.defaites}
            </div>
            <div style={{ display: "flex", width: 80, justifyContent: "flex-end", fontFamily: "Titre", fontWeight: 800, fontSize: 38 }}>
              {l.points}
            </div>
          </div>
        ))}
      </div>
    </div>,
    { surtitre: "Championnat" },
  );
}
