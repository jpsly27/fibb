import { api } from "@/lib/api";
import type { FicheMatch } from "@/lib/types";
import { Blason, carte, couleurs, Demo, imagePng, tailleCarte } from "@/lib/partage";
import { heure, jourLong, nomEquipe } from "@/lib/format";

export const alt = "Score du match";
export const size = tailleCarte;
export const contentType = "image/png";

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const f = await api<FicheMatch>(`/matchs/${id}`);
  const m = f.match;
  const joue = m.statut === "TERMINE" || m.statut === "FORFAIT";
  const [logoDom, logoExt] = await Promise.all([imagePng(m.domicile.logo), imagePng(m.exterieur.logo)]);
  const contexte = [
    f.competition?.nom ?? m.competitionNom,
    f.competition?.saisonId,
    m.journee ? `journée ${m.journee}` : (m.libelle ?? m.phaseLibelle),
  ]
    .filter(Boolean)
    .join(" · ");

  const equipe = (e: typeof m.domicile, logo: string | null, gagnant: boolean) => (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", width: 340, gap: 18 }}>
      <Blason equipe={e} logo={logo} taille={170} />
      <div
        style={{
          display: "flex",
          fontFamily: "Titre",
          fontWeight: 800,
          fontStyle: "italic",
          fontSize: 64,
          lineHeight: 1,
          color: !joue || gagnant ? couleurs.blanc : "rgba(255,255,255,0.55)",
        }}
      >
        {nomEquipe(e).toUpperCase()}
      </div>
    </div>
  );

  const score = (v: number | undefined, gagnant: boolean) => (
    <div style={{ display: "flex", color: gagnant ? couleurs.blanc : "rgba(255,255,255,0.45)" }}>{v}</div>
  );

  return carte(
    <div style={{ display: "flex", flexDirection: "column", width: "100%", justifyContent: "center", gap: 26 }}>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "center", gap: 16, fontSize: 30, color: "rgba(255,255,255,0.8)" }}>
        {contexte}
        {m.demo && <Demo />}
      </div>
      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
        {equipe(m.domicile, logoDom, m.vainqueurId === m.domicile.id)}
        <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 6 }}>
          {joue ? (
            <div style={{ display: "flex", alignItems: "center", gap: 26, fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 150, lineHeight: 1 }}>
              {score(m.scoreDomicile, m.vainqueurId === m.domicile.id)}
              <div style={{ display: "flex", fontSize: 80, color: "rgba(255,255,255,0.4)" }}>–</div>
              {score(m.scoreExterieur, m.vainqueurId === m.exterieur.id)}
            </div>
          ) : (
            <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 110, lineHeight: 1 }}>
              {m.statut === "REPORTE" ? "REPORTÉ" : heure(m.dateHeure)}
            </div>
          )}
          <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 700, fontSize: 32, color: couleurs.orange }}>
            {joue
              ? m.statut === "FORFAIT"
                ? "VICTOIRE PAR FORFAIT"
                : m.prolongations
                  ? "FINAL · APRÈS PROLONGATION"
                  : "FINAL"
              : jourLong(m.dateHeure).toUpperCase()}
          </div>
        </div>
        {equipe(m.exterieur, logoExt, m.vainqueurId === m.exterieur.id)}
      </div>
    </div>,
    { surtitre: "Feuille de match" },
  );
}
