DROP DATABASE IF EXISTS gestion_station_taxis;
CREATE DATABASE gestion_station_taxis
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gestion_station_taxis;

CREATE TABLE station (
                         id  BIGINT AUTO_INCREMENT PRIMARY KEY,
                         nom VARCHAR(100) NOT NULL
);

CREATE TABLE secteur (
                         id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                         nom        VARCHAR(100) NOT NULL,
                         actif      BOOLEAN NOT NULL DEFAULT TRUE,
                         station_id BIGINT NOT NULL,
                         CONSTRAINT fk_secteur_station FOREIGN KEY (station_id) REFERENCES station(id),
                         UNIQUE KEY uq_secteur_nom (station_id, nom)
);

CREATE TABLE file_attente (
                              id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                              destination VARCHAR(100) NOT NULL,
                              actif       BOOLEAN NOT NULL DEFAULT TRUE,
                              secteur_id  BIGINT NOT NULL,
                              CONSTRAINT fk_file_secteur FOREIGN KEY (secteur_id) REFERENCES secteur(id),
                              UNIQUE KEY uq_file_destination (secteur_id, destination)
);

CREATE TABLE utilisateur (
                             id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                             nom          VARCHAR(100) NOT NULL,
                             login        VARCHAR(50)  NOT NULL,
                             mot_de_passe VARCHAR(100) NOT NULL,
                             role         VARCHAR(30)  NOT NULL,
                             actif        BOOLEAN NOT NULL DEFAULT TRUE,
                             secteur_id   BIGINT NULL,
                             CONSTRAINT fk_user_secteur FOREIGN KEY (secteur_id) REFERENCES secteur(id),
                             CONSTRAINT uq_user_login UNIQUE (login),
                             CONSTRAINT ck_user_role CHECK (role IN ('RESPONSABLE_STATION','DELEGUE','COURTIER')),
                             CONSTRAINT ck_user_secteur CHECK (
                                 (role = 'RESPONSABLE_STATION' AND secteur_id IS NULL)
                                     OR (role IN ('DELEGUE','COURTIER') AND secteur_id IS NOT NULL))
);

CREATE TABLE taxi (
                      id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                      immatriculation VARCHAR(20) NOT NULL,
                      capacite        INT NOT NULL,
                      actif           BOOLEAN NOT NULL DEFAULT TRUE,
                      CONSTRAINT uq_taxi_immat UNIQUE (immatriculation),
                      CONSTRAINT ck_taxi_capacite CHECK (capacite > 0)
);

CREATE TABLE chauffeur (
                           id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
                           nom                   VARCHAR(100) NOT NULL,
                           prenom                VARCHAR(100) NOT NULL,
                           carte_professionnelle VARCHAR(30)  NOT NULL,
                           actif                 BOOLEAN NOT NULL DEFAULT TRUE,
                           CONSTRAINT uq_chauffeur_carte UNIQUE (carte_professionnelle)
);

CREATE TABLE affectation_chauffeur (
                                       id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       taxi_id     BIGINT NOT NULL,
                                       chauffeur_id BIGINT NOT NULL,
                                       date_debut  DATETIME NOT NULL,
                                       date_fin    DATETIME NULL,
                                       CONSTRAINT fk_aff_taxi      FOREIGN KEY (taxi_id)      REFERENCES taxi(id),
                                       CONSTRAINT fk_aff_chauffeur FOREIGN KEY (chauffeur_id) REFERENCES chauffeur(id),
                                       CONSTRAINT ck_aff_dates CHECK (date_fin IS NULL OR date_fin >= date_debut),
                                       KEY idx_aff_taxi_fin      (taxi_id, date_fin),
                                       KEY idx_aff_chauffeur_fin (chauffeur_id, date_fin)
);

