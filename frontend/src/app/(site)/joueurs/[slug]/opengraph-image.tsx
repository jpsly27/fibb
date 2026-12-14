import { api } from "@/lib/api";
import type { FicheJoueur } from "@/lib/types";
import { carte, couleurs, Demo, imagePng, tailleCarte } from "@/lib/partage";
import { nombre } from "@/lib/format";

export const alt = "Fiche du joueur";
export const size = tailleCarte;
export const contentType = "image/png";

export default async function Image({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  const f = await api<FicheJoueur>(`/joueurs/${slug}`);
  const j = f.joueur;
  const s = f.saisons[0];
  const photo = await imagePng(j.photo, 520);
  const initiales = j.nom
    .split(/\s+/)
    .filter(Boolean)
    .map((m) => m[0])
    .slice(-2)
    .join("")
    .toUpperCase();
  const equipe = f.equipeActuelle?.nomClub ?? f.equipeActuelle?.nom;

  return carte(
    <div style={{ display: "flex", width: "100%", alignItems: "center", gap: 56 }}>
      <div
        style={{
          display: "flex",
          width: 300,
          height: 300,
          borderRadius: 300,
          overflow: "hidden",
          alignItems: "center",
          justifyContent: "center",
          background: couleurs.vert,
          border: `6px solid ${couleurs.orange}`,
          fontFamily: "Titre",
          fontWeight: 800,
          fontStyle: "italic",
          fontSize: 120,
        }}
      >
        {photo ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img src={photo} alt="" width={300} height={300} style={{ objectFit: "cover", objectPosition: "top" }} />
        ) : (
          initiales
        )}
      </div>
      <div style={{ display: "flex", flexDirection: "column", flex: 1, gap: 12 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 14, fontSize: 30, color: "rgba(255,255,255,0.8)" }}>
          {[j.poste, equipe].filter(Boolean).join(" · ")}
          {j.demo && <Demo />}
        </div>
        <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 88, lineHeight: 0.92 }}>
          {j.nom.toUpperCase()}
        </div>
        {s?.moyennes && (
          <div style={{ display: "flex", flexDirection: "column", gap: 10, marginTop: 16 }}>
            <div style={{ display: "flex", gap: 16 }}>
              <Stat valeur={nombre(s.moyennes.points)} libelle="points" accent />
              {(s.totaux?.matchsDetailles ?? 0) > 0 ? (
                <>
                  <Stat valeur={nombre(s.moyennes.rebonds)} libelle="rebonds" />
                  <Stat valeur={nombre(s.moyennes.passes)} libelle="passes" />
                  <Stat valeur={nombre(s.moyennes.evaluation)} libelle="évaluation" />
                </>
              ) : (
                <Stat valeur={String(s.totaux?.matchs ?? 0)} libelle="matchs" />
              )}
            </div>
            <div style={{ display: "flex", fontSize: 24, color: "rgba(255,255,255,0.6)" }}>
              Moyennes par match · {s.competition.nom} {s.competition.saisonId}
            </div>
          </div>
        )}
      </div>
    </div>,
    { surtitre: "Joueur" },
  );
}

function Stat({ valeur, libelle, accent = false }: { valeur: string; libelle: string; accent?: boolean }) {
  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        width: 150,
        padding: "14px 18px",
        borderRadius: 16,
        background: accent ? "rgba(240,104,34,0.25)" : "rgba(255,255,255,0.08)",
      }}
    >
      <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 64, lineHeight: 1 }}>{valeur}</div>
      <div style={{ display: "flex", fontSize: 22, color: "rgba(255,255,255,0.7)" }}>{libelle}</div>
    </div>
  );
}
