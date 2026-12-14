# Mettre la démo en ligne gratuitement (pour la présenter à la FIBB)

Adresse en service : site `https://fibb.vercel.app` (déployé le 8 décembre 2026). Les exemples ci-dessous parlent de
`fibb-demo.vercel.app` : remplacez par cette adresse (notamment dans `APP_URL` sur Render et `SITE_URL` sur Vercel).

Même montage que mon-resto : trois services gratuits, sans carte bancaire. Les comptes Neon, Render et Vercel de
mon-resto conviennent (un nouveau projet ou service dans chacun).

| Partie | Service | Rôle |
| --- | --- | --- |
| Base PostgreSQL | [Neon](https://neon.tech) | 0,5 Go (la démo occupe environ 15 Mo), ne s'efface pas |
| API Spring Boot | [Render](https://render.com) | Image Docker (`backend/Dockerfile`, données de `data/` comprises), 512 Mo |
| Site Next.js | [Vercel](https://vercel.com) | Relaie `/api/*` et `/media/*` vers Render : une seule adresse à donner |

Au premier démarrage, sur la base vide, l'API importe tout toute seule : saisons 2021-2022 et 2022-2023 du site actuel,
saison 2026-2027 de démonstration, actualités, sélections, pages. Elle crée aussi les deux comptes du back-office à
partir des variables d'environnement (les identifiants locaux de `comptes-demo.properties` ne sont pas sur GitHub).

**C'est une démo** : le bandeau « Concept de refonte — démo » reste sur toutes les pages et le site demande aux moteurs
de recherche de ne pas l'indexer (`robots.txt`). Donnez l'adresse au président et à son équipe, sans la diffuser.

**La saison de démonstration suit la date du premier démarrage.** Les cinq premières journées de Ligue d'Or sont les
vraies ; la suite, les autres ligues et le « week-end à saisir » du back-office sont simulés autour de la date où
l'API démarre sur la base vide. Déployez donc peu avant le rendez-vous (voir « Repartir de zéro » pour régénérer).

## 1. Neon (base de données)

1. Créez un projet `fibb-demo`, région **Frankfurt (eu-central-1)**.
2. *Connect* : **décochez « Connection pooling »** (Flyway a besoin d'une connexion directe : l'hôte ne doit pas
   contenir `-pooler`).
3. La chaîne affichée ressemble à `postgresql://neondb_owner:MOTDEPASSE@ep-xxxx.eu-central-1.aws.neon.tech/neondb?sslmode=require`.
   Notez-en les trois morceaux :
   - `DB_URL` = `jdbc:postgresql://ep-xxxx.eu-central-1.aws.neon.tech/neondb?sslmode=require`
   - `DB_USER` = `neondb_owner`
   - `DB_PASSWORD` = `MOTDEPASSE`

## 2. Render (API), avant le site

L'API passe avant Vercel : la construction du site lit l'API pour préparer les pages.

Créez le service à la main : *New → Blueprint* (`render.yaml`) propose parfois une offre payante par défaut.

1. *New → Web Service*, dépôt `jpsly27/fibb`, branche `main`.
2. *Language* : **Docker** ; *Root Directory* : **laisser vide** (racine du dépôt) ; *Region* : Frankfurt ;
   *Instance Type* : **Free** (vérifiez : l'offre « Starter » payante est parfois présélectionnée).
3. *Advanced* :
   - *Dockerfile Path* : `backend/Dockerfile` ; *Docker Build Context Directory* : `.` (l'image copie `data/`) ;
   - *Health Check Path* : `/actuator/health` ;
   - *Build Filters → Included Paths* (facultatif) : `backend/**` et `data/**`, pour ne pas reconstruire l'API à chaque
     modification du site.
4. *Environment Variables* :
   - `DB_URL`, `DB_USER`, `DB_PASSWORD` : étape 1 ;
   - `APP_URL` : l'adresse que le site aura sur Vercel, sans `/` final. Prévoyez le nom du projet de l'étape 3 :
     `https://fibb-demo.vercel.app` (à corriger ensuite si Vercel en donne une autre). Seules les pages venant de cette
     adresse peuvent se connecter au back-office et y écrire ;
   - `ADMIN_EMAIL`, `ADMIN_MOT_DE_PASSE` : compte « Secrétariat FIBB » (administrateur : saisit, corrige un résultat
     publié, reporte et reprogramme) ;
   - `STATS_EMAIL`, `STATS_MOT_DE_PASSE` : compte « Statisticien » (saisit et publie).

   Le site est public : prenez des mots de passe longs, différents de ceux de votre machine. Ils sont enregistrés au
   premier démarrage : changer les variables ensuite ne change plus rien (voir « Repartir de zéro »).
   Laissez absentes `COMPTES_DEMO` et `IMPORT_AU_DEMARRAGE` (vraies par défaut) ; `COOKIE_SECURE` est déjà à `true`
   dans l'image.
5. Le premier déploiement construit l'image (5 à 10 minutes), applique les migrations Flyway puis importe les données
   (quelques minutes sur le petit processeur gratuit). Dans *Logs*, attendez la ligne « Championnats importés en … ms ».
   Vérifiez ensuite :
   - `https://fibb-api-xxxx.onrender.com/actuator/health` répond `{"status":"UP"}` ;
   - `https://fibb-api-xxxx.onrender.com/api/v1/saisons` renvoie les saisons (la 2026-2027 est « courante »).

## 3. Vercel (site)

1. Réveillez l'API (ouvrez son `/actuator/health` et attendez `UP`) : la construction du site l'interroge.
2. *Add New → Project*, importez `jpsly27/fibb`. Nom du projet : `fibb-demo` (adresse `https://fibb-demo.vercel.app`
   s'il est libre).
3. **Root Directory : `frontend`** (Next.js est détecté).
4. Variables d'environnement :
   - `API_URL` = l'adresse Render de l'étape 2 (`https://fibb-api-xxxx.onrender.com`, sans `/` final) ;
   - `SITE_URL` = l'adresse du site (`https://fibb-demo.vercel.app`, sans `/` final) : liens absolus, images de partage,
     `sitemap.xml`.
   - **N'ajoutez pas `SITE_DEMO`** : absente, elle garde le site hors des moteurs de recherche (`SITE_DEMO=false`
     serait pour le vrai site officiel).
5. *Deploy*. Si la construction échoue sur une erreur de lecture de l'API (API endormie), *Redeploy*.
6. Si l'adresse obtenue n'est pas celle mise dans `APP_URL` : corrigez `APP_URL` sur Render (le service redémarre) et
   `SITE_URL` sur Vercel, puis *Redeploy* sur Vercel.

## 4. Garder l'API éveillée

L'offre gratuite de Render met l'API en veille après 15 minutes sans visite ; le réveil prend environ une minute. Une
tâche gratuite sur [cron-job.org](https://cron-job.org) qui appelle `https://fibb-api-xxxx.onrender.com/actuator/health`
toutes les 10 minutes l'évite.

**Attention, mon-resto est sur le même compte Render** : les 750 heures gratuites par mois sont partagées entre tous les
services gratuits du compte. Deux API tenues éveillées en permanence (2 × 744 h) dépassent ce quota, et Render suspend
alors les services jusqu'au mois suivant. Activez la tâche de la démo FIBB les jours qui entourent le rendez-vous
seulement, ou mettez en pause celle de mon-resto pendant ce temps.

## 5. Avant et pendant le rendez-vous

- Ouvrez le site quelques minutes avant (réveil de l'API, pages en cache).
- Parcours conseillé : l'accueil (ballon jusqu'au panier, « Qui mène la danse ? »), la Ligue d'Or (classement,
  calendrier, statistiques, leaders, une feuille de match), les équipes nationales et leurs staffs 2027, les
  actualités, puis le bouton **Connexion** en haut à droite.
- Au back-office, la semaine passée montre le travail du lundi : feuilles déjà publiées, matchs « à saisir », un
  brouillon de Ligue d'Argent bloqué par une faute de frappe (les contrôles refusent la publication), à corriger puis
  publier : le classement public se met à jour aussitôt.
- Les quatre matchs de la 5e journée Hommes du 6 décembre 2026 (JCA-GLOBAL, FUSION-ABI SNIPERS, CBA-HYPERSONICS,
  AZUR-ASA) attendent leur score : dès que la FIBB le publie, saisissez-le au back-office (le score seul suffit). Tant
  qu'ils manquent, ABC (5 matchs joués) devance JCA et Hypersonics (4 joués) au classement.
- La session du back-office est gardée en mémoire : après une mise en veille ou un redéploiement de l'API, il faut se
  reconnecter.

## Mettre à jour

- Chaque `git push` sur `main` redéploie Vercel (si `frontend/` a changé) et Render (si `backend/` ou `data/` a changé,
  avec les filtres de l'étape 2).
- L'import ne tourne que sur une base vide : une modification des données écrites dans le code n'apparaît en ligne
  qu'après une remise à zéro. Pour les contenus (actualités, événements, sélections, pages), « Mettre à jour les
  contenus » suffit ; pour la saison de démonstration, « Repartir de zéro ». Ce qui est saisi au back-office est
  enregistré dans Neon et reste.

### Ajouter une actualité ou un événement

Le back-office ne gère que les matchs : actualités et événements sont écrits dans
`backend/adapters/src/main/java/org/fibb/adapters/imports/ImportContenus.java`, méthodes `actualitesSaison2026()`
(un appel `actualiteFibb(date, rubrique, titre, chapô, image, paragraphes…)` par article) et `evenementsSaison2026()`
(un appel `evenement(slug, titre, type, lieu, ville, début, fin, résumé, description, image, lien, démo)`).

1. Image (facultative) : déposez le fichier dans `data/media/news/`, puis lancez `node optimize-media.mjs` dans
   `scripts/` : il crée les WebP dans `data/web/news/` et l'entrée de `data/web/manifest.json`. Dans le code :
   `medias.media("news/<nom du fichier>").orElse(null)` (exemple : l'affiche du Quai 54, `AFFICHE_QUAI_54`). Les
   affiches en hauteur sont montrées entières, à taille d'affiche.
2. Essai en local : videz les contenus (requêtes ci-dessous, dans le Postgres de `docker-compose.yml`) et relancez
   l'API.
3. `git push` (avec les fichiers de `data/web`), puis « Mettre à jour les contenus » une fois Render redéployé.

### Ajouter les scores d'une journée (Ligue d'Or, Ligue de Bronze)

Les vrais résultats sont écrits dans `backend/adapters/src/main/java/org/fibb/adapters/imports/SaisonDemo.java`,
listes `OR_HOMMES_REELS`, `OR_DAMES_REELS`, `BRONZE_HOMMES_REELS` et `BRONZE_DAMES_REELS` : une ligne
`reel(journée, "date", domicile, score, score, extérieur)` par match, `forfait(…)` ou `reporte(…)` au besoin
(`simule(…)` : journée jouée mais non publiée, résultat de démonstration). Mettez à jour la note du championnat
(`NOTE_OR`, `NOTE_BRONZE_…`) et avancez la date de reprise de la suite simulée (`samedi19Decembre` dans `generer`).
Les journées suivantes restent simulées et sont recalculées pour que chaque équipe rencontre toutes les autres.

Les affiches simulées ne sont pas les vraies : ces scores ne se saisissent pas au back-office de la démo. Après le
`git push` et le redéploiement Render, faites « Repartir de zéro ».

### Feuilles « points par joueur » (hors Ligue d'Or)

Hors Ligue d'Or, la feuille de match fournie par la fédération ne donne que les points de chaque joueur. Une
compétition a donc un type de feuille par défaut (colonne `competition.feuilles_detaillees`, migration `V5`) : `true`
en Ligue d'Or (feuille complète FIBA LiveStats), `false` ailleurs dans la démo. Au back-office, l'éditeur propose
alors d'abord « Points par joueur » : points de chaque joueur et quarts-temps, publication bloquée si le total ne
donne pas le score. Le site n'affiche que ce qui existe : points, moyenne, meilleurs marqueurs et records de points,
sans rebonds ni évaluation à zéro. Pour changer le type par défaut d'un championnat (si la fédération fournit un
jour la feuille FIBA complète) :

```sql
update competition set feuilles_detaillees = true where id = 'n2-hommes-2026-2027';
```

Les feuilles déjà publiées gardent leur forme ; l'éditeur permet de choisir l'autre type match par match.

### Mettre à jour les contenus (actualités, événements, sélections, pages)

Les matchs et les saisies du back-office ne sont pas touchés.

1. Attendez la fin du déploiement Render (*Events* : « Deploy live »).
2. Neon, *SQL Editor* :
   ```sql
   update joueur set photo = null where photo like '/media/players/%';
   truncate actualite, video, album, photo, selection, selection_joueur, match_international, evenement, page,
     membre_organisation restart identity cascade;
   ```
3. Render : *Manual Deploy → Restart service*. Au démarrage, l'API voit qu'il n'y a plus d'actualité et réimporte
   tous les contenus (environ une minute).
4. Le site se met à jour tout seul en une à deux minutes (cache de 60 s) ; *Redeploy* sur Vercel pour aller plus vite.

### Repartir de zéro (régénérer la saison, changer les comptes)

1. Neon, *SQL Editor* : `drop schema public cascade; create schema public;` (efface tout, saisies du back-office
   comprises).
2. Render : changez si besoin les variables des comptes, puis *Manual Deploy → Restart service* (ou *Deploy latest
   commit*). L'API recrée les tables, réimporte tout et recrée les comptes.
3. Vercel : *Redeploy* pour vider le cache des pages.

## En cas de problème

- **Connexion au back-office refusée (403)** : `APP_URL` ne correspond pas exactement à l'adresse ouverte dans le
  navigateur (`https`, pas de `/` final). Les adresses d'aperçu de Vercel (`fibb-demo-git-…vercel.app`) sont refusées :
  utilisez l'adresse de production. Pour un nom de domaine en plus, `APP_ORIGINES` accepte plusieurs adresses séparées
  par des virgules (mettez-y aussi celle de Vercel).
- **Pages en erreur juste après un déploiement ou un réveil** : l'API démarre ou importe encore ; patientez puis
  rechargez.
- **L'API redémarre en boucle sur « Could not resolve placeholder 'ADMIN_EMAIL' »** : une des quatre variables des
  comptes manque sur Render.
- **Échec Flyway ou de connexion à la base** : l'hôte de `DB_URL` contient `-pooler` ou `?sslmode=require` manque.

## Limites de cette mise en ligne

- Vercel gratuit (Hobby) est réservé à un usage personnel et non commercial : très bien pour montrer la démo, mais si
  le contrat est signé, passez sur une offre payante ou sur l'hébergement de la fédération.
- Processeur très limité sur Render : les premières requêtes après un réveil ou un déploiement sont lentes.
- Le dépôt GitHub `jpsly27/fibb` est public : code, données et photos reprises du site actuel y sont visibles. Si
  vous le passez en privé, Vercel gratuit ne déploie un dépôt privé que si l'auteur du dernier commit est le compte
  GitHub relié à Vercel : réglez l'adresse des commits pour ce dépôt seulement
  (`git config user.email "<adresse du compte GitHub relié à Vercel>"`).
- Essai local de l'image (base `fibb_image` à créer dans le Postgres de `docker-compose.yml`) :
  `docker build -f backend/Dockerfile -t fibb-api .` puis
  `docker run -p 8096:8086 -e DB_URL=jdbc:postgresql://host.docker.internal:5436/fibb_image -e DB_USER=fibb
  -e DB_PASSWORD=<celui de docker-compose.yml> -e APP_URL=http://localhost:3002 -e COOKIE_SECURE=false
  -e ADMIN_EMAIL=… -e ADMIN_MOT_DE_PASSE=… -e STATS_EMAIL=… -e STATS_MOT_DE_PASSE=… fibb-api`.