CREATE TABLE entree_file (
                             id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                             file_id      BIGINT NOT NULL,
                             taxi_id      BIGINT NOT NULL,
                             ordre        INT NOT NULL,
                             date_arrivee DATETIME NOT NULL,
                             etat         VARCHAR(20) NOT NULL,
                             motif_sortie VARCHAR(30) NULL,
                             date_sortie  DATETIME NULL,
                             taxi_actif   BIGINT GENERATED ALWAYS AS
                                 (IF(etat = 'EN_ATTENTE', taxi_id, NULL)) STORED,
                             ordre_actif  INT GENERATED ALWAYS AS
                                 (IF(etat = 'EN_ATTENTE', ordre, NULL)) STORED,
                             CONSTRAINT fk_entree_file FOREIGN KEY (file_id) REFERENCES file_attente(id),
                             CONSTRAINT fk_entree_taxi FOREIGN KEY (taxi_id) REFERENCES taxi(id),
                             CONSTRAINT ck_entree_ordre CHECK (ordre > 0),
                             CONSTRAINT ck_entree_motif CHECK (motif_sortie IS NULL OR motif_sortie IN
                                                                                       ('PANNE','PAUSE','CHANGEMENT_DESTINATION','REMPLACEMENT')),
                             CONSTRAINT ck_entree_etat CHECK (
                                 (etat = 'EN_ATTENTE' AND date_sortie IS NULL     AND motif_sortie IS NULL)
                                     OR (etat = 'PARTIE'     AND date_sortie IS NOT NULL AND motif_sortie IS NULL)
                                     OR (etat = 'SORTIE'     AND date_sortie IS NOT NULL AND motif_sortie IS NOT NULL)),
                             UNIQUE KEY uq_entree_taxi_actif  (taxi_actif),
                             UNIQUE KEY uq_entree_ordre_actif (file_id, ordre_actif),
                             KEY idx_entree_file_etat_ordre (file_id, etat, ordre),
                             KEY idx_entree_taxi_arrivee    (taxi_id, date_arrivee)
);

CREATE TABLE depart (
                        id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                        entree_file_id  BIGINT NOT NULL,
                        chauffeur_id    BIGINT NOT NULL,
                        date_heure      DATETIME NOT NULL,
                        places_occupees INT NOT NULL,
                        complet         BOOLEAN NOT NULL,
                        hors_ordre      BOOLEAN NOT NULL,
                        CONSTRAINT fk_depart_entree    FOREIGN KEY (entree_file_id) REFERENCES entree_file(id),
                        CONSTRAINT fk_depart_chauffeur FOREIGN KEY (chauffeur_id)   REFERENCES chauffeur(id),
                        CONSTRAINT uq_depart_entree UNIQUE (entree_file_id),
                        CONSTRAINT ck_depart_places CHECK (places_occupees >= 0),
                        KEY idx_depart_date (date_heure)
);

