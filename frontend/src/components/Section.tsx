import Link from "next/link";
import type { ReactNode } from "react";
import { ArrowRight } from "lucide-react";

export function TitreSection({
  surtitre,
  titre,
  lien,
  libelleLien = "Tout voir",
  clair = false,
}: {
  surtitre?: string;
  titre: ReactNode;
  lien?: string;
  libelleLien?: string;
  clair?: boolean;
}) {
  return (
    <div className="revele mb-6 flex flex-wrap items-end justify-between gap-3">
      <div>
        {surtitre && (
          <p className={`titre text-sm font-semibold tracking-wider ${clair ? "text-orange" : "text-orange-fonce"}`}>
            {surtitre}
          </p>
        )}
        <h2 className={`titre mt-1 text-4xl font-extrabold italic md:text-5xl ${clair ? "text-white" : "text-encre"}`}>
          {titre}
        </h2>
      </div>
      {lien && (
        <Link
          href={lien}
          className={`titre inline-flex items-center gap-1.5 text-lg font-semibold ${
            clair ? "text-white hover:text-orange" : "text-vert hover:text-orange-fonce"
          }`}
        >
          {libelleLien} <ArrowRight className="size-4" aria-hidden />
        </Link>
      )}
    </div>
  );
}

export function Conteneur({ children, className = "" }: { children: ReactNode; className?: string }) {
  return <div className={`mx-auto max-w-7xl px-4 ${className}`}>{children}</div>;
}

export function Vide({ children }: { children: ReactNode }) {
  return (
    <p className="rounded-xl border border-dashed border-ligne-forte bg-surface-douce px-4 py-8 text-center text-encre-douce">
      {children}
    </p>
  );
}
