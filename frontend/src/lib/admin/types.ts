// Réponses du back-office (/api/v1/auth, /api/v1/admin), miroir de adapters/responses/ReponsesAdmin.java.
// Comme pour le site, les champs nuls sont omis par l'API.
import type { Anomalie, CompetitionRef, EquipeRef, JoueurRef, Match, StatutMatch } from "@/lib/types";

export type Role = "ADMINISTRATEUR" | "STATISTICIEN";

export interface Compte {
  id: number;
  email: string;
  nom: string;
  role: Role;
  roleLibelle: string;
}

/** A_VENIR : pas encore joué ; A_SAISIR : joué, rien de saisi ; BROUILLON : saisie en cours ; PUBLIE ; REPORTE. */
export type EtatSaisie = "A_VENIR" | "A_SAISIR" | "BROUILLON" | "PUBLIE" | "REPORTE";

export interface BrouillonInfo {
  auteur: string;
  majLe: string;
}

export interface LigneSemaine {
  match: Match;
  etat: EtatSaisie;
  brouillon?: BrouillonInfo;
  erreurs: number;
  alertes: number;
}

export interface Semaine {
  debut: string;
  fin: string;
  precedente: string;
  suivante: string;
  competitions: CompetitionRef[];
  matchs: LigneSemaine[];
  /** Matchs des semaines passées toujours sans résultat. */
  enRetard: LigneSemaine[];
}

export interface PeriodeSaisie {
  numero: number;
  domicile?: number;
  exterieur?: number;
}

export interface LigneSaisie {
  equipeId: number;
  joueurId: number;
  titulaire?: boolean;
  minutes?: number;
  tirs2Reussis?: number;
  tirs2Tentes?: number;
  tirs3Reussis?: number;
  tirs3Tentes?: number;
  lfReussis?: number;
  lfTentes?: number;
  rebondsOffensifs?: number;
  rebondsDefensifs?: number;
  passes?: number;
  ballesPerdues?: number;
  interceptions?: number;
  contres?: number;
  fautes?: number;
  fautesProvoquees?: number;
  plusMoins?: number;
  /** Feuille « points par joueur » : seuls les points du joueur, le reste est ignoré. */
  points?: number;
}

export interface Saisie {
  statut: StatutMatch;
  scoreDomicile?: number;
  scoreExterieur?: number;
  forfaitEquipeId?: number;
  periodes: PeriodeSaisie[];
  lignes: LigneSaisie[];
}

export interface JoueurFeuille {
  joueur: JoueurRef;
  numero?: number;
}

export interface EquipeFeuille {
  equipe: EquipeRef;
  effectif: JoueurFeuille[];
}

export type ActionJournal =
  | "CONNEXION"
  | "BROUILLON"
  | "ABANDON"
  | "PUBLICATION"
  | "CORRECTION"
  | "REPORT"
  | "PROGRAMMATION";

export interface EntreeJournal {
  id: number;
  quand: string;
  auteur: string;
  action: ActionJournal;
  actionLibelle: string;
  matchId?: number;
  resume: string;
}

/** D'où vient la saisie affichée : rien encore, un brouillon, ou le résultat déjà publié. */
export type SourceSaisie = "NOUVELLE" | "BROUILLON" | "PUBLIEE";

export interface FeuilleSaisie {
  match: Match;
  competition: CompetitionRef;
  domicile: EquipeFeuille;
  exterieur: EquipeFeuille;
  saisie: Saisie;
  source: SourceSaisie;
  brouillon?: BrouillonInfo;
  anomalies: Anomalie[];
  historique: EntreeJournal[];
}

export interface ResultatSaisie {
  match: Match;
  anomalies: Anomalie[];
  publiable: boolean;
  publiee: boolean;
}
