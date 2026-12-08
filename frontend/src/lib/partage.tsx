import { readFile } from "node:fs/promises";
import { join } from "node:path";
import type { ReactNode } from "react";
import { ImageResponse } from "next/og";
import { API } from "@/lib/api";
import type { EquipeRef } from "@/lib/types";
import { sigleEquipe, teinteEquipe } from "@/components/LogoEquipe";

// Cartes de partage (aperçu d'un lien sur WhatsApp, Facebook, X…) : 1200 × 630, couleurs et polices du site.

export const tailleCarte = { width: 1200, height: 630 };

export const couleurs = {
  orange: "#f06822",
  orangeFonce: "#c33301",
  vert: "#006837",
  nuit: "#0c1411",
  blanc: "#ffffff",
};

const fontes = join(process.cwd(), "node_modules", "@fontsource");
let polices: Promise<NonNullable<ConstructorParameters<typeof ImageResponse>[1]>["fonts"]> | null = null;

function chargerPolices() {
  polices ??= Promise.all([
    readFile(join(fontes, "barlow-condensed", "files", "barlow-condensed-latin-700-italic.woff")),
    readFile(join(fontes, "barlow-condensed", "files", "barlow-condensed-latin-800-italic.woff")),
    readFile(join(fontes, "barlow-condensed", "files", "barlow-condensed-latin-700-normal.woff")),
    readFile(join(fontes, "barlow", "files", "barlow-latin-500-normal.woff")),
    readFile(join(fontes, "barlow", "files", "barlow-latin-600-normal.woff")),
  ]).then(([c700i, c800i, c700, b500, b600]) => [
    { name: "Titre", data: c700i, weight: 700 as const, style: "italic" as const },
    { name: "Titre", data: c800i, weight: 800 as const, style: "italic" as const },
    { name: "Titre", data: c700, weight: 700 as const, style: "normal" as const },
    { name: "Texte", data: b500, weight: 500 as const, style: "normal" as const },
    { name: "Texte", data: b600, weight: 600 as const, style: "normal" as const },
  ]);
  return polices;
}

let logo: Promise<string> | null = null;

function logoFibb() {
  logo ??= readFile(join(process.cwd(), "public", "logo-fibb.png")).then((b) => `data:image/png;base64,${b.toString("base64")}`);
  return logo;
}

/**
 * Image servie par l'API (/media/…, en WebP), convertie en PNG : le moteur des cartes ne lit pas le WebP.
 * Renvoie null si l'image est absente ou illisible (la carte affiche alors des initiales).
 */
export async function imagePng(src?: string, largeur = 320): Promise<string | null> {
  if (!src) return null;
  try {
    const reponse = await fetch(src.startsWith("http") ? src : `${API}${src}`, { next: { revalidate: 86400 } });
    if (!reponse.ok) return null;
    const sharp = (await import("sharp")).default;
    const png = await sharp(Buffer.from(await reponse.arrayBuffer()))
      .resize({ width: largeur, height: largeur, fit: "inside", withoutEnlargement: true })
      .png()
      .toBuffer();
    return `data:image/png;base64,${png.toString("base64")}`;
  } catch (e) {
    console.warn(`Carte de partage : image ${src} ignorée`, e);
    return null;
  }
}

/** Logo d'équipe (ou pastille avec son sigle), sur fond blanc rond. */
export function Blason({ equipe, logo, taille }: { equipe: EquipeRef; logo: string | null; taille: number }) {
  if (logo) {
    return (
      <div
        style={{
          display: "flex",
          width: taille,
          height: taille,
          borderRadius: taille,
          background: couleurs.blanc,
          alignItems: "center",
          justifyContent: "center",
          overflow: "hidden",
        }}
      >
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src={logo} alt="" width={taille * 0.84} height={taille * 0.84} style={{ objectFit: "contain" }} />
      </div>
    );
  }
  return (
    <div
      style={{
        display: "flex",
        width: taille,
        height: taille,
        borderRadius: taille,
        background: teinteEquipe(equipe),
        color: couleurs.blanc,
        alignItems: "center",
        justifyContent: "center",
        fontFamily: "Titre",
        fontWeight: 800,
        fontStyle: "italic",
        fontSize: taille * 0.38,
      }}
    >
      {sigleEquipe(equipe)}
    </div>
  );
}

/** Pastille « DÉMO » : les données inventées restent signalées jusque dans l'aperçu. */
export function Demo() {
  return (
    <div
      style={{
        display: "flex",
        background: "#fde68a",
        color: couleurs.nuit,
        borderRadius: 8,
        padding: "4px 12px",
        fontFamily: "Texte",
        fontWeight: 600,
        fontSize: 22,
      }}
    >
      DÉMO
    </div>
  );
}

/**
 * Fond nuit, halos orange et vert, logo de la fédération et bande aux couleurs nationales. Avec `fond` (photo d'un
 * article ou d'un événement), la photo occupe toute la carte sous un dégradé sombre qui garde le texte lisible.
 */
export async function carte(contenu: ReactNode, { surtitre, fond }: { surtitre?: string; fond?: string | null } = {}) {
  const [fonts, src] = await Promise.all([chargerPolices(), logoFibb()]);
  return new ImageResponse(
    (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          position: "relative",
          width: "100%",
          height: "100%",
          background: couleurs.nuit,
          backgroundImage:
            "radial-gradient(ellipse 60% 70% at 92% 0%, rgba(240,104,34,0.45), transparent 70%), radial-gradient(ellipse 55% 60% at 0% 100%, rgba(0,104,55,0.55), transparent 70%)",
          color: couleurs.blanc,
          fontFamily: "Texte",
        }}
      >
        {fond && (
          // eslint-disable-next-line @next/next/no-img-element
          <img src={fond} alt="" width={1200} height={630} style={{ position: "absolute", top: 0, left: 0, width: 1200, height: 630, objectFit: "cover" }} />
        )}
        {fond && (
          <div
            style={{
              display: "flex",
              position: "absolute",
              top: 0,
              left: 0,
              width: 1200,
              height: 630,
              backgroundImage: "linear-gradient(to top, rgba(12,20,17,0.97) 0%, rgba(12,20,17,0.8) 38%, rgba(12,20,17,0.15) 70%, rgba(12,20,17,0.55) 100%)",
            }}
          />
        )}
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", padding: "36px 56px 0" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 20 }}>
            <div style={{ display: "flex", background: couleurs.blanc, borderRadius: 12, padding: "8px 12px" }}>
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img src={src} alt="" width={121} height={60} />
            </div>
            {surtitre && (
              <div style={{ display: "flex", fontFamily: "Titre", fontWeight: 700, fontStyle: "italic", fontSize: 34, color: couleurs.orange }}>
                {surtitre.toUpperCase()}
              </div>
            )}
          </div>
          <div style={{ display: "flex", fontSize: 22, color: "rgba(255,255,255,0.6)" }}>Concept de refonte — démo</div>
        </div>
        <div style={{ display: "flex", flex: 1, padding: "0 56px" }}>{contenu}</div>
        <div style={{ display: "flex", height: 14 }}>
          <div style={{ display: "flex", flex: 1, background: couleurs.orange }} />
          <div style={{ display: "flex", flex: 1, background: couleurs.blanc }} />
          <div style={{ display: "flex", flex: 1, background: couleurs.vert }} />
        </div>
      </div>
    ),
    { ...tailleCarte, fonts },
  );
}

/** Les cartes à photo pèsent lourd en PNG : en JPEG elles restent sous la limite des aperçus WhatsApp (~300 Ko). */
export async function enJpeg(image: ImageResponse) {
  const sharp = (await import("sharp")).default;
  const jpeg = await sharp(Buffer.from(await image.arrayBuffer())).jpeg({ quality: 80, mozjpeg: true }).toBuffer();
  return new Response(new Uint8Array(jpeg), {
    headers: { "content-type": "image/jpeg", "cache-control": "public, max-age=3600, stale-while-revalidate=86400" },
  });
}

/** Carte d'un article ou d'un événement : photo en fond, titre et date en bas. */
export async function cartePhoto({
  photo,
  surtitre,
  titre,
  ligne,
  demo = false,
}: {
  photo?: string;
  surtitre: string;
  titre: string;
  ligne?: string;
  demo?: boolean;
}) {
  const fond = await imagePng(photo, 1200);
  const court = titre.length > 95 ? `${titre.slice(0, 92).replace(/\s+\S*$/, "")}…` : titre;
  return enJpeg(
    await carte(
      <div style={{ display: "flex", flexDirection: "column", justifyContent: "flex-end", width: "100%", paddingBottom: 40, gap: 14 }}>
        <div
          style={{
            display: "flex",
            fontFamily: "Titre",
            fontWeight: 800,
            fontStyle: "italic",
            fontSize: court.length > 60 ? 62 : 76,
            lineHeight: 0.95,
          }}
        >
          {court.toUpperCase()}
        </div>
        {(ligne || demo) && (
          <div style={{ display: "flex", alignItems: "center", gap: 14, fontSize: 28, color: "rgba(255,255,255,0.85)" }}>
            {ligne}
            {demo && <Demo />}
          </div>
        )}
      </div>,
      { surtitre, fond },
    ),
  );
}
