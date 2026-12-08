"use client";

import { Canvas, useFrame, useThree } from "@react-three/fiber";
import { useEffect, useMemo, useRef, useState } from "react";
import * as THREE from "three";

/**
 * Accueil : un ballon qui suit le défilement de la page. Il dribble au premier plan, s'éloigne, part en tir en
 * cloche et finit dans le panier ; le filet s'étire au passage du ballon puis reprend sa forme (ressort amorti).
 * La position dépend uniquement de la progression du défilement (0 → 1) : remonter la page rejoue la séquence
 * à l'envers.
 */

type Progression = { current: number };

const SOL = -1.7;
const R_BALLON = 0.3;
const R_CERCLE = 0.5;
const HAUTEUR_CERCLE = 1.45;
const HAUTEUR_FILET = 0.62;
const ANNEAUX = 8;
const MAILLES = 16;
/** Filet : allongement maximal sous le poids du ballon, raideur (s⁻²) et amortissement (s⁻¹) du ressort. */
const ETIREMENT_MAX = 0.26;
const RAIDEUR = 140;
const AMORTI = 8;

export default function ScenePanier({
  progression,
  sautRef,
  actif,
  immobile = false,
}: {
  progression: Progression;
  /** Mis à vrai : la prochaine image place le ballon directement à la progression (sans lissage), puis repasse à faux. */
  sautRef?: { current: boolean };
  actif: boolean;
  /** Mouvement réduit demandé par le système : une seule image, sans parallaxe ni animation du filet. */
  immobile?: boolean;
}) {
  // Mouvement réduit : quelques images le temps que le canevas soit mesuré et prêt, puis rendu à la demande seulement
  // (R3F redessine de lui-même si la taille change). Une seule image « à la demande » dès le montage partait parfois
  // trop tôt et laissait le canevas vide.
  const [fige, setFige] = useState(false);
  useEffect(() => {
    if (!immobile) return;
    const minuteur = setTimeout(() => setFige(true), 1200);
    return () => clearTimeout(minuteur);
  }, [immobile]);

  return (
    <Canvas
      frameloop={!actif ? "never" : immobile && fige ? "demand" : "always"}
      dpr={[1, 1.75]}
      camera={{ fov: 38, position: [0.4, 1.7, 8.2], near: 0.1, far: 80 }}
      gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
    >
      <Scene progression={progression} sautRef={sautRef} immobile={immobile} />
    </Canvas>
  );
}

const borne = (v: number, min = 0, max = 1) => Math.min(max, Math.max(min, v));
const lerp = (a: number, b: number, t: number) => a + (b - a) * t;
const lisse = (t: number) => t * t * (3 - 2 * t);

/** Mise en page selon le format de l'écran : panier à droite sur ordinateur, plus centré sur téléphone. */
function useDisposition(immobile: boolean) {
  const { size } = useThree();
  const format = size.width / Math.max(1, size.height);
  const t = borne((format - 0.6) / (1.5 - 0.6));
  // Mouvement réduit : le premier message (le plus long) reste affiché ; sur téléphone on descend la scène d'autant.
  const decalage = immobile ? lerp(1.4, 0, t) : 0;
  return {
    panierX: lerp(0.75, 2.6, t),
    departX: lerp(-0.35, -0.2, t),
    elan: lerp(1.5, 2.3, t),
    // En portrait, le texte occupe le haut de l'écran : on vise plus haut pour que la scène reste en bas.
    camera: new THREE.Vector3(lerp(0.15, 0.4, t), lerp(3.1, 1.7, t) + decalage, lerp(13.5, 8.2, t)),
    cible: new THREE.Vector3(lerp(0.15, 0.4, t), lerp(2.6, 0.3, t) + decalage, 0),
  };
}

type Position = { x: number; y: number; z: number; rotation: number };

