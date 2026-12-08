import { api } from "@/lib/api";
import type { FicheEquipe } from "@/lib/types";
import { Blason, carte, couleurs, Demo, imagePng, tailleCarte } from "@/lib/partage";

export const alt = "Fiche de l'équipe";
export const size = tailleCarte;
export const contentType = "image/png";

export default async function Image({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  const f = await api<FicheEquipe>(`/equipes/${slug}`);
  const logo = await imagePng(f.equipe.logo, 400);
  const l = f.classement;
  const c = f.competition;
  // L'API donne la forme du plus récent au plus ancien : on l'affiche dans l'ordre chronologique.
  const forme = [...(l?.forme ?? [])].reverse();

  return carte(
    <div style={{ display: "flex", width: "100%", alignItems: "center", gap: 56 }}>
      <Blason equipe={f.equipe} logo={logo} taille={300} />
      <div style={{ display: "flex", flexDirection: "column", flex: 1, gap: 14 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 14, fontSize: 30, color: "rgba(255,255,255,0.8)" }}>
          {[c ? `${c.nom} ${c.saisonId}` : null, f.equipe.ville].filter(Boolean).join(" · ")}
          {f.equipe.demo && <Demo />}
        </div>
        <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 92, lineHeight: 0.92 }}>
          {(f.nomClub ?? f.equipe.nom).toUpperCase()}
        </div>
        {l && (
          <div style={{ display: "flex", alignItems: "flex-end", gap: 40, marginTop: 14 }}>
            <Chiffre valeur={`${l.rang}${l.rang === 1 ? "er" : "e"}`} libelle="au classement" accent />
            <Chiffre valeur={`${l.victoires}-${l.defaites}`} libelle="victoires-défaites" />
            <Chiffre valeur={String(l.points)} libelle="points" />
          </div>
        )}
        {forme.length > 0 && (
          <div style={{ display: "flex", alignItems: "center", gap: 10, marginTop: 10, fontSize: 24, color: "rgba(255,255,255,0.65)" }}>
            Forme
            {forme.map((r, i) => (
              <div
                key={i}
                style={{
                  display: "flex",
                  width: 44,
                  height: 44,
                  borderRadius: 10,
                  alignItems: "center",
                  justifyContent: "center",
                  fontFamily: "Titre",
                  fontWeight: 800,
                  fontSize: 28,
                  color: couleurs.blanc,
                  background: r === "V" ? couleurs.vert : "#b42318",
                }}
              >
                {r}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>,
    { surtitre: f.genre === "DAMES" ? "Équipe · Dames" : "Équipe · Hommes" },
  );
}

function Chiffre({ valeur, libelle, accent = false }: { valeur: string; libelle: string; accent?: boolean }) {
  return (
    <div style={{ display: "flex", flexDirection: "column" }}>
      <div
        style={{
          display: "flex",
          fontFamily: "Titre",
          fontWeight: 800,
          fontStyle: "italic",
          fontSize: 84,
          lineHeight: 1,
          color: accent ? couleurs.orange : couleurs.blanc,
        }}
      >
        {valeur}
      </div>
      <div style={{ display: "flex", fontSize: 24, color: "rgba(255,255,255,0.65)" }}>{libelle}</div>
    </div>
  );
}
