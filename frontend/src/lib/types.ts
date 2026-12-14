// Réponses de l'API Spring (/api/v1). Les champs nuls sont omis par le serveur : ils sont donc optionnels ici.

export type Genre = "HOMMES" | "DAMES";

export interface EquipeRef {
  id: number;
  nom: string;
  nomCourt?: string;
  nomClub?: string;
  slug: string;
  logo?: string;
  ville?: string;
  demo: boolean;
}

export interface JoueurRef {
  id: number;
  nom: string;
  slug: string;
  photo?: string;
  poste?: string;
  demo: boolean;
}

export interface CompetitionRef {
  id: string;
  nom: string;
  saisonId: string;
  division: string;
  divisionLibelle: string;
  genre: Genre;
  genreLibelle: string;
  journeesPrevues?: number;
  qualifiesPlayoffs: number;
  demo: boolean;
  note?: string;
  /** Feuille de match attendue : complète (FIBA LiveStats) ou seulement les points de chaque joueur. */
  feuillesDetaillees: boolean;
}

export interface Saison {
  id: string;
  libelle: string;
  debut?: string;
  fin?: string;
  courante: boolean;
}

export interface Periode {
  numero: number;
  libelle: string;
  domicile: number;
  exterieur: number;
}

export type StatutMatch = "PROGRAMME" | "TERMINE" | "FORFAIT" | "REPORTE";

export interface Match {
  id: number;
  competitionId: string;
  competitionNom?: string;
  phase: string;
  phaseLibelle: string;
  journee?: number;
  libelle?: string;
  dateHeure?: string;
  salle?: string;
  domicile: EquipeRef;
  exterieur: EquipeRef;
  statut: StatutMatch;
  scoreDomicile?: number;
  scoreExterieur?: number;
  vainqueurId?: number;
  forfaitEquipeId?: number;
  periodes: Periode[];
  prolongations: number;
  feuille: boolean;
  demo: boolean;
}

export interface ResumeCompetition {
  competition: CompetitionRef;
  equipes: number;
  matchsJoues: number;
  matchsTotal: number;
  journeeCourante?: number;
  champion?: EquipeRef;
}

export interface Journee {
  numero: number;
  debut?: string;
  fin?: string;
  joues: number;
  total: number;
}

export interface VueCompetition {
  resume: ResumeCompetition;
  equipes: { equipe: EquipeRef; groupe?: string }[];
  journees: Journee[];
}

export interface LigneClassement {
  rang: number;
  equipe: EquipeRef;
  joues: number;
  victoires: number;
  defaites: number;
  forfaits: number;
  pointsMarques: number;
  pointsEncaisses: number;
  difference: number;
  points: number;
  pctVictoires: number;
  moyennePour: number;
  moyenneContre: number;
  /** Cinq derniers résultats, le plus récent d'abord ("V" / "D"). */
  forme: string[];
  serie?: string;
  bilanDomicile: string;
  bilanExterieur: string;
  evolution?: number;
  qualifie: boolean;
}

export interface Classement {
  competition: CompetitionRef;
  qualifies?: number;
  groupes: { groupe: string; lignes: LigneClassement[] }[];
}

export interface Categorie {
  code: string;
  libelle: string;
  unite: string;
  pourcentage: boolean;
}

export interface Totaux {
  matchs: number;
  /** Matchs à feuille complète : seuls à compter hors points (0 : seuls les points sont connus). */
  matchsDetailles: number;
  titularisations: number;
  minutes: number;
  points: number;
  tirsReussis: number;
  tirsTentes: number;
  tirs2Reussis: number;
  tirs2Tentes: number;
  tirs3Reussis: number;
  tirs3Tentes: number;
  lfReussis: number;
  lfTentes: number;
  rebondsOffensifs: number;
  rebondsDefensifs: number;
  rebonds: number;
  passes: number;
  ballesPerdues: number;
  interceptions: number;
  contres: number;
  fautes: number;
  fautesProvoquees: number;
  plusMoins: number;
  evaluation: number;
  doubleDoubles: number;
  tripleDoubles: number;
  pctTirs?: number;
  pct2?: number;
  pct3?: number;
  pctLf?: number;
  pctEffectif?: number;
  pctReel?: number;
}