/** Trajectoire du ballon en fonction de la progression p (0 → 1). */
function trajectoire(p: number, departX: number, panierX: number, elan: number): Position {
  const solBallon = SOL + R_BALLON;
  const finDribbleX = panierX - elan;
  const rebonds = 3;

  if (p < 0.52) {
    // Dribble au premier plan puis vers le fond du terrain (départ et fin en haut d'un rebond).
    const t = p / 0.52;
    const x = lerp(departX, finDribbleX, t);
    const amplitude = lerp(1.55, 1.25, t);
    const y = solBallon + amplitude * Math.abs(Math.cos(Math.PI * rebonds * t));
    const z = lerp(2.7, 0.45, t);
    return { x, y, z, rotation: -(x - departX) / R_BALLON - 4 * Math.PI * t };
  }

  const roulement = -(finDribbleX - departX) / R_BALLON - 4 * Math.PI;
  const depart = new THREE.Vector3(finDribbleX, solBallon + 1.25, 0.45);
  const arrivee = new THREE.Vector3(panierX, HAUTEUR_CERCLE + 0.02, 0);

  if (p < 0.86) {
    // Tir en cloche : courbe de Bézier quadratique qui redescend presque à la verticale dans le cercle.
    const t = lisse((p - 0.52) / 0.34);
    const controle = new THREE.Vector3(panierX - 0.9, HAUTEUR_CERCLE + 2.5, 0.2);
    const a = depart.clone().lerp(controle, t);
    const b = controle.clone().lerp(arrivee, t);
    const point = a.lerp(b, t);
    return { x: point.x, y: point.y, z: point.z, rotation: roulement + 5 * Math.PI * t };
  }

  // Dans le filet puis jusqu'au sol.
  const t = (p - 0.86) / 0.14;
  const chute = t * t;
  return {
    x: panierX + 0.04 * t,
    y: lerp(arrivee.y, solBallon, chute),
    z: 0.06 * t,
    rotation: roulement + 5 * Math.PI + 1.5 * t,
  };
}

function Scene({
  progression,
  sautRef,
  immobile,
}: {
  progression: Progression;
  sautRef?: { current: boolean };
  immobile: boolean;
}) {
  const { camera, pointer } = useThree();
  const disposition = useDisposition(immobile);
  const ballon = useRef<THREE.Mesh>(null);
  const ombre = useRef<THREE.Mesh>(null);
  const affichee = useRef(progression.current);

  const filet = useMemo(() => creerFilet(), []);
  const ressortFilet = useRef({ etirement: 0, vitesse: 0 });
  const { map, bump } = useMemo(() => texturesBallon(), []);
  const sol = useMemo(() => textureTerrain(), []);
  const ombreTexture = useMemo(() => textureOmbre(), []);

  useEffect(
    () => () => {
      map.dispose();
      bump.dispose();
      sol.dispose();
      ombreTexture.dispose();
      filet.geometrie.dispose();
    },
    [map, bump, sol, ombreTexture, filet],
  );

  useFrame((_, dt) => {
    // Progression lissée : le ballon rattrape le défilement sans à-coups (image unique et directe si immobile ou saut).
    const direct = immobile || sautRef?.current === true;
    if (sautRef) sautRef.current = false;
    affichee.current = direct
      ? progression.current
      : affichee.current + (progression.current - affichee.current) * (1 - Math.exp(-Math.min(dt, 0.1) * 7));
    const p = affichee.current;
    const pos = trajectoire(p, disposition.departX, disposition.panierX, disposition.elan);

    if (ballon.current) {
      ballon.current.position.set(pos.x, pos.y, pos.z);
      // Croisement des coutures vers la caméra, en haut à droite ; le ballon tourne autour de cet axe.
      ballon.current.rotation.set(-0.35, 0.6, pos.rotation);
    }

    // Ombre portée : plus petite et plus nette quand le ballon est près du sol.
    if (ombre.current) {
      const hauteur = Math.max(0, pos.y - (SOL + R_BALLON));
      ombre.current.position.set(pos.x, SOL + 0.005, pos.z);
      const echelle = 1 + hauteur * 0.35;
      ombre.current.scale.set(echelle, echelle, 1);
      (ombre.current.material as THREE.MeshBasicMaterial).opacity = borne(0.65 - hauteur * 0.13, 0.08, 0.65);
    }

    // Mouvement réduit : le filet prend directement sa forme, sans rebond.
    animerFilet(filet, pos, disposition.panierX, immobile ? null : dt, ressortFilet.current);

    // Caméra : légère parallaxe avec la souris (cadrage direct, sans mouvement, si le mouvement est réduit).
    if (immobile) {
      camera.position.copy(disposition.camera);
    } else {
      const cible = disposition.camera.clone().add(new THREE.Vector3(pointer.x * 0.35, pointer.y * 0.2, 0));
      camera.position.lerp(cible, 1 - Math.exp(-dt * 3));
    }
    camera.lookAt(disposition.cible);
  });

  const panierX = disposition.panierX;
  return (
    <>
      <hemisphereLight args={["#ffe2cf", "#1a0f08", 0.7]} />
      <ambientLight intensity={0.25} />
      <directionalLight position={[-4, 7, 6]} intensity={2.4} color="#fff4ea" />
      <directionalLight position={[4, 3, -5]} intensity={1.6} color="#f06822" />
      <pointLight position={[panierX, HAUTEUR_CERCLE + 2.2, 1.2]} intensity={6} distance={7} color="#ffd2b0" />

      {/* Parquet et tracés du terrain */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[panierX, SOL, -5.15 + 10]}>
        <planeGeometry args={[24, 20]} />
        <meshStandardMaterial map={sol} roughness={0.55} metalness={0.05} />
      </mesh>

      <mesh ref={ombre} rotation={[-Math.PI / 2, 0, 0]}>
        <planeGeometry args={[0.95, 0.95]} />
        <meshBasicMaterial map={ombreTexture} transparent depthWrite={false} opacity={0.5} />
      </mesh>

      <Panier x={panierX} />
      <lineSegments geometry={filet.geometrie}>
        <lineBasicMaterial color="#ffffff" transparent opacity={0.92} />
      </lineSegments>

      <mesh ref={ballon}>
        <sphereGeometry args={[R_BALLON, 64, 48]} />
        <meshStandardMaterial map={map} bumpMap={bump} bumpScale={1.2} roughness={0.62} metalness={0} />
      </mesh>
    </>
  );
}

