import Image from "next/image";

/** Photo de joueur, ou ses initiales quand le site actuel n'en a pas. */
export function Photo({ src, nom, taille = 48 }: { src?: string; nom: string; taille?: number }) {
  if (src) {
    return (
      <Image
        src={src}
        alt=""
        width={taille}
        height={taille}
        unoptimized
        className="shrink-0 rounded-full bg-surface-douce object-cover object-top ring-2 ring-white"
        style={{ width: taille, height: taille }}
      />
    );
  }
  const initiales = nom
    .split(/\s+/)
    .filter(Boolean)
    .map((m) => m[0])
    .slice(-2)
    .join("")
    .toUpperCase();
  return (
    <span
      aria-hidden
      className="titre inline-flex shrink-0 items-center justify-center rounded-full bg-vert font-bold text-white ring-2 ring-white"
      style={{ width: taille, height: taille, fontSize: taille * 0.36 }}
    >
      {initiales}
    </span>
  );
}
