import Image from "next/image";
import Link from "next/link";
import { redirect } from "next/navigation";
import { ArrowLeft, ShieldCheck } from "lucide-react";
import { FormulaireConnexion } from "@/components/admin/FormulaireConnexion";
import { compteConnecte } from "@/lib/admin/serveur";

export const metadata = { title: "Connexion" };

/** Retour après connexion : seulement une page du back-office (pas d'adresse externe ni « //domaine »). */
function suiteValide(suite?: string): string {
  return suite && /^\/admin(\/[\w\-/?=&%.]*)?$/.test(suite) && !suite.startsWith("//") ? suite : "/admin";
}

export default async function PageConnexion({ searchParams }: { searchParams: Promise<{ suite?: string }> }) {
  const suite = suiteValide((await searchParams).suite);
  // API injoignable : on affiche quand même le formulaire, l'erreur sortira à l'envoi.
  const compte = await compteConnecte().catch(() => null);
  if (compte) {
    redirect(suite);
  }
  return (
    <main id="contenu" className="relative flex flex-1 items-center justify-center overflow-hidden bg-nuit px-4 py-16">
      <div
        aria-hidden
        className="pointer-events-none absolute -top-40 left-1/2 size-[42rem] -translate-x-1/2 rounded-full bg-orange/15 blur-3xl"
      />
      <div className="relative w-full max-w-md">
        <div className="overflow-hidden rounded-2xl bg-white shadow-2xl">
          <div className="h-1.5 bg-[linear-gradient(90deg,var(--orange)_0_33.3%,white_33.3%_66.6%,var(--vert)_66.6%)]" />
          <div className="p-8">
            <Image src="/logo-fibb.png" alt="FIBB" width={101} height={50} priority />
            <p className="titre mt-6 text-sm font-semibold tracking-wider text-orange-fonce">ESPACE FÉDÉRATION</p>
            <h1 className="titre mt-1 text-4xl font-extrabold italic">Saisie des résultats</h1>
            <p className="mt-2 text-sm text-encre-douce">
              Réservé au secrétariat et aux statisticiens de la FIBB. Chaque publication met à jour le site : classements,
              statistiques et leaders sont recalculés automatiquement.
            </p>
            <FormulaireConnexion suite={suite} />
            <p className="mt-6 flex gap-2 rounded-lg bg-ambre-doux px-3 py-2.5 text-xs text-amber-950">
              <ShieldCheck className="size-4 shrink-0" aria-hidden />
              <span>
                Démo : deux comptes, « Secrétariat FIBB » (administrateur) et « Statisticien ». Identifiants communiqués
                séparément.
              </span>
            </p>
          </div>
        </div>
        <Link href="/" className="mt-6 inline-flex items-center gap-1.5 text-sm text-white/70 hover:text-white">
          <ArrowLeft className="size-4" aria-hidden /> Retour au site
        </Link>
      </div>
    </main>
  );
}