/** Cercle, planche (verre), support. */
function Panier({ x }: { x: number }) {
  const planche = useMemo(() => {
    const largeur = 1.9;
    const hauteur = 1.1;
    const contour = new THREE.EdgesGeometry(new THREE.BoxGeometry(largeur, hauteur, 0.04));
    const carre = new THREE.EdgesGeometry(new THREE.PlaneGeometry(0.62, 0.44));
    return { largeur, hauteur, contour, carre };
  }, []);
  const zPlanche = -0.86;
  const yPlanche = HAUTEUR_CERCLE + 0.42;
  return (
    <group>
      <mesh rotation={[Math.PI / 2, 0, 0]} position={[x, HAUTEUR_CERCLE, 0]}>
        <torusGeometry args={[R_CERCLE, 0.032, 14, 64]} />
        <meshStandardMaterial color="#f06822" metalness={0.45} roughness={0.32} emissive="#7a2a00" emissiveIntensity={0.25} />
      </mesh>
      {/* Fixation du cercle sur la planche */}
      <mesh position={[x, HAUTEUR_CERCLE - 0.02, (zPlanche - R_CERCLE) / 2]}>
        <boxGeometry args={[0.16, 0.05, Math.abs(zPlanche + R_CERCLE)]} />
        <meshStandardMaterial color="#f06822" metalness={0.4} roughness={0.4} />
      </mesh>
      <mesh position={[x, yPlanche, zPlanche]}>
        <boxGeometry args={[planche.largeur, planche.hauteur, 0.04]} />
        <meshPhysicalMaterial color="#dfeaf2" transparent opacity={0.16} roughness={0.05} metalness={0} />
      </mesh>
      <lineSegments geometry={planche.contour} position={[x, yPlanche, zPlanche]}>
        <lineBasicMaterial color="#ffffff" />
      </lineSegments>
      <lineSegments geometry={planche.carre} position={[x, HAUTEUR_CERCLE + 0.25, zPlanche + 0.025]}>
        <lineBasicMaterial color="#ffffff" />
      </lineSegments>
      {/* Poteau et bras */}
      <mesh position={[x, (SOL + yPlanche + 0.3) / 2, -2.5]}>
        <cylinderGeometry args={[0.09, 0.11, yPlanche + 0.3 - SOL, 20]} />
        <meshStandardMaterial color="#1d2622" metalness={0.6} roughness={0.4} />
      </mesh>
      <mesh position={[x, yPlanche + 0.25, (-2.5 + zPlanche) / 2]} rotation={[0.18, 0, 0]}>
        <boxGeometry args={[0.12, 0.12, 2.5 + zPlanche - 0.02 + 0.05]} />
        <meshStandardMaterial color="#1d2622" metalness={0.6} roughness={0.4} />
      </mesh>
      <mesh position={[x, SOL + 0.15, -2.5]}>
        <boxGeometry args={[0.7, 0.3, 0.7]} />
        <meshStandardMaterial color="#00492a" roughness={0.8} />
      </mesh>
    </group>
  );
}

