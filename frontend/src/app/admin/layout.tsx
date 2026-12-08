import type { Metadata } from "next";
import type { ReactNode } from "react";

// Back-office de saisie : jamais indexé, quel que soit SITE_DEMO.
export const metadata: Metadata = {
  title: { default: "Back-office", template: "%s · Back-office FIBB" },
  robots: { index: false, follow: false },
};

export default function MiseEnPageAdmin({ children }: { children: ReactNode }) {
  return children;
}
