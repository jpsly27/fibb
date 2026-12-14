-- Feuilles « points par joueur » : hors Ligue d'Or, la feuille fournie par la fédération ne donne que les points de
-- chaque joueur. La ligne garde alors ses points dans `points` (les autres colonnes restent à 0, rien n'est inventé) ;
-- `points` est null pour une feuille complète, où les points se déduisent des tirs.
alter table ligne_stat add column points int check (points between 0 and 150);

-- Type de feuille attendu par défaut à la saisie : complète (FIBA LiveStats) ou points par joueur.
alter table competition add column feuilles_detaillees boolean not null default true;