// ---- Filet ------------------------------------------------------------------------------------------------------

type Filet = { geometrie: THREE.BufferGeometry; positions: Float32Array };

/** Filet en losanges : chaque noeud est relié à deux noeuds de l'anneau inférieur, décalé d'une demi-maille. */
function creerFilet(): Filet {
  const positions = new Float32Array((ANNEAUX + 1) * MAILLES * 3);
  const indices: number[] = [];
  const noeud = (i: number, j: number) => i * MAILLES + ((j + MAILLES) % MAILLES);
  for (let i = 0; i < ANNEAUX; i++) {
    for (let j = 0; j < MAILLES; j++) {
      const decale = i % 2 === 0 ? -1 : 1;
      indices.push(noeud(i, j), noeud(i + 1, j));
      indices.push(noeud(i, j), noeud(i + 1, j + (decale < 0 ? -1 : 1)));
    }
  }
  const geometrie = new THREE.BufferGeometry();
  geometrie.setAttribute("position", new THREE.BufferAttribute(positions, 3));
  geometrie.setIndex(indices);
  return { geometrie, positions };
}

/**
 * Forme du filet. Un seul degré de liberté, l'allongement, suit un ressort amorti : le ballon qui s'enfonce tire le
 * filet vers le bas, puis, une fois sorti, le filet remonte, dépasse un peu et se stabilise en moins d'une seconde.
 * Toutes les mailles bougent ensemble (pas d'oscillations indépendantes qui donneraient un filet désordonné), et
 * les anneaux traversés par le ballon s'écartent à sa taille.
 */
function animerFilet(
  filet: Filet,
  ballon: Position,
  panierX: number,
  dt: number | null,
  ressort: { etirement: number; vitesse: number },
) {
  const pas = (Math.PI * 2) / MAILLES;
  const basFilet = HAUTEUR_CERCLE - HAUTEUR_FILET;
  const horizontal = Math.hypot(ballon.x - panierX, ballon.z);
  const dedans = horizontal < R_CERCLE && ballon.y < HAUTEUR_CERCLE + R_BALLON && ballon.y > basFilet - R_BALLON;
  const enfoncement = borne((HAUTEUR_CERCLE + R_BALLON - ballon.y) / (HAUTEUR_FILET + 2 * R_BALLON));
  const cible = dedans ? ETIREMENT_MAX * lisse(enfoncement) : 0;

  if (dt === null) {
    ressort.etirement = cible;
    ressort.vitesse = 0;
  } else {
    // Sous-pas fixes : même comportement à 30 ou 144 images par seconde, et pas d'emballement après une pause.
    let reste = Math.min(dt, 0.1);
    while (reste > 1e-4) {
      const h = Math.min(reste, 1 / 120);
      ressort.vitesse += (RAIDEUR * (cible - ressort.etirement) - AMORTI * ressort.vitesse) * h;
      ressort.etirement = borne(ressort.etirement + ressort.vitesse * h, -0.12, ETIREMENT_MAX * 1.2);
      reste -= h;
    }
  }
  const etirement = ressort.etirement;

  for (let i = 0; i <= ANNEAUX; i++) {
    const f = i / ANNEAUX;
    // Étiré, le filet s'allonge et se resserre un peu vers le bas.
    const y = HAUTEUR_CERCLE - f * HAUTEUR_FILET * (1 + etirement);
    let rayon = lerp(R_CERCLE * 0.98, R_CERCLE * 0.58, f) * (1 - 0.5 * etirement * f);
    if (dedans) {
      const d = ballon.y - y;
      if (Math.abs(d) < R_BALLON) {
        rayon = Math.max(rayon, Math.sqrt(R_BALLON * R_BALLON - d * d) + 0.015);
      }
    }
    for (let j = 0; j < MAILLES; j++) {
      const angle = (j + (i % 2) * 0.5) * pas;
      const k = (i * MAILLES + j) * 3;
      filet.positions[k] = panierX + Math.cos(angle) * rayon;
      filet.positions[k + 1] = y;
      filet.positions[k + 2] = Math.sin(angle) * rayon;
    }
  }
  const attribut = filet.geometrie.getAttribute("position") as THREE.BufferAttribute;
  attribut.needsUpdate = true;
  filet.geometrie.computeBoundingSphere();
}