export interface Moyennes {
  minutes: number;
  points: number;
  rebonds: number;
  rebondsOffensifs: number;
  passes: number;
  interceptions: number;
  contres: number;
  ballesPerdues: number;
  fautes: number;
  tirs3Reussis: number;
  evaluation: number;
}

export interface StatsJoueur {
  joueur: JoueurRef;
  equipe: EquipeRef;
  numero?: number;
  totaux: Totaux;
  moyennes: Moyennes;
}

export interface StatsJoueurs {
  competition: CompetitionRef;
  tri?: string;
  joueurs: StatsJoueur[];
}

export interface StatsEquipe {
  equipe: EquipeRef;
  joues: number;
  victoires: number;
  pointsMarques: number;
  pointsEncaisses: number;
  pointsParMatch: number;
  pointsEncaissesParMatch: number;
  feuilles: number;
  attaque: Totaux;
  moyennes: Moyennes;
  defense: Totaux;
}

export interface StatsEquipes {
  competition: CompetitionRef;
  equipes: StatsEquipe[];
}

export interface Leader {
  rang: number;
  joueur: JoueurRef;
  equipe: EquipeRef;
  valeur: number;
  matchs: number;
}

export interface Leaders {
  competition: CompetitionRef;
  categories: { categorie: Categorie; leaders: Leader[] }[];
}

export interface Performance {
  categorie: Categorie;
  valeur: number;
  matchId?: number;
  joueur?: JoueurRef;
  equipe?: EquipeRef;
  adversaire?: EquipeRef;
  date?: string;
}

export interface Records {
  competition: CompetitionRef;
  individuels: { categorie: Categorie; performances: Performance[] }[];
  collectifs: { code: string; libelle: string; performance: Performance }[];
}

export interface VueJournee {
  competition: CompetitionRef;
  numero: number;
  matchs: Match[];
  meilleurs: Performance[];
}

export interface Serie {
  equipeA?: EquipeRef;
  equipeB?: EquipeRef;
  victoiresA: number;
  victoiresB: number;
  matchs: number[];
  vainqueur?: EquipeRef;
  terminee: boolean;
}

export interface Tableau {
  competition: CompetitionRef;
  tours: { phase: string; libelle: string; series: Serie[] }[];
  champion?: EquipeRef;
}

export interface LigneStat {
  joueur: JoueurRef;
  numero?: number;
  titulaire: boolean;
  minutes: number;
  points: number;
  tirs2Reussis: number;
  tirs2Tentes: number;
  tirs3Reussis: number;
  tirs3Tentes: number;
  lfReussis: number;
  lfTentes: number;
  rebondsOffensifs: number;
  rebondsDefensifs: number;
  rebonds: number;
  passes: number;
  ballesPerdues: number;
  interceptions: number;
  contres: number;
  fautes: number;
  fautesProvoquees: number;
  plusMoins?: number;
  evaluation: number;
  /** Ligne d'une feuille complète ; sinon seuls les points sont connus. */
  detaillee: boolean;
}

export interface FeuilleEquipe {
  equipe: EquipeRef;
  joueurs: LigneStat[];
  totaux?: Totaux;
}

export interface Anomalie {
  gravite: "ERREUR" | "ALERTE";
  code: string;
  message: string;
  equipe?: EquipeRef;
  joueur?: JoueurRef;
}

export interface FicheMatch {
  match: Match;
  competition?: CompetitionRef;
  domicile: FeuilleEquipe;
  exterieur: FeuilleEquipe;
  anomalies: Anomalie[];
  confrontations: Match[];
}

