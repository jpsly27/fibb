import type { Metadata } from "next";
import Image from "next/image";
import { Mail, MapPin, Phone } from "lucide-react";
import { apiOuNull } from "@/lib/api";
import type { MembreOrganisation, PageInstitutionnelle } from "@/lib/types";
import { Corps } from "@/components/Corps";
import { EnTetePage } from "@/components/EnTetePage";
import { Conteneur } from "@/components/Section";

export const metadata: Metadata = { title: "La Fédération" };

const libellesGroupes: Record<string, string> = {
  COMITE_DIRECTEUR: "Comité directeur",
  DIRECTION_TECHNIQUE: "Direction technique et compétitions",
  CONSEILLERS: "Conseillers",
};

export default async function PageFederation() {
  const [presentation, president, organisation] = await Promise.all([
    apiOuNull<PageInstitutionnelle>("/pages/presentation"),
    apiOuNull<PageInstitutionnelle>("/pages/mot-du-president"),
    apiOuNull<MembreOrganisation[]>("/organisation"),
  ]);
  const groupes = new Map<string, MembreOrganisation[]>();
  for (const m of organisation ?? []) {
    const g = m.groupe ? (libellesGroupes[m.groupe] ?? m.groupe) : "Bureau fédéral";
    groupes.set(g, [...(groupes.get(g) ?? []), m]);
  }
  return (
    <>
      <EnTetePage surtitre="FIBB" titre="La Fédération" />
      <Conteneur className="py-12">
        <nav aria-label="Sections" className="mb-10 flex flex-wrap gap-2">
          {[
            ["#presentation", "Présentation"],
            ["#president", "Le président"],
            ["#organisation", "Organisation"],
            ["#contact", "Contact"],
          ].map(([href, libelle]) => (
            <a key={href} href={href} className="titre rounded-full px-4 py-1.5 text-lg font-semibold ring-1 ring-ligne hover:ring-orange">
              {libelle}
            </a>
          ))}
        </nav>

        {presentation && (
          <section id="presentation" className="mb-16 grid scroll-mt-24 gap-10 lg:grid-cols-[1fr_380px]">
            <div>
              <h2 className="titre mb-5 text-4xl font-extrabold italic">{presentation.titre || "Présentation"}</h2>
              <Corps blocs={presentation.corps} />
            </div>
            {presentation.image && (
              <Image src={presentation.image.src} alt="" width={presentation.image.largeur ?? 800} height={presentation.image.hauteur ?? 600} unoptimized className="w-full rounded-2xl" />
            )}
          </section>
        )}

        {president && (
          <section id="president" className="mb-16 scroll-mt-24 rounded-2xl bg-surface-douce p-8 md:p-12">
            <div className={president.image ? "grid gap-10 lg:grid-cols-[280px_1fr]" : "max-w-3xl"}>
              {president.image && (
                <Image src={president.image.src} alt="Le président de la FIBB" width={president.image.largeur ?? 600} height={president.image.hauteur ?? 800} unoptimized className="w-full rounded-2xl" />
              )}
              <div>
                <h2 className="titre mb-5 text-4xl font-extrabold italic">{president.titre || "Le président"}</h2>
                <Corps blocs={president.corps} />
              </div>
            </div>
          </section>
        )}

        {groupes.size > 0 && (
          <section id="organisation" className="mb-16 scroll-mt-24">
            <h2 className="titre mb-6 text-4xl font-extrabold italic">Organisation</h2>
            <div className="grid gap-8 md:grid-cols-2 lg:grid-cols-3">
              {[...groupes.entries()].map(([groupe, membres]) => (
                <div key={groupe}>
                  <h3 className="titre mb-3 text-xl font-bold text-orange-fonce">{groupe}</h3>
                  <ul className="divide-y divide-ligne rounded-xl border border-ligne">
                    {membres.map((m, i) => (
                      <li key={i} className="px-4 py-2.5">
                        <p className="font-semibold">{m.nom}</p>
                        <p className="text-sm text-encre-douce">{m.fonction}</p>
                      </li>
                    ))}
                  </ul>
                </div>
              ))}
            </div>
          </section>
        )}

        <section id="contact" className="scroll-mt-24 rounded-2xl bg-nuit p-8 text-white md:p-12">
          <h2 className="titre mb-6 text-4xl font-extrabold italic">Contact</h2>
          <ul className="grid gap-6 md:grid-cols-3">
            <li className="flex gap-3">
              <MapPin className="size-6 shrink-0 text-orange" aria-hidden />
              Palais des sports de Treichville, Abidjan
            </li>
            <li className="flex gap-3">
              <Phone className="size-6 shrink-0 text-orange" aria-hidden />
              <a href="tel:+2250505803751" className="hover:text-orange">+225 05 05 80 37 51</a>
            </li>
            <li className="flex gap-3">
              <Mail className="size-6 shrink-0 text-orange" aria-hidden />
              <a href="mailto:secretariat@fibb.basketball" className="hover:text-orange">secretariat@fibb.basketball</a>
            </li>
          </ul>
        </section>
      </Conteneur>
    </>
  );
}