// ---- Textures générées ------------------------------------------------------------------------------------------

/** Écart (rad) entre le croisement des deux grands cercles et le demi-tour des coutures courbes. */
const ECART_COUTURES = (8 * Math.PI) / 180;
const C_COUTURES = Math.sin(ECART_COUTURES) ** 2;
/** Demi-largeur d'une couture (rad) et largeur du dégradé d'anticrénelage. */
const DEMI_COUTURE = 0.021;
const FONDU_COUTURE = 0.006;

/**
 * Distance (angulaire, approchée) d'un point du ballon à la couture la plus proche, dans le repère du motif :
 * deux grands cercles perpendiculaires (plans X = 0 et Y = 0, croisés aux pôles ±Z) et deux coutures courbes
 * X² − Y² = c, une boucle de chaque côté. Loin des pôles, ces courbes suivent les méridiens à 45° et coupent chaque
 * quartier en deux (8 panneaux) ; près du croisement elles font demi-tour à ECART_COUTURES, comme sur un vrai ballon.
 */
function distanceCouture(X: number, Y: number, Z: number): number {
  const cercles = Math.min(Math.abs(X), Math.abs(Y));
  // Courbe implicite : |F| / |gradient tangent| ≈ distance sur la sphère.
  const f = X * X - Y * Y - C_COUTURES;
  const gx = 2 * X;
  const gy = -2 * Y;
  const radial = gx * X + gy * Y;
  const tx = gx - radial * X;
  const ty = gy - radial * Y;
  const tz = -radial * Z;
  const courbes = Math.abs(f) / Math.max(1e-6, Math.hypot(tx, ty, tz));
  return Math.min(cercles, courbes);
}

/** Ballon : cuir orange granuleux et coutures noires d'un ballon à 8 panneaux. */
function texturesBallon() {
  const l = 1024;
  const h = 512;
  const couleur = document.createElement("canvas");
  const relief = document.createElement("canvas");
  couleur.width = relief.width = l;
  couleur.height = relief.height = h;
  const cc = couleur.getContext("2d")!;
  const cr = relief.getContext("2d")!;
  const imageCouleur = cc.createImageData(l, h);
  const imageRelief = cr.createImageData(l, h);
  // Les pôles de la texture (zone pincée de la sphère) tombent au milieu d'un panneau, loin de toute couture :
  // l'axe vertical de la texture correspond à la direction (cos a, sin a, 0) du motif.
  const a = Math.PI / 8;
  const [ca, sa] = [Math.cos(a), Math.sin(a)];
  let graine = 7;
  const hasard = () => {
    graine = (graine * 16807) % 2147483647;
    return graine / 2147483647;
  };
  for (let py = 0; py < h; py++) {
    const lat = Math.PI / 2 - ((py + 0.5) / h) * Math.PI;
    for (let px = 0; px < l; px++) {
      const lon = ((px + 0.5) / l) * Math.PI * 2 - Math.PI;
      const sx = Math.cos(lat) * Math.cos(lon);
      const sy = Math.sin(lat);
      const sz = -Math.cos(lat) * Math.sin(lon); // repère de SphereGeometry (u = longitude, v = colatitude)
      const distance = distanceCouture(sy * ca - sx * sa, sy * sa + sx * ca, sz);
      // 0 dans la couture, 1 sur le cuir, dégradé sur le bord (anticrénelage).
      const cuir = borne((distance - DEMI_COUTURE) / FONDU_COUTURE + 0.5);
      // Le cuir s'assombrit légèrement en bordure de couture (sillon).
      const sillon = borne((distance - DEMI_COUTURE) / 0.018);
      const grain = hasard();
      const k = (py * l + px) * 4;
      const v = (0.86 + grain * 0.14) * (0.74 + 0.26 * sillon);
      imageCouleur.data.set(
        [lerp(26, 232 * v, cuir), lerp(17, 104 * v, cuir), lerp(12, 34 * v, cuir), 255],
        k,
      );
      const r = (grain > 0.55 ? 255 : 150) * (0.4 + 0.6 * sillon);
      const creux = lerp(18, r, cuir);
      imageRelief.data.set([creux, creux, creux, 255], k);
    }
  }
  cc.putImageData(imageCouleur, 0, 0);
  cr.putImageData(imageRelief, 0, 0);
  const map = new THREE.CanvasTexture(couleur);
  map.colorSpace = THREE.SRGBColorSpace;
  map.anisotropy = 4;
  const bump = new THREE.CanvasTexture(relief);
  return { map, bump };
}

