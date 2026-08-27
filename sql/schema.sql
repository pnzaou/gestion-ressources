-- =====================================================================
--  Examen JEE : Gestion des ressources (Spring MVC / JSP / REST / SOAP)
--
--  Script de creation de la base + jeu de donnees de demonstration.
--
--  Utilisation :
--     mysql -u root -p < sql/schema.sql
--
--  Remarque : la creation de la TABLE est facultative, Hibernate la genere
--  automatiquement grace a hibernate.hbm2ddl.auto=update. Seule la ligne
--  CREATE DATABASE est reellement obligatoire. Le CREATE TABLE est fourni
--  pour documenter le schema attendu et permettre d inserer les donnees
--  de demonstration.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS gestion_ressources_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE gestion_ressources_db;

-- ---------------------------------------------------------------------
--  Table ressource
--
--  Correspondance exacte avec le sujet :
--      ressources(id String, nom String, nature String, etat booleen)
--
--  id     : VARCHAR et non BIGINT AUTO_INCREMENT, puisque le sujet impose
--           un identifiant de type chaine. C est donc l application qui le
--           fournit (identifiant dit "assigne").
--  etat   : TINYINT(1) est le type reel de BOOLEAN en MySQL. Hibernate, lui,
--           genere un BIT(1) : les deux sont equivalents et interoperables,
--           le pilote JDBC lit l un comme l autre en boolean Java.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ressource (
    id     VARCHAR(40)  NOT NULL,
    nom    VARCHAR(120) NOT NULL,
    nature VARCHAR(60)  DEFAULT NULL,
    etat   TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    KEY idx_ressource_nature (nature),
    KEY idx_ressource_etat (etat)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Jeu de donnees de demonstration
--
--  INSERT IGNORE : rejouer le script ne provoque pas d erreur de doublon
--  sur la cle primaire.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO ressource (id, nom, nature, etat) VALUES
    ('RES-001', 'Videoprojecteur Epson EB-X51',        'Materiel informatique', 1),
    ('RES-002', 'Ordinateur portable Dell Latitude',   'Materiel informatique', 1),
    ('RES-003', 'Ecran Dell 27 pouces P2722H',         'Materiel informatique', 0),
    ('RES-004', 'Imprimante HP LaserJet Pro M404',     'Materiel informatique', 1),
    ('RES-005', 'Switch Cisco Catalyst 24 ports',      'Equipement reseau',     1),
    ('RES-006', 'Routeur MikroTik hEX S',              'Equipement reseau',     0),
    ('RES-007', 'Salle de conference A102',            'Salle',                 1),
    ('RES-008', 'Amphitheatre Cheikh Anta Diop',       'Salle',                 1),
    ('RES-009', 'Tableau blanc mobile',                'Mobilier',              1),
    ('RES-010', 'Lot de 30 chaises pliantes',          'Mobilier',              1),
    ('RES-011', 'Bureau reglable en hauteur',          'Mobilier',              0),
    ('RES-012', 'Minibus Toyota Hiace 15 places',      'Vehicule',              1),
    ('RES-013', 'Vehicule de service Toyota Corolla',  'Vehicule',              0),
    ('RES-014', 'Licence IntelliJ IDEA Ultimate',      'Logiciel',              1),
    ('RES-015', 'Licence Microsoft 365 Education',     'Logiciel',              1),
    ('RES-016', 'Ramette de papier A4 (carton de 5)',  'Fourniture',            1);

-- ---------------------------------------------------------------------
--  Verification rapide
-- ---------------------------------------------------------------------
-- SELECT id, nom, nature, etat FROM ressource ORDER BY nom;
-- SELECT nature, COUNT(*) AS total,
--        SUM(etat = 1) AS disponibles,
--        SUM(etat = 0) AS indisponibles
--   FROM ressource GROUP BY nature;
