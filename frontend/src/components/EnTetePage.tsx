import type { ReactNode } from "react";
import { Conteneur } from "./Section";

export function EnTetePage({ surtitre, titre, children }: { surtitre?: string; titre: ReactNode; children?: ReactNode }) {
  return (
    <section className="relative overflow-hidden bg-nuit pb-10 pt-12 text-white">
      <div aria-hidden className="absolute inset-0 bg-[radial-gradient(ellipse_50%_90%_at_100%_0%,rgba(240,104,34,0.35),transparent_60%)]" />
      <Conteneur className="relative">
        {surtitre && <p className="titre text-sm font-semibold tracking-wider text-orange">{surtitre}</p>}
        <h1 className="titre mt-2 text-6xl font-extrabold italic md:text-7xl">{titre}</h1>
        {children}
      </Conteneur>
    </section>
  );
}