/** Parquet sombre avec la raquette (orange) et les lignes du terrain, sous le panier. */
function textureTerrain() {
  const l = 2048;
  const h = Math.round((l * 20) / 24);
  const s = l / 24;
  const canvas = document.createElement("canvas");
  canvas.width = l;
  canvas.height = h;
  const c = canvas.getContext("2d")!;

  const fond = c.createLinearGradient(0, 0, 0, h);
  fond.addColorStop(0, "#3a2416");
  fond.addColorStop(0.5, "#24160d");
  fond.addColorStop(1, "#0f0a06");
  c.fillStyle = fond;
  c.fillRect(0, 0, l, h);
  // Lames de parquet
  c.globalAlpha = 0.18;
  for (let x = 0; x < l; x += s * 0.55) {
    c.fillStyle = Math.random() > 0.5 ? "#5a3a22" : "#1a0f07";
    c.fillRect(x, 0, s * 0.52, h);
  }
  c.globalAlpha = 1;

  // La ligne de fond est à 4 unités du bord du parquet (le poteau du panier est derrière).
  const cx = l / 2;
  const fondY = 4 * s;
  const panierY = fondY + 1.15 * s;
  c.translate(0, fondY);
  // Raquette
  c.fillStyle = "rgba(240, 104, 34, 0.32)";
  c.fillRect(cx - 1.7 * s, 0, 3.4 * s, 4.7 * s);
  c.strokeStyle = "rgba(255, 255, 255, 0.6)";
  c.lineWidth = 0.045 * s;
  c.strokeRect(cx - 1.7 * s, 0, 3.4 * s, 4.7 * s);
  // Cercle des lancers francs
  c.beginPath();
  c.arc(cx, 4.7 * s, 1.7 * s, 0, Math.PI * 2);
  c.stroke();
  // Ligne à 3 points
  c.strokeStyle = "rgba(255, 255, 255, 0.55)";
  c.beginPath();
  c.moveTo(cx - 6.4 * s, 0);
  c.lineTo(cx - 6.4 * s, panierY - fondY);
  c.arc(cx, panierY - fondY, 6.4 * s, Math.PI, 0, true);
  c.lineTo(cx + 6.4 * s, 0);
  c.stroke();
  // Ligne de fond (vert)
  c.fillStyle = "rgba(0, 104, 55, 0.9)";
  c.fillRect(0, 0, l, 0.12 * s);

  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.anisotropy = 8;
  return texture;
}

function textureOmbre() {
  const canvas = document.createElement("canvas");
  canvas.width = canvas.height = 128;
  const c = canvas.getContext("2d")!;
  const g = c.createRadialGradient(64, 64, 0, 64, 64, 64);
  g.addColorStop(0, "rgba(0,0,0,0.9)");
  g.addColorStop(0.5, "rgba(0,0,0,0.45)");
  g.addColorStop(1, "rgba(0,0,0,0)");
  c.fillStyle = g;
  c.fillRect(0, 0, 128, 128);
  return new THREE.CanvasTexture(canvas);
}
