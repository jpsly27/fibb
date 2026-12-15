# Refonte du site de la FIBB (nom de code fibb)

Démo de refonte de https://fibb.basketball (Fédération Ivoirienne de Basketball), préparée pour décrocher le contrat
auprès du président de la FIBB. Argument principal : le site sera **mis à jour chaque semaine** (résultats,
feuilles de match), et tout le reste (classements, statistiques, leaders, records) se **calcule automatiquement**.

## Règles de la démo

- Ne pas publier en ligne comme s'il s'agissait du site officiel : un bandeau discret « Concept de refonte — démo »
  reste visible sur toutes les pages.
- Contenus de départ : uniquement ce qui est public sur fibb.basketball (scripts de `scripts/`, sortie dans `data/`).
  Toute donnée inventée pour montrer une fonctionnalité est marquée « donnée de démonstration ».
- Couleurs et logo du site actuel (orange `#f06822` / `#c33301`, vert `#006837`, blanc).
- Le site public parle aux **visiteurs** (scores, classements, joueurs, sélections) : jamais de « saisie »,
  « calculé automatiquement », « feuille contrôlée »… L'argument « mise à jour hebdomadaire » se montre au président
  par le back-office, pas dans les textes du site.

## Saison 2026-2027 (structure réelle, page Facebook de la FIBB, oct.–déc. 2026)

- Noms officiels : **Ligue d'Or** (N1, sponsor 1XBET), **Ligue d'Argent** (N2), **Ligue de Bronze** (N3), **Ligue de
  Platine** (N4) et championnat **Espoirs**. Hommes et Dames partout sauf la Ligue de Platine (Hommes seulement) :
  9 championnats. Codes N1…N4 gardés dans les identifiants (`n1-hommes-2026-2027`) ; le site affiche le nom
  (`nomLigue()` dans `lib/format.ts`, libellés de `Division`).
- Équipes engagées, lieux et dates de reprise relevés sur https://www.facebook.com/fibbciv (classements Ligue d'Or
  J4/J5, programmes et résultats des autres ligues) : listes en tête de `SaisonDemo`. La lecture de Facebook demande
  une connexion (sans compte : 6 publications seulement).
- Ligue d'Or : calendrier et **scores réels des journées 1 à 6** (`OR_HOMMES_REELS`, `OR_DAMES_REELS` dans
  `SaisonDemo`, publiés par la FIBB jusqu'au 13 déc. 2026, relevés match par match puis vérifiés sur les
  récapitulatifs de journée). Feuilles de match simulées pour retomber sur le vrai score (`ajuster`), joueurs fictifs.
  J6 Dames : NCA-GSPM gagné par forfait (`forfait(…)`, 20-0) et FBA-ABC reporté (`reporte(…)`, FBA à la WBLA ; heure
  de démo). Score encore non publié : `reel(…, null, null, …)`, laissé « à saisir » au back-office. Suite de la saison
  à partir du week-end du 19 décembre (dates de démo) : Hommes en aller-retour (22 journées), Dames en
  aller-retour-aller (21 journées). Note affichée sous le titre du championnat : colonne `competition.note` (V4),
  passée par `Ligue.note`.
- **Programmes officiels** des Ligues d'Or et d'Argent (PDF « Draft Calendrier Compétitions 2026-2027 » fourni par
  l'utilisateur le 15 déc. 2026) : `ProgrammesOfficiels`, une ligne par journée (« DOM - EXT | … »), passée par
  `Ligue.programme` ; toutes les journées sont données (retours compris), `completer()` / `rotation()` ne servent
  qu'aux ligues sans programme. Le PDF ne date pas les journées (sa grille de dates est un brouillon décalé d'une
  semaine sur le réel) : dates de démo. Un match réel joué en sens inverse du programme garde son sens (J3 JCA-SOA,
  J2 Dames SOA-GSPM) ; tout match réel absent du programme fait échouer l'import. Deux coquilles corrigées (J10 Or
  Hommes « SOA - ABC » → SOA-ASA ; J1 Argent Dames « UE3A - BBC T » → INDENIE-U16/17, sens de démo). Ligue d'Argent :
  poule unique en aller simple (Hommes 16 équipes, 15 journées ; Dames 12 équipes, 11 journées ; BAT et Phénix
  Dames retirées), quarts de finale (8 qualifiés) dans les deux ; résultats simulés. Super Coupe (31 oct. : FBA-SOA,
  JCA-ASA), Coupe nationale et play-offs du PDF pas importés.
