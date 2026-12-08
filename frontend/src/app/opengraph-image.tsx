import { carte, couleurs, tailleCarte } from "@/lib/partage";

export const alt = "FIBB · Fédération Ivoirienne de Basket-Ball";
export const size = tailleCarte;
export const contentType = "image/png";

/** Carte par défaut : accueil et pages sans carte propre. */
export default async function Image() {
  return carte(
    <div style={{ display: "flex", width: "100%", alignItems: "center", justifyContent: "space-between" }}>
      <div style={{ display: "flex", flexDirection: "column", gap: 22, width: 830 }}>
        <div style={{ display: "flex", flexDirection: "column", fontFamily: "Titre", fontWeight: 800, fontStyle: "italic", fontSize: 88, lineHeight: 0.95 }}>
          <div style={{ display: "flex" }}>LE BASKET IVOIRIEN,</div>
          <div style={{ display: "flex", color: couleurs.orange }}>MATCH APRÈS MATCH</div>
        </div>
        <div style={{ display: "flex", fontSize: 32, color: "rgba(255,255,255,0.8)", lineHeight: 1.3 }}>
          Scores, classements et meilleurs joueurs des Ligues d&apos;Or, d&apos;Argent, de Bronze et de Platine.
        </div>
      </div>
      {/* Ballon stylisé */}
      <div
        style={{
          display: "flex",
          width: 250,
          height: 250,
          borderRadius: 250,
          backgroundImage: "radial-gradient(circle at 35% 30%, #ff9a5a, #f06822 45%, #9a3a0c)",
          boxShadow: "0 40px 80px rgba(0,0,0,0.5)",
          position: "relative",
          overflow: "hidden",
        }}
      >
        <div style={{ position: "absolute", left: 121, top: 0, width: 8, height: 250, background: "rgba(20,10,5,0.75)" }} />
        <div style={{ position: "absolute", left: 0, top: 121, width: 250, height: 8, background: "rgba(20,10,5,0.75)" }} />
        <div style={{ position: "absolute", left: -135, top: 18, width: 214, height: 214, borderRadius: 214, border: "8px solid rgba(20,10,5,0.75)" }} />
        <div style={{ position: "absolute", left: 171, top: 18, width: 214, height: 214, borderRadius: 214, border: "8px solid rgba(20,10,5,0.75)" }} />
      </div>
    </div>,
  );
}
