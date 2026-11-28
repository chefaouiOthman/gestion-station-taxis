USE gestion_station_taxis;

INSERT INTO station (nom) VALUES ('Station Grands Taxis Demo');

INSERT INTO secteur (nom, station_id) VALUES
                                          ('Secteur Nord', 1), ('Secteur Sud', 1);

INSERT INTO file_attente (destination, secteur_id) VALUES
                                                       ('Mohammedia', 1), ('Rabat', 1), ('Settat', 2), ('El Jadida', 2);

INSERT INTO utilisateur (nom, login, mot_de_passe, role, secteur_id) VALUES
                                                                         ('Responsable Station', 'responsable', '$2b$10$tD.k7JIwDs/NmHaX.50bBOiduxXDqiVos60aI9xtXpL9tl4xehIzS', 'RESPONSABLE_STATION', NULL),
                                                                         ('Delegue Nord',        'delegue1',    '$2b$10$tD.k7JIwDs/NmHaX.50bBOiduxXDqiVos60aI9xtXpL9tl4xehIzS', 'DELEGUE', 1),
                                                                         ('Delegue Sud',         'delegue2',    '$2b$10$tD.k7JIwDs/NmHaX.50bBOiduxXDqiVos60aI9xtXpL9tl4xehIzS', 'DELEGUE', 2),
                                                                         ('Courtier Nord',       'courtier1',   '$2b$10$tD.k7JIwDs/NmHaX.50bBOiduxXDqiVos60aI9xtXpL9tl4xehIzS', 'COURTIER', 1),
                                                                         ('Courtier Sud',        'courtier2',   '$2b$10$tD.k7JIwDs/NmHaX.50bBOiduxXDqiVos60aI9xtXpL9tl4xehIzS', 'COURTIER', 2);

INSERT INTO taxi (immatriculation, capacite) VALUES
                                                 ('12345-A-1', 6), ('23456-B-6', 6), ('34567-C-7', 6),
                                                 ('45678-D-1', 6), ('56789-E-6', 6), ('67890-F-7', 6);

INSERT INTO chauffeur (nom, prenom, carte_professionnelle) VALUES
                                                               ('Alami',   'Youssef', 'CP-0001'), ('Bennani', 'Karim',  'CP-0002'),
                                                               ('Cherkai','Omar',   'CP-0003'), ('Doukkali','Hamza',  'CP-0004'),
                                                               ('Idrissi', 'Samir',   'CP-0005'), ('Tazi',    'Adil',   'CP-0006');

INSERT INTO affectation_chauffeur (taxi_id, chauffeur_id, date_debut) VALUES
                                                                          (1,1,NOW()), (2,2,NOW()), (3,3,NOW()), (4,4,NOW()), (5,5,NOW()), (6,6,NOW());