CREATE TABLE demande (
                         id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                         type               VARCHAR(30) NOT NULL,
                         statut             VARCHAR(20) NOT NULL,
                         date_creation      DATETIME NOT NULL,
                         date_decision      DATETIME NULL,
                         motif_transmission VARCHAR(255) NULL,
                         motif_decision     VARCHAR(255) NULL,
                         entree_file_id     BIGINT NOT NULL,
                         demandeur_id       BIGINT NOT NULL,
                         decideur_id        BIGINT NULL,
                         transmise_par_id   BIGINT NULL,
                         taxi_remplacant_id BIGINT NULL,
                         file_cible_id      BIGINT NULL,
                         entree_en_attente  BIGINT GENERATED ALWAYS AS
                             (IF(statut IN ('EN_ATTENTE','TRANSMISE'), entree_file_id, NULL)) STORED,
                         CONSTRAINT fk_dem_entree     FOREIGN KEY (entree_file_id)     REFERENCES entree_file(id),
                         CONSTRAINT fk_dem_demandeur  FOREIGN KEY (demandeur_id)       REFERENCES utilisateur(id),
                         CONSTRAINT fk_dem_decideur   FOREIGN KEY (decideur_id)        REFERENCES utilisateur(id),
                         CONSTRAINT fk_dem_transmise  FOREIGN KEY (transmise_par_id)   REFERENCES utilisateur(id),
                         CONSTRAINT fk_dem_remplacant FOREIGN KEY (taxi_remplacant_id) REFERENCES taxi(id),
                         CONSTRAINT fk_dem_file_cible FOREIGN KEY (file_cible_id)      REFERENCES file_attente(id),
                         CONSTRAINT ck_dem_type_val CHECK (type IN
                                                           ('REMPLACEMENT_VEHICULE','EXCEPTION_FIFO','PANNE','PAUSE','CHANGEMENT_DESTINATION')),
                         CONSTRAINT ck_dem_statut_val CHECK (statut IN
                                                             ('EN_ATTENTE','TRANSMISE','ACCEPTEE','REFUSEE','ANNULEE')),
                         CONSTRAINT ck_dem_type CHECK (
                             (type = 'REMPLACEMENT_VEHICULE' AND taxi_remplacant_id IS NOT NULL AND file_cible_id IS NULL)
                                 OR (type = 'CHANGEMENT_DESTINATION' AND file_cible_id IS NOT NULL AND taxi_remplacant_id IS NULL)
                                 OR (type IN ('EXCEPTION_FIFO','PANNE','PAUSE')
                                 AND taxi_remplacant_id IS NULL AND file_cible_id IS NULL)),
                         CONSTRAINT ck_dem_statut CHECK (
                             (statut = 'EN_ATTENTE' AND transmise_par_id IS NULL AND motif_transmission IS NULL
                                 AND decideur_id IS NULL AND date_decision IS NULL)
                                 OR (statut = 'TRANSMISE'  AND transmise_par_id IS NOT NULL AND motif_transmission IS NOT NULL)
                                 OR (statut IN ('ACCEPTEE','REFUSEE') AND decideur_id IS NOT NULL AND date_decision IS NOT NULL)
                                 OR (statut = 'ANNULEE')),
                         UNIQUE KEY uq_dem_entree_en_attente (entree_en_attente),
                         KEY idx_dem_statut_date (statut, date_creation)
);

CREATE TABLE historique (
                            id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                            date_heure      DATETIME NOT NULL,
                            type_operation  VARCHAR(30) NOT NULL,
                            ancienne_valeur VARCHAR(255) NULL,
                            nouvelle_valeur VARCHAR(255) NULL,
                            motif           VARCHAR(255) NULL,
                            utilisateur_id  BIGINT NOT NULL,
                            secteur_id      BIGINT NULL,
                            entree_file_id  BIGINT NULL,
                            demande_id      BIGINT NULL,
                            taxi_id         BIGINT NULL,
                            CONSTRAINT fk_hist_user    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id),
                            CONSTRAINT fk_hist_secteur FOREIGN KEY (secteur_id)     REFERENCES secteur(id),
                            CONSTRAINT fk_hist_entree  FOREIGN KEY (entree_file_id) REFERENCES entree_file(id),
                            CONSTRAINT fk_hist_demande FOREIGN KEY (demande_id)     REFERENCES demande(id),
                            CONSTRAINT fk_hist_taxi    FOREIGN KEY (taxi_id)        REFERENCES taxi(id),
                            CONSTRAINT ck_hist_type CHECK (type_operation IN
                                                           ('ARRIVEE','DEPART','CHANGEMENT_CHAUFFEUR','DEMANDE_CREEE','DEMANDE_TRANSMISE',
                                                            'DEMANDE_REPRISE','DEMANDE_ACCEPTEE','DEMANDE_REFUSEE','DEMANDE_ANNULEE')),
                            KEY idx_hist_secteur_date (secteur_id, date_heure),
                            KEY idx_hist_date (date_heure)
);