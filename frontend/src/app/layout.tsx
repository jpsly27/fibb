import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
import { Barlow, Barlow_Condensed } from "next/font/google";
import { BandeauDemo } from "@/components/BandeauDemo";
import { estDemo, nomFederation, ogBase, urlSite } from "@/lib/site";
import "./globals.css";

const barlow = Barlow({ variable: "--font-barlow", subsets: ["latin"], weight: ["400", "500", "600", "700"] });
const barlowCondensed = Barlow_Condensed({
  variable: "--font-barlow-condensed",
  subsets: ["latin"],
  weight: ["500", "600", "700", "800"],
  style: ["normal", "italic"],
});

const description =
  "Ligue d'Or, Ligue d'Argent, Ligue de Bronze, Ligue de Platine et Espoirs : résultats, classements, statistiques " +
  "et meilleurs joueurs, " +
  "sélections nationales et événements du basket ivoirien.";

export const metadata: Metadata = {
  metadataBase: new URL(urlSite),
  title: { default: `FIBB · ${nomFederation}`, template: "%s · FIBB" },
  description,
  applicationName: "FIBB",
  keywords: ["basket", "basketball", "Côte d'Ivoire", "FIBB", "championnat", "Ligue d'Or", "N1", "classement", "statistiques", "Éléphants"],
  openGraph: { ...ogBase, description },
  twitter: { card: "summary_large_image" },
  // Démo de refonte : pas d'indexation (SITE_DEMO=false au lancement officiel).
  robots: estDemo ? { index: false, follow: false } : { index: true, follow: true },
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#f06822",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="fr" className={`${barlow.variable} ${barlowCondensed.variable}`}>
      <body className="min-h-screen flex flex-col">
        <a
          href="#contenu"
          className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 bg-white px-3 py-2 rounded"
        >
          Aller au contenu
        </a>
        <BandeauDemo />
        {/* En-tête et pied du site public : (site)/layout.tsx ; barre du back-office : admin/(espace)/layout.tsx. */}
        {children}
      </body>
    </html>
  );
}
