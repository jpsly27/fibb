import Link from "next/link";

export default function MatchIntrouvable() {
  return (
    <div className="mx-auto max-w-xl px-4 py-24 text-center">
      <p className="titre text-8xl font-extrabold italic text-orange">404</p>
      <h1 className="titre mt-2 text-3xl font-extrabold italic">Rien à saisir ici</h1>
      <p className="mt-3 text-encre-douce">Ce match n&apos;existe pas, ou l&apos;adresse est incomplète.</p>
      <Link
        href="/admin"
        className="titre mt-8 inline-block rounded-full bg-orange-fonce px-6 py-3 text-lg font-bold text-white hover:bg-orange"
      >
        Retour à la semaine
      </Link>
    </div>
  );
}