- Ligue de Bronze (Lycée classique, le dimanche, terrains 1 à 4) : **scores réels des journées 1 à 4 Hommes et 2-3
  Dames** (`BRONZE_HOMMES_REELS`, `BRONZE_DAMES_REELS`, publiés jusqu'au 13 déc. 2026). La FIBB n'a publié que 5
  matchs de la J1 Hommes et rien de la J2 Hommes (29 nov.) : les 3 + 7 matchs manquants sont déduits du classement
  officiel après la J3 (victoires, points pour et contre : une seule solution), domicile et heure de démo ;
  Youngsonics-OBCA (J2) n'a pas eu lieu (`reporte`). Le classement calculé après J3 retombe exactement sur l'officiel.
  J1 Dames (29 nov.) non publiée : `simule(…)`, affiches choisies parmi les paires restantes, résultat de démo (dit
  dans la note). J3 Dames : BBC T gagne par forfait de Beach Basket. « AEG » des affiches = AEC. Suite simulée à
  partir du 20 déc. (Dames 8 h 30, Hommes 10 h 30 / 12 h 30). Ligue d'Argent : affiches officielles, résultats
  simulés ; Platine et Espoirs restent entièrement simulées.
- Clubs renommés depuis 2022-2023 (`RENOMMES`) : HYPER SONIC → Hypersonics, ABI SNIPER → ABI Snipers ; slugs
  `hypersonics-hommes`, `abi-snipers-hommes`. Pas d'autre doublon d'équipe (un club = Hommes, Dames, Espoirs…) ;
  seule question ouverte : « U16 » (Espoirs Hommes) et « U16/17 » (Ligue d'Argent Dames, « U16 CI » au programme
  officiel), peut-être la même structure.
- Sélections nationales : staffs 2027 annoncés le 27 nov. 2026 (Miguel Hoyo pour les Seniors Hommes, Christelle
  N'garsanet pour les Dames, U19/U18/U16), sélection U19 Hommes ajoutée (qualifiée pour la Coupe du monde 2027).
  Effectif Seniors Hommes : dernière liste du site actuel ; les autres effectifs sont « Démo ». Libellé « Coach(s) ».
- Événements : BAL (matchs en Côte d'Ivoire), compétitions internationales, 3x3. Vrais événements de la saison relevés
  sur Facebook (`evenementsSaison2026` dans `ImportContenus`, scores d'équipes seulement) : Road to BAL 2027 Elite 16
  à Abidjan (JCA Kings qualifiée), WBLA 2026 au Caire (FBA), Quai 54 Abidjan ; l'Open 3x3 et les finales restent « Démo ».
- Président de la FIBB en 2026 : **Moussa Diarra**. Le site actuel montre encore l'ancien comité directeur : la démo
  ne l'importe plus. « Le président » (page `mot-du-president`) et l'organisation sont écrits dans `ImportContenus`
  (`president()`, `organisation()`) avec les seuls faits publiés sur Facebook ; la présentation est corrigée à
  l'import. Liste partielle (prénom du vice-président Cissé inconnu) : à compléter avec la fédération, comme le mot
  du président lui-même et sa photo.
- Actualités : celles du site actuel s'arrêtent en novembre 2023. 11 actualités d'octobre à décembre 2026 sont
  réécrites d'après Facebook (`actualitesSaison2026`, rubrique `WBLA` ajoutée) : faits et scores publiés seulement,
  photos d'archives du site actuel quand le club correspond, pas d'actualité de résultat de championnat. Affiche
  officielle du Quai 54 Africa Streetball Championship (fournie par l'utilisateur) : `data/media/news/quai54-…webp`,
  événement et actualité. Nouvelle image : `data/media/<dossier>/`, `node optimize-media.mjs`, committer `data/web`,
  puis `medias.media("<dossier>/<fichier>")` dans `ImportContenus`. Affiche en hauteur montrée entière (`max-w-md`).

## Récupération des contenus (`scripts/`)

- `npm install` dans `scripts/` (cheerio, p-limit). Cache des pages dans `data/raw` : relancer ne re-télécharge rien.
- `node scrape-competitions.mjs` → `data/competitions.json` (N1 H/D 2021-2022 et 2022-2023 : matchs, classements,
  équipes, effectifs, staff, stats) + logos `data/media/teams`.
- `node scrape-content.mjs` → `data/content.json` (actualités, FIBB TV, photothèque, sélection nationale, pages
  institutionnelles) + médias `data/media/*`.
- `node optimize-media.mjs` → `data/web` (WebP à empreinte + vignettes `-sm`, `manifest.json`), incrémental.
- `node report.mjs` : résumé des données et incohérences du site actuel (arguments pour le pitch).
- Git Bash : passer des URL complètes (`https://…`) aux scripts, un argument qui commence par `/` est réécrit.

## Backend (`backend/`)

- Java 17, Spring Boot 4.1, Maven multi-module `domain` (Java pur) + `adapters`, architecture hexagonale (mêmes
  conventions qu'etudiants-ci / mon-resto) : `@DomaineService` + transaction par appel de service (AOP).
- Accès aux données en **Spring JDBC (JdbcClient)**, pas de JPA. PostgreSQL 16 + Flyway (`V1__championnats`,
  `V2__contenus`, `V3__back_office`, `V4` note de championnat, `V5__feuilles_points`). Jackson 3 (`tools.jackson`).
- Ports : API **8086**, PostgreSQL **5436** (`docker compose up -d` à la racine du dépôt), frontend **3002**.
- Lancer : configuration `fibb-api` du launch.json, ou `mvn -pl adapters -am spring-boot:run` depuis `backend/`.
  Swagger : http://localhost:8086/api/v1/docs/ui. Médias servis sous `/media/**` (cache 1 an, noms à empreinte).
- Import au démarrage (`app.import-au-demarrage`) : si la base est vide → site actuel (`data/competitions.json`)
  + saison 2026-2027 (`SaisonDemo` : vraies ligues et vraies équipes, résultats simulés, graine fixe, joueurs
  **fictifs**, forces de la Ligue d'Or calées sur le vrai classement, matchs simulés jusqu'à la date du jour) ; si aucune actualité et `data/content.json` présent → contenus. Pour tout réimporter :
  `docker compose down -v && docker compose up -d`. Pour les contenus seuls : `update joueur set photo = null where
  photo like '/media/players/%'` puis `truncate actualite, video, album, photo, selection, selection_joueur,
  match_international, evenement, page, membre_organisation restart identity cascade`, et relancer l'API.
- Photos de joueurs (accueil du site actuel) : rapprochées par le nom affiché à côté de la photo, à défaut par le nom
  de fichier s'il ne désigne qu'un joueur. Résultats internationaux : scores tirés des titres FIBB TV, dates de la
  fenêtre d'août 2022 estimées (à confirmer).
- Moteur de stats dans le domaine (`models/stats`) : classement FIBA (2/1/0, départage D.1.3 récursif), évaluation,
  eFG%, TS%, leaders (≥ 40 % des matchs), records, tableau final déduit des matchs, contrôles des feuilles
  (`ControleFeuille` : ERREUR bloque la publication, ALERTE prévient).
- Feuilles « points par joueur » (hors Ligue d'Or, la FIBB ne fournit que les points) : `LigneStat.pointsSeuls`
  (colonne `ligne_stat.points`, V5 ; nul = ligne complète, `detaillee()`), `LigneStat.pointsSeulement(…)`. Une
  feuille est soit complète, soit en points seuls (`FEUILLE_MIXTE`). `Totaux.matchsDetailles` : les points se
  moyennent sur tous les matchs, le reste sur les seules feuilles complètes ; catégories autres que POINTS
  (`demandeFeuilleComplete()`) sans valeur ni leader ni record sans feuille complète ; meilleurs de la journée à
  l'évaluation, ou aux points si aucune feuille complète. `competition.feuilles_detaillees` (V5) : type proposé
  d'abord par l'éditeur. Le site choisit ses colonnes d'après les données (`totaux.matchsDetailles > 0`,
  `ligne.detaillee`), pas d'après la ligue : statistiques, équipe, joueur, feuille et carte de partage.
- Tests : `mvn test` (Testcontainers, Docker requis ; horloge figée au 2026-12-14 dans `TestcontainersConfiguration`,
  lendemain de la dernière journée réelle : à avancer quand on ajoute une journée).
- Java 17 : pas de `Math.clamp`, `List.getFirst()`… Écrire les fichiers Java contenant des `\` avec l'outil Write,
  pas avec un heredoc.

## Frontend (`frontend/`)

- Next.js **16.4.6** (App Router, composants serveur), React 19, Tailwind 4 (`@tailwindcss/turbopack`), TypeScript.
  16.4.2 (version d'etudiants-ci) a des avis de sécurité (`npm audit`). Versions exactes dans `package.json`.
  Port **3002** (`npm run dev`, configuration `fibb-web`). Build de prod : `npx next build` puis configuration
  `fibb-web-prod` (`next start`, port **3003**) — relancer celle-ci après chaque build.
- Données : `src/lib/api.ts` appelle l'API côté serveur (`API_URL`, défaut http://localhost:8086, cache 60 s) ;
  `/api/*` et `/media/*` sont relayés vers Spring par `next.config.ts`. Types des réponses : `src/lib/types.ts`
  (miroir de `adapters/responses/Reponses.java` ; champs nuls omis par l'API → optionnels).
- Accueil : `components/accueil/HeroPanier.tsx` (section haute de 330svh, scène collante, progression du défilement
  0 → 1, trois messages) + `ScenePanier.tsx` (three.js / React Three Fiber, chargé sans SSR). Le ballon suit une
  trajectoire fonction de la seule progression (dribble → tir en cloche → filet → sol) ; le filet (losanges en
  `LineSegments`) s'étire et s'écarte autour du ballon, puis revient par un ressort amorti unique (`animerFilet`) :
  pas d'oscillations indépendantes par anneau, qui rendaient le filet désordonné. Textures (ballon, parquet, ombre) générées en canvas.
  Messages : présentation, « Qui mène la danse ? » (premier de N1 Hommes / Dames et meilleur marqueur, prop
  `enTete` construite dans `app/(site)/page.tsx`, cartes en colonne étroite à gauche pour ne pas cacher le panier),
  puis la saison en chiffres. Coutures du ballon (`distanceCouture`)
  : deux grands cercles perpendiculaires + deux courbes X² − Y² = sin²(8°), comme un vrai ballon à 8 panneaux.
- Polices : Barlow (texte) et Barlow Condensed (titres, classe `.titre`). Couleurs dans `globals.css`
  (`bg-orange`, `text-orange-fonce`, `bg-vert`, `bg-nuit`…). Texte sur blanc : orange foncé ou vert (contraste).
- Mouvement réduit (`prefers-reduced-motion`) : section d'une seule hauteur d'écran, premier message seul, ballon
  figé près du cercle (`PROGRESSION_FIGEE`), scène `immobile` (quelques images puis rendu à la demande, scène
  descendue sur téléphone). Apparition des cartes au défilement en CSS pur (`.revele`, `animation-timeline: view()`).
- Logo : `public/logo-fibb.png` (101×50, seule version publique) — demander un SVG à la fédération.
- SEO : `src/lib/site.ts` (`SITE_URL`, `SITE_DEMO`). Tant que `SITE_DEMO` ≠ `false` : `noindex` et `robots.txt`
  qui interdit tout. Next ne fusionne pas `openGraph` entre layout et page : chaque page étale `ogBase`. Données
  structurées schema.org via `components/JsonLd.tsx` ; `sitemap.ts` liste saisons, équipes, actualités…
- Cartes de partage : `opengraph-image.tsx` par route, briques communes dans `lib/partage.tsx`. Satori ne lit pas le
  WebP : les images passent par `sharp` (PNG) ; les cartes avec photo sont servies en JPEG. Polices @fontsource.
- Pas de `loading.tsx` à la racine : il ferait répondre 200 aux pages introuvables (seul l'onglet championnat en a un).
  Une réponse 400 de l'API donne aussi une page 404.
- Menu mobile : `components/MenuMobile.tsx` (`<details>` refermé au changement de page, clic extérieur, Échap).
- Bouton « Haut de page » : `components/HautDePage.tsx` (mise en page du site public), en bas à droite après un écran
  de défilement ; caché tant qu'une zone `data-sans-haut-de-page` (héros de l'accueil, lien « Passer l'animation »)
  occupe le bas de l'écran. Éléments de grille contenant un tableau : `min-w-0`, sinon la page déborde sur téléphone
  (vérifier `scrollWidth` = `clientWidth` à 375 px).
- Cartes d'actualité et d'événement : `components/PhotoCarte.tsx` (deux nouveaux essais si l'image échoue, puis
  visuel de repli). Les cartes d'actualité chargent la vignette (`image.vignette`, 640 px), la grande carte « À la
  une » l'image entière. En ligne, `/media/*` passe par Vercel (cache CDN) jusqu'à Render : sur une connexion lente,
  plusieurs grandes images en parallèle échouaient (`ERR_HTTP2_PING_FAILED`). Actualité sans photo : dégradé orange
  et ballon en filigrane (`VisuelSansPhoto`).
- Rechargement à chaud : après l'ajout d'un export utilisé par une route `opengraph-image`, relancer le serveur de
  dev (sinon imports périmés : `API` indéfini, « … is not a function »).
- Volet navigateur masqué : `requestAnimationFrame` y tourne à ~2 images/s, la 3D peut sembler vide sur une capture.
  Afficher le volet avant de juger le héros.
- Pages : site public dans le groupe de routes `app/(site)/` (sa mise en page porte en-tête et pied) ; la racine ne
  garde que `<html>`, les polices et le bandeau démo ; `app/not-found.tsx` rend lui-même en-tête et pied.
- Vérifier : `npx tsc --noEmit` et `npx eslint src`. Après un déplacement de routes, supprimer `.next/types` et
  `.next/dev/types` (types générés périmés) ; sous Windows, arrêter le serveur de dev avant de déplacer des dossiers.

## Back-office de saisie (`/admin`)

- Le lundi : tableau de bord de la semaine (`/admin`, par défaut la semaine d'il y a 3 jours, matchs en retard
  listés à part), feuille de match `/admin/matchs/{id}` (feuille complète, score seul ou forfait 20-0), contrôles en
  direct (`ControleSaisie` + `ControleFeuille` : ERREUR bloque la publication, ALERTE prévient), brouillon invisible
  du site, publication → seuls `rencontre`, `periode`, `ligne_stat` sont écrits, tout le reste se recalcule.
  Types de feuille (`EditeurFeuille`) : complète, points par joueur (`TablePoints` : numéro, joueur, points, total
  comparé au score), score seul, forfait ; le type par défaut suit `competition.feuillesDetaillees`.
  Journal de toutes les actions (`/admin/journal`, historique par match).
- Rôles : STATISTICIEN saisit et publie les nouveaux résultats ; ADMINISTRATEUR (secrétariat) corrige aussi un
  résultat publié, reporte et reprogramme. Règles dans le domaine (`SaisieService`), compte relu à chaque appel.
- Comptes de démo créés au démarrage si aucun compte (`ComptesDemo`, `app.comptes-demo.*` dans
  `backend/adapters/src/main/resources/comptes-demo.properties`, **ignoré par git** : le dépôt GitHub est public ;
  modèle `comptes-demo.properties.example`, importé par `spring.config.import`). Mots de passe surchargeables par
  `MDP_ADMIN_DEMO` / `MDP_STATS_DEMO`, comptes désactivables par `COMPTES_DEMO=false`. Les tests ont leurs propres
  comptes (`src/test/resources/comptes-demo.properties`, prioritaire). Ne pas recopier les mots de passe ailleurs.
- Dépôt : https://github.com/jpsly27/fibb (public), branche `main`.
- Démo en ligne : https://fibb.vercel.app. Accueil sur téléphone (< 768 px) : section d'un écran, page qui défile
  normalement, ballon posé en position de tir (`DEBUT_TIR`, pas de dribble) et **tir seul** lancé par le bouton
  « Shoot » (`SEQUENCE` dans `HeroPanier` : vol, filet, chute ; « Panier ! » puis « Rejouer ») ; la prop `sautRef` de
  la scène place le ballon sans le lissage, qui rejouerait sinon le dribble. Sur ordinateur, le défilement pilote
  toujours toute la séquence. Favicon et icônes (`src/app/favicon.ico`, `icon.png`,
  `apple-icon.png`) : emblème FIBB (carte et ballon) découpé dans `data/media/brand/838ddc-logo-fibb-v.png`.
- Mise en ligne gratuite de la démo : `docs/deploiement.md` (Neon, Render avec `render.yaml` et `backend/Dockerfile`
  construit depuis la racine pour embarquer `data/`, Vercel racine `frontend`). En ligne, les comptes du back-office
  viennent des variables `ADMIN_EMAIL`, `ADMIN_MOT_DE_PASSE`, `STATS_EMAIL`, `STATS_MOT_DE_PASSE` (déclarées dans
  `application.properties`, remplacées en local par le fichier importé `comptes-demo.properties`).
- Sécurité : session Spring (cookie `FIBB_SESSION` HttpOnly, SameSite=Lax, `COOKIE_SECURE=true` en HTTPS), CSRF
  `csrf.spa()` (cookie `XSRF-TOKEN` renvoyé en en-tête `X-XSRF-TOKEN`), Argon2id, 10 essais / 5 min par adresse,
  `Cache-Control: no-store` sur `/api/v1/admin` et `/api/v1/auth` (l'API publique garde son ETag).
- CORS : le navigateur passe par le relais de Next mais Spring reçoit l'en-tête `Origin` du site ; les écritures ne
  sont admises que depuis `app.origines-autorisees` (`APP_ORIGINES`, par défaut `app.url-publique` ; la
  configuration `fibb-api` ajoute 3003 pour le build de prod local). Les tests MockMvc envoient cet `Origin`
  (sinon le problème ne se voit pas).
- Frontend : `src/proxy.ts` (ex-middleware) renvoie vers `/admin/connexion?suite=…` sans cookie de session ;
  `lib/admin/serveur.ts` (lectures serveur, cookie relayé, `no-store`), `lib/admin/client.ts` (CSRF + nouvel essai),
  `components/admin/EditeurFeuille.tsx`. Après publication, `POST /admin/revalidation` (route Next) recalcule le
  cache du site. Pages jamais indexées.
- Démo : le dernier week-end joué n'est publié qu'en Ligue d'Or et en Ligue de Bronze (vrais scores) ; un brouillon
  par autre championnat (celui de N2 Hommes a une faute de frappe : 4 points de trop sur la première ligne →
  publication bloquée), le reste à saisir. Feuilles simulées complètes en Ligue d'Or seulement, réduites aux points
  ailleurs (`feuillesCompletes`, `pointsSeulement` dans `SaisonDemo`).
  Journal amorcé (brouillons, publications N1). Après un changement de `SaisonDemo` : régénérer la base.