export interface FicheEquipe {
  equipe: EquipeRef;
  nomClub?: string;
  genre: Genre;
  competitions: CompetitionRef[];
  competition?: CompetitionRef;
  classement?: LigneClassement;
  effectif: { joueur: JoueurRef; numero?: number; age?: number; tailleCm?: number; nationalite?: string }[];
  statsJoueurs: StatsJoueur[];
  staff: { nom: string; fonction?: string; type: string }[];
  calendrier: Match[];
  stats?: StatsEquipe;
}

export interface FicheJoueur {
  joueur: {
    id: number;
    nom: string;
    slug: string;
    genre?: Genre;
    dateNaissance?: string;
    age?: number;
    tailleCm?: number;
    poste?: string;
    nationalite?: string;
    photo?: string;
    demo: boolean;
  };
  equipeActuelle?: EquipeRef;
  saisons: { competition: CompetitionRef; equipe: EquipeRef; numero?: number; totaux?: Totaux; moyennes?: Moyennes }[];
  journal: {
    matchId: number;
    date?: string;
    competitionId: string;
    equipe: EquipeRef;
    adversaire: EquipeRef;
    domicile: boolean;
    resultat?: "V" | "D";
    scorePour?: number;
    scoreContre?: number;
    stats: LigneStat;
  }[];
  meilleuresPerfs: Performance[];
}

export interface Media {
  src: string;
  largeur?: number;
  hauteur?: number;
  vignette?: string;
}

export interface Bloc {
  type: string;
  texte: string;
}

export interface ActualiteResume {
  id: number;
  slug: string;
  titre: string;
  chapo?: string;
  image?: Media;
  publieLe?: string;
  etiquettes?: string[];
  rubrique?: string;
  demo: boolean;
}

export interface Actualite extends ActualiteResume {
  corps: Bloc[];
}

export interface Video {
  id: number;
  slug: string;
  titre: string;
  youtubeId?: string;
  description?: string;
  vignette?: Media;
  publieLe?: string;
}

export interface AlbumResume {
  id: number;
  slug: string;
  titre: string;
  description?: string;
  publieLe?: string;
  nombrePhotos: number;
  couverture?: Media;
}

export interface Album extends AlbumResume {
  photos: Media[];
}

export interface Selection {
  id: string;
  genre: Genre;
  categorie: string;
  nom: string;
  surnom?: string;
  entraineur?: string;
  description?: string;
  ordre: number;
  demo: boolean;
  joueurs: {
    nom: string;
    numero?: number;
    poste?: string;
    tailleCm?: number;
    age?: number;
    club?: string;
    photo?: Media;
    demo: boolean;
  }[];
  matchs: {
    id: number;
    competition: string;
    date?: string;
    lieu?: string;
    adversaire: string;
    scoreCiv?: number;
    scoreAdversaire?: number;
    domicile: boolean;
    demo: boolean;
  }[];
}

export interface EvenementResume {
  id: number;
  slug: string;
  titre: string;
  type: string;
  lieu?: string;
  ville?: string;
  debut?: string;
  fin?: string;
  resume?: string;
  image?: Media;
  lien?: string;
  demo: boolean;
}

export interface Evenement extends EvenementResume {
  description: Bloc[];
}

export interface PageInstitutionnelle {
  code: string;
  titre: string;
  corps: Bloc[];
  image?: Media;
}

export interface MembreOrganisation {
  ordre: number;
  groupe?: string;
  fonction: string;
  nom: string;
}

export interface Page<T> {
  elements: T[];
  page: number;
  taille: number;
  total: number;
  pages: number;
}

export interface Recherche {
  joueurs: JoueurRef[];
  equipes: EquipeRef[];
  actualites: ActualiteResume[];
}

export interface Accueil {
  saison?: Saison;
  resultats: Match[];
  aVenir: Match[];
  classements: Classement[];
  leaders: Leaders[];
  actualites: ActualiteResume[];
  videos: Video[];
  evenements: EvenementResume[];
  competitions: ResumeCompetition[];
  chiffres?: { clubs: number; joueurs: number; competitions: number; matchsJoues: number; pointsMarques: number };
}
