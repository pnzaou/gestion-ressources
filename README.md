![statut](https://img.shields.io/badge/statut-termin%C3%A9-brightgreen.svg)
![Java](https://img.shields.io/badge/Java-11-orange)
![Maven](https://img.shields.io/badge/Maven-multi--modules-C71A36)
![Spring](https://img.shields.io/badge/Spring%20MVC-5.2.22-green)
![JSP](https://img.shields.io/badge/JSP-JSTL%201.2-yellowgreen)
![Tiles](https://img.shields.io/badge/Apache%20Tiles-3.0.8-blue)
![RESTEasy](https://img.shields.io/badge/JAX--RS-RESTEasy%203.1.4-red)
![JAX-WS](https://img.shields.io/badge/JAX--WS-Metro%202.3.5-purple)
![Hibernate](https://img.shields.io/badge/Hibernate-5.6.15-blueviolet)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![Tomcat](https://img.shields.io/badge/Tomcat-9-lightgrey)

# ISI Ressources — Gestion des ressources

> **Examen JEE** — reprise du projet [`springmvc-jsp`](https://gitlab.com/isidk/m1gl2026/springmvc-jsp)
> avec **un vrai système de stockage en base de données**, partagé par **les trois
> modules de la couche présentation**.

Application de gestion d'un parc de ressources (matériel informatique, mobilier,
véhicules, salles, logiciels…). Elle permet de **créer**, **consulter**,
**rechercher**, **modifier**, **changer l'état** et **supprimer** des ressources,
et affiche un tableau de bord calculé à partir des données réellement stockées en
base MySQL.

L'entité manipulée est celle imposée par le sujet :

```
ressources(id String, nom String, nature String, etat booléen)
```

La particularité de ce projet n'est pas l'application elle-même — elle est
volontairement simple — mais son **architecture** : une seule base, une seule
couche métier, **trois canaux de présentation** qui l'exploitent (une IHM web en
JSP, une API REST en JSON, un service SOAP en XML).

---

## Sommaire

1. [Le sujet et ce qui a été réalisé](#1-le-sujet-et-ce-qui-a-été-réalisé)
2. [Aperçu de l'application](#2-aperçu-de-lapplication)
3. [Environnement et prérequis](#3-environnement-et-prérequis)
4. [Installation et exécution](#4-installation-et-exécution)
5. [Architecture du projet](#5-architecture-du-projet)
6. [Le code expliqué, module par module](#6-le-code-expliqué-module-par-module)
7. [La vue : JSP + JSTL + Apache Tiles](#7-la-vue--jsp--jstl--apache-tiles)
8. [L'interface et le CSS](#8-linterface-et-le-css)
9. [Ce qui change par rapport au projet d'origine](#9-ce-qui-change-par-rapport-au-projet-dorigine)
10. [Vérifications effectuées](#10-vérifications-effectuées)
11. [Ce qu'il faut retenir](#11-ce-quil-faut-retenir)

---

## 1. Le sujet et ce qui a été réalisé

### L'énoncé

> Reproduire le projet `springmvc-jsp` en y intégrant un système de stockage
> dans une base de données **pour tous les modules de la couche présentation**.
> L'entité à prendre en compte est : `ressources(id String, nom String, nature String, etat booléen)`.

### La lecture qui en a été faite

Le projet d'origine est un projet Maven **multi-modules** dont la couche de
présentation compte **trois modules** :

| Module | Technologie | Rôle |
|--------|-------------|------|
| `ihm` | Spring MVC + JSP + JSTL + Tiles | interface web pour un humain |
| `api` | JAX-RS (RESTEasy) | API REST/JSON pour une application cliente |
| `webservices` | JAX-WS (Metro) | service SOAP/XML pour un système tiers |

Dans le projet d'origine, la persistance est **factice** : `StudentRepositoryImpl`
se contente de recréer un objet en mémoire et de le rendre.

```java
// springmvc-jsp — repository/dao/impl/StudentRepositoryImpl.java
@Override
public StudentEntity save(StudentEntity studentEntity) {
    return new StudentEntity(studentEntity.getNom(), ... );   // rien n'est stocké
}

@Override
public StudentEntity get(String matricule) {
    return new StudentEntity(null, null, matricule, null);    // objet vide
}
```

Le travail demandé consiste donc à **remplacer ce faux DAO par une vraie
persistance**, et à faire en sorte que les trois modules de présentation
travaillent tous sur cette même base.

### Ce qui a été livré

| # | Livrable | État |
|---|----------|------|
| 1 | Persistance réelle **Hibernate 5 + MySQL 8** dans le module `repository` | fait |
| 2 | Entité `ressource(id, nom, nature, etat)` conforme au sujet | fait |
| 3 | CRUD complet + recherche + filtres + statistiques dans la couche métier | fait |
| 4 | **`ihm`** : interface web complète (tableau de bord, inventaire, formulaires) | fait |
| 5 | **`api`** : 9 routes REST/JSON avec codes HTTP normalisés | fait |
| 6 | **`webservices`** : 8 opérations SOAP publiées dans un WSDL | fait |
| 7 | Script SQL, scripts de déploiement, jeu de données de démonstration | fait |
| 8 | Vérification bout en bout des 3 canaux sur Tomcat 9 + MySQL | fait |

**Le point clé de l'examen** : les trois modules ne dupliquent aucune logique. Ils
appellent tous la même interface `IRessourceService`, qui appelle le même DAO, qui
écrit dans la même table. Créer une ressource par SOAP la rend **immédiatement**
visible dans l'IHM et dans l'API — sans aucune synchronisation à écrire.

---

## 2. Aperçu de l'application

### 2.1 Tableau de bord

![Tableau de bord](docs/01-tableau-de-bord.jpg)

L'écran d'accueil réunit quatre zones :

| Zone | Rôle |
|------|------|
| **Bandeau supérieur** | Identité de l'application, titre et sous-titre de la page courante. C'est un **fragment Tiles** : il est écrit une seule fois pour toute l'application. |
| **Quatre cartes d'indicateurs** | Total, disponibles, indisponibles, natures distinctes. Ces chiffres sont **comptés par MySQL** (`SELECT count(...)`), jamais calculés dans la JSP. |
| **Jauge de disponibilité** | Le pourcentage est calculé en Java par `RessourceServiceImpl.statistiques()` ; la JSP ne fait que poser la largeur de la barre. |
| **Filtres par nature** | La liste vient d'un `SELECT DISTINCT nature` : elle s'enrichit toute seule quand on ajoute une nouvelle catégorie. |

### 2.2 Inventaire

![Inventaire](docs/02-inventaire.jpg)

Le tableau affiche une ligne par ressource avec sa pastille d'initiales (verte si
disponible, rouge sinon), son identifiant, son nom, sa nature, son état et trois
actions : **basculer l'état**, **modifier**, **supprimer**.

Les compteurs des filtres (`Toutes (16)`, `Disponibles (12)`, `Indisponibles (4)`)
proviennent des mêmes statistiques que le tableau de bord : une seule méthode
métier alimente les deux pages.

### 2.3 Recherche

![Recherche](docs/06-recherche.jpg)

La recherche porte simultanément sur l'**identifiant**, le **nom** et la
**nature**. Le formulaire utilise la méthode `GET` : le mot-clé reste visible dans
l'URL (`/ihm/ressources?q=salle`), ce qui rend le résultat partageable et
« bookmarkable ».

### 2.4 Formulaire de création

![Formulaire de création](docs/03-formulaire-creation.jpg)

L'identifiant est **facultatif** : laissé vide, il est généré par le service sous
la forme `RES-4F2A19`. C'est la conséquence directe du sujet, qui impose un
identifiant `String` : il n'y a pas d'`AUTO_INCREMENT` possible.

### 2.5 Formulaire de modification

![Formulaire de modification](docs/04-formulaire-modification.jpg)

C'est **le même fichier JSP** que pour la création. Seul l'indicateur
`modeEdition` change : le titre, l'URL d'envoi et le libellé du bouton s'adaptent,
et le champ identifiant passe en lecture seule — c'est la clé primaire, elle ne
se modifie pas.

### 2.6 Erreur de validation métier

![Erreur de validation](docs/10-erreur-validation.jpg)

L'identifiant doit être unique. Lorsqu'un doublon est détecté, le formulaire est
**réaffiché avec les valeurs déjà saisies** — l'utilisateur ne perd pas sa saisie —
et le message d'erreur apparaît en haut de page.

### 2.7 Message de confirmation

![Message de succès](docs/05-message-succes.jpg)

Après une écriture, l'utilisateur est redirigé vers l'inventaire et un bandeau vert
confirme l'opération. Le message survit à la redirection grâce aux **attributs
flash** de Spring.

### 2.8 Page d'erreur fonctionnelle

![Page d'erreur](docs/07-page-erreur.jpg)

Un identifiant inconnu ne produit pas une trace Java de Tomcat, mais une page
propre servie par un `@ExceptionHandler` du contrôleur.

### 2.9 Le module `api`

![API REST](docs/08-api-rest.jpg)

### 2.10 Le module `webservices`

![Service SOAP](docs/09-service-soap.jpg)

---

## 3. Environnement et prérequis

```
JDK        11            (le projet compile en --release 11)
Maven      3.9.x
Tomcat     9.0.x         indispensable : API javax.servlet, pas jakarta.servlet
MySQL      8.0           ou MariaDB 10.4+ via XAMPP
```

> ⚠️ **Tomcat 10 ou 11 ne fonctionnera pas.** Spring 5, RESTEasy 3 et JAX-WS RI 2.3
> utilisent le paquet `javax.*`. À partir de Tomcat 10, ce paquet a été renommé
> `jakarta.*` : les applications se déploieraient, mais toutes les URL
> renverraient une erreur 404 et les services web ne démarreraient pas.

### 3.1 Le pilotage des versions : `dependencyManagement`

Dans le projet d'origine, chaque module redéclare ses propres `<properties>` de
version. Ici, **toutes les versions sont fixées une seule fois** dans le POM
parent :

```xml
<!-- pom.xml (racine) -->
<properties>
    <spring.version>5.2.22.RELEASE</spring.version>
    <hibernate.version>5.6.15.Final</hibernate.version>
    <mysql.version>8.0.33</mysql.version>
    <tiles.version>3.0.8</tiles.version>
    <resteasy.version>3.1.4.Final</resteasy.version>
    <jaxws.version>2.3.5</jaxws.version>
    ...
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-webmvc</artifactId>
            <version>${spring.version}</version>
        </dependency>
        ...
    </dependencies>
</dependencyManagement>
```

Les modules enfants écrivent alors leurs dépendances **sans numéro de version** :

```xml
<!-- ihm/pom.xml -->
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-webmvc</artifactId>
</dependency>
```

`dependencyManagement` **ne déclare aucune dépendance** : il ne fait que fixer la
version de celles que les enfants déclareront. Résultat : il ne peut pas exister
deux versions de Spring dans le projet, donc pas de `NoSuchMethodError` au
déploiement.

### 3.2 Les dépendances principales, commentées

```xml
<!-- Le cœur : Spring MVC (DispatcherServlet, @Controller, view resolvers) -->
<dependency>
  <groupId>org.springframework</groupId>
  <artifactId>spring-webmvc</artifactId>
</dependency>

<!-- API Servlet : fournie par Tomcat, donc scope "provided".
     Elle ne doit PAS se retrouver dans WEB-INF/lib du .war,
     sinon conflit de chargement de classes avec celle du serveur. -->
<dependency>
  <groupId>javax.servlet</groupId>
  <artifactId>javax.servlet-api</artifactId>
  <scope>provided</scope>
</dependency>

<!-- JSTL : sans cette dépendance, les balises <c:forEach>, <c:if>
     sont affichées telles quelles dans le HTML. -->
<dependency>
  <groupId>javax.servlet</groupId>
  <artifactId>jstl</artifactId>
</dependency>

<!-- Apache Tiles 3 : assemblage des pages à partir de fragments -->
<dependency>
  <groupId>org.apache.tiles</groupId>
  <artifactId>tiles-jsp</artifactId>
</dependency>

<!-- ORM : Hibernate transforme les objets Java en lignes SQL -->
<dependency>
  <groupId>org.hibernate</groupId>
  <artifactId>hibernate-core</artifactId>
</dependency>

<!-- Pilote JDBC MySQL : nécessaire uniquement à l'exécution -->
<dependency>
  <groupId>mysql</groupId>
  <artifactId>mysql-connector-java</artifactId>
  <scope>runtime</scope>
</dependency>
```

Et la configuration du plugin WAR, indispensable ici :

```xml
<plugin>
  <artifactId>maven-war-plugin</artifactId>
  <configuration>
    <!-- Les modules web démarrent par Java Config :
         sans cette ligne, Maven refuserait de construire un .war sans web.xml. -->
    <failOnMissingWebXml>false</failOnMissingWebXml>
  </configuration>
</plugin>
```

### 3.3 Un conflit de bibliothèques réglé explicitement

Le module `webservices` cumule deux mondes : Hibernate (qui a besoin de JAXB pour
lire ses fichiers de configuration) et JAX-WS (qui a besoin de JAXB pour
sérialiser le XML des messages SOAP). Chacun apporte son propre moteur JAXB, sous
des coordonnées Maven différentes mais avec **les mêmes classes Java** :

| Apporté par | Coordonnées | Version | Classes fournies |
|-------------|-------------|---------|------------------|
| Hibernate | `org.glassfish.jaxb:jaxb-runtime` | 2.3.1 | `com.sun.xml.bind.*` |
| JAX-WS | `com.sun.xml.bind:jaxb-impl` | 2.3.5 | `com.sun.xml.bind.*` |

Les deux ensemble, ce sont les mêmes classes en double dans `WEB-INF/lib`, en deux
versions différentes : le chargeur de classes en prend une au hasard et peut
mélanger des méthodes de 2.3.1 avec des méthodes de 2.3.5. Le symptôme est un
`NoSuchMethodError` **au moment de répondre à une requête SOAP**, donc très loin
de la cause.

La correction est une exclusion Maven explicite :

```xml
<!-- webservices/pom.xml -->
<dependency>
    <groupId>com.groupeisi</groupId>
    <artifactId>metier</artifactId>
    <exclusions>
        <!-- moteur JAXB : celui de jaxws-rt (jaxb-impl 2.3.5) fait foi -->
        <exclusion>
            <groupId>org.glassfish.jaxb</groupId>
            <artifactId>jaxb-runtime</artifactId>
        </exclusion>
        <!-- API JAXB : celle de jakarta.xml.bind-api 2.3.3 fait foi -->
        <exclusion>
            <groupId>javax.xml.bind</groupId>
            <artifactId>jaxb-api</artifactId>
        </exclusion>
        <!-- API Activation : celle de jakarta.activation-api 1.2.2 fait foi -->
        <exclusion>
            <groupId>javax.activation</groupId>
            <artifactId>javax.activation-api</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

> 💡 Pour diagnostiquer ce genre de situation :
> `mvn -pl webservices dependency:tree` affiche l'arbre complet et montre qui
> tire quoi.

---

## 4. Installation et exécution

### Étape 1 — Récupérer le projet

```bash
git clone <url-de-votre-depot>
cd gestion-ressources
```

### Étape 2 — Créer la base de données

Le script `sql/schema.sql` crée la base, la table et un jeu de 16 ressources de
démonstration :

```bash
mysql -u root -p < sql/schema.sql
```

Sous **XAMPP** (Windows), le client MySQL n'est pas toujours dans le `PATH` :

```bash
"C:\xampp\mysql\bin\mysql.exe" -u root < sql/schema.sql
```

Contenu essentiel du script :

```sql
CREATE DATABASE IF NOT EXISTS gestion_ressources_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE gestion_ressources_db;

CREATE TABLE IF NOT EXISTS ressource (
    id     VARCHAR(40)  NOT NULL,
    nom    VARCHAR(120) NOT NULL,
    nature VARCHAR(60)  DEFAULT NULL,
    etat   TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    KEY idx_ressource_nature (nature),
    KEY idx_ressource_etat (etat)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
```

Deux choix méritent une explication :

- **`id VARCHAR(40)` et non `BIGINT AUTO_INCREMENT`.** Le sujet impose un
  identifiant `String`. La conséquence est importante : c'est l'**application**
  qui fournit la clé (on parle d'identifiant « assigné »), et c'est donc au code
  métier de garantir son unicité.
- **`etat TINYINT(1)`.** `BOOLEAN` en MySQL est un simple alias de `TINYINT(1)`.
  Hibernate, de son côté, génère un `BIT(1)`. Les deux sont interchangeables :
  le pilote JDBC lit l'un comme l'autre dans un `boolean` Java.

> 💡 En réalité, **seule la ligne `CREATE DATABASE` est obligatoire** : grâce à
> `hibernate.hbm2ddl.auto=update`, Hibernate crée lui-même la table au premier
> démarrage. Le `CREATE TABLE` documente le schéma attendu et permet d'insérer le
> jeu de données de démonstration.

### Étape 3 — Adapter les paramètres de connexion

`repository/src/main/resources/database.properties` :

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/gestion_ressources_db?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=root
db.password=

db.dialect=org.hibernate.dialect.MySQL8Dialect

hibernate.hbm2ddl.auto=update
hibernate.show_sql=true
hibernate.pool_size=10
```

| Paramètre | Explication |
|-----------|-------------|
| `characterEncoding=UTF-8` | Sans lui, « Vidéoprojecteur » est stocké en `Vid?oprojecteur`. |
| `serverTimezone=UTC` | Le pilote MySQL 8 refuse de se connecter si le fuseau n'est pas explicite. |
| `allowPublicKeyRetrieval=true` | Nécessaire avec l'authentification `caching_sha2_password` de MySQL 8 en connexion non chiffrée. |
| `hbm2ddl.auto=update` | `update` crée/complète le schéma. **Ne jamais mettre `create` en production** : la base serait vidée à chaque démarrage. |
| `show_sql=true` | Affiche dans la console le SQL réellement envoyé. Très formateur ; à passer à `false` en production. |

> **Détail qui compte pour l'examen :** ce fichier vit dans le module
> `repository`. Il est donc empaqueté dans `repository.jar`, lui-même embarqué
> dans le `WEB-INF/lib` des **trois** `.war`. Les trois modules de présentation
> partagent ainsi automatiquement la même configuration de base : il n'y a
> **qu'un seul endroit** à modifier pour changer de serveur MySQL.

> Si vous utilisez **MariaDB (XAMPP)**, vous pouvez remplacer le dialecte par
> `org.hibernate.dialect.MariaDB103Dialect`. Le projet a été testé avec succès
> sur MariaDB 10.4 en gardant `MySQL8Dialect`, mais le dialecte dédié reste plus
> sûr.

### Étape 4 — Construire les modules

```bash
mvn clean install
```

Maven construit les six modules dans l'ordre imposé par leurs dépendances
(le *reactor*) :

```
common → repository → metier → ihm → api → webservices
```

Trois fichiers `.war` sont produits :

```
ihm/target/ihm.war
api/target/api.war
webservices/target/webservices.war
```

### Étape 5 — Déployer sur Tomcat 9

```bash
cp ihm/target/ihm.war          $CATALINA_HOME/webapps/
cp api/target/api.war          $CATALINA_HOME/webapps/
cp webservices/target/webservices.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh          # startup.bat sous Windows
```

Un script fait les deux étapes d'un coup :

```bash
./scripts/deploy-tomcat.sh /chemin/vers/apache-tomcat-9
```

```bat
scripts\deploy-tomcat.bat C:\java-dev-tools\apache-tomcat-9.0.112
```

### Étape 6 — Ouvrir l'application

| Module | URL |
|--------|-----|
| Interface web | <http://localhost:8080/ihm/> |
| API REST | <http://localhost:8080/api/> |
| Service SOAP | <http://localhost:8080/webservices/> |
| WSDL | <http://localhost:8080/webservices/ressourceWebService?wsdl> |

<details>
<summary><b>Alternative : lancer depuis IntelliJ IDEA</b></summary>

1. `Run` → `Edit Configurations…` → `+` → `Tomcat Server` → `Local`
2. Onglet **Server** : sélectionner l'installation de Tomcat 9 et le JDK 11
3. Onglet **Deployment** : `+` → `Artifact…` et ajouter **les trois**
   `ihm:war exploded`, `api:war exploded`, `webservices:war exploded`
4. Renseigner les **Application context** : `/ihm`, `/api`, `/webservices`
5. `Apply` puis `Run`

</details>

### Vérifier que la base répond bien

```bash
mysql -u root -e "SELECT id, nom, nature, etat FROM gestion_ressources_db.ressource LIMIT 5;"
```

```
id        nom                                  nature                 etat
RES-001   Videoprojecteur Epson EB-X51         Materiel informatique  1
RES-002   Ordinateur portable Dell Latitude    Materiel informatique  1
RES-003   Ecran Dell 27 pouces P2722H          Materiel informatique  0
RES-004   Imprimante HP LaserJet Pro M404      Materiel informatique  1
RES-005   Switch Cisco Catalyst 24 ports       Equipement reseau      1
```

---

## 5. Architecture du projet

### 5.1 Les six modules et leurs dépendances

```
                       ┌──────────────────────────────┐
                       │        COUCHE PRÉSENTATION   │
                       ├──────────┬─────────┬─────────┤
                       │   ihm    │   api   │webservices│
                       │ JSP/JSTL │ JSON    │   SOAP   │
                       │  Tiles   │ JAX-RS  │  JAX-WS  │
                       └────┬─────┴────┬────┴────┬─────┘
                            │          │         │
                            └──────────┼─────────┘
                                       ▼
                            ┌────────────────────┐
                            │       metier       │   règles de gestion
                            │  IRessourceService │   validation, unicité
                            └─────────┬──────────┘   génération d'id
                                      │
                            ┌─────────▼──────────┐
                            │     repository     │   Hibernate 5
                            │ IRessourceRepository│  HQL + Criteria
                            └─────────┬──────────┘
                                      │ JDBC
                                      ▼
                            ┌────────────────────┐
                            │   MySQL 8 / table  │
                            │      ressource     │
                            └────────────────────┘

              common  ────────►  utilisé par TOUS (le DTO Ressource)
```

**La règle de dépendance est à sens unique** : la présentation connaît le métier,
le métier connaît la persistance, jamais l'inverse. Le module `repository` ignore
totalement l'existence de HTTP, de JSON et de SOAP — c'est ce qui permettrait
d'ajouter demain un quatrième canal (une application mobile, un batch) sans
toucher à une seule ligne de la persistance.

### 5.2 Arborescence

```
gestion-ressources/
├── pom.xml                              ← POM parent : modules + versions
├── README.md
├── docs/                                ← captures d'écran de ce README
├── scripts/
│   ├── deploy-tomcat.sh                 ← build + copie des 3 .war
│   └── deploy-tomcat.bat
├── sql/
│   └── schema.sql                       ← base + table + 16 ressources
│
├── common/                              ← LE DTO PARTAGÉ (aucune dépendance)
│   └── src/main/java/com/groupeisi/common/dto/
│       └── Ressource.java
│
├── repository/                          ← PERSISTANCE
│   └── src/main/
│       ├── java/com/groupeisi/repository/
│       │   ├── config/
│       │   │   ├── HibernateUtil.java        ← SessionFactory (singleton)
│       │   │   └── PropertiesReader.java     ← lecture du .properties
│       │   ├── entity/RessourceEntity.java   ← @Entity, mappée sur la table
│       │   ├── dao/
│       │   │   ├── Repository.java           ← contrat CRUD générique <T, ID>
│       │   │   ├── RepositoryImpl.java       ← socle Hibernate générique
│       │   │   ├── IRessourceRepository.java ← contrat spécifique
│       │   │   └── impl/RessourceRepositoryImpl.java  ← requêtes HQL
│       │   └── exception/DataAccessException.java
│       └── resources/database.properties     ← partagé par les 3 .war
│
├── metier/                              ← RÈGLES DE GESTION
│   └── src/main/java/com/groupeisi/metier/
│       ├── config/MetierContext.java         ← contexte Spring pour api/webservices
│       ├── exception/
│       │   ├── EntityNotFoundException.java
│       │   ├── EntityAlreadyExistsException.java
│       │   └── ValidationException.java
│       └── service/
│           ├── IRessourceService.java
│           ├── impl/RessourceServiceImpl.java
│           └── mapper/RessourceMapper.java   ← Entity ⇄ DTO
│
├── ihm/                                 ← PRÉSENTATION 1 : web
│   └── src/main/
│       ├── java/com/groupeisi/ihm/
│       │   ├── MyServletInitializer.java     ← démarrage (remplace web.xml)
│       │   ├── config/SpringWebConfig.java   ← Spring MVC + Tiles
│       │   └── controller/RessourceController.java
│       ├── resources/logback.xml
│       └── webapp/
│           ├── WEB-INF/
│           │   ├── web.xml                   ← minimal (absolute-ordering)
│           │   ├── defs/tiles.xml            ← définitions Tiles
│           │   └── views/
│           │       ├── layouts/baseLayout.jsp
│           │       ├── fragments/{header,menu,footer}.jsp
│           │       └── pages/{dashboard,ressources,form,erreur}.jsp
│           └── resources/css/style.css       ← CSS écrit à la main
│
├── api/                                 ← PRÉSENTATION 2 : REST
│   ├── http/ressources.http                  ← requêtes prêtes à exécuter
│   └── src/main/
│       ├── java/com/groupeisi/api/
│       │   ├── config/ConfigApplication.java ← @ApplicationPath("/rest")
│       │   ├── controller/RessourceController.java
│       │   ├── dto/ApiError.java             ← corps JSON standard des erreurs
│       │   └── exception/*ExceptionMapper.java  ← exceptions → codes HTTP
│       └── webapp/
│           ├── index.jsp                     ← documentation des routes
│           └── WEB-INF/{web.xml,jboss-deployment-structure.xml}
│
└── webservices/                         ← PRÉSENTATION 3 : SOAP
    └── src/main/
        ├── java/com/groupeisi/webservices/
        │   ├── dto/{RessourceXml,RessourceXmlResponse,RessourceXmlListResponse}.java
        │   ├── mapper/RessourceXmlMapper.java
        │   └── service/{RessourceWebService,RessourceWebServiceImpl}.java
        └── webapp/
            ├── index.jsp
            └── WEB-INF/{web.xml,sun-jaxws.xml}
```

### 5.3 Le flux d'une requête

```
  Navigateur                Client REST              Client SOAP
  GET /ihm/ressources?q=x   GET /api/rest/...        POST /webservices/...
        │                         │                        │
        ▼                         ▼                        ▼
 ┌──────────────┐        ┌────────────────┐       ┌─────────────────┐
 │Dispatcher    │        │ RESTEasy       │       │ WSServlet       │
 │Servlet       │        │ (JAX-RS)       │       │ (JAX-WS)        │
 └──────┬───────┘        └───────┬────────┘       └────────┬────────┘
        │                        │                         │
 ┌──────▼───────┐        ┌───────▼────────┐       ┌────────▼────────┐
 │ihm.Ressource │        │api.Ressource   │       │RessourceWeb     │
 │Controller    │        │Controller      │       │ServiceImpl      │
 └──────┬───────┘        └───────┬────────┘       └────────┬────────┘
        │                        │                         │
        └────────────────────────┼─────────────────────────┘
                                 ▼
                    ┌────────────────────────┐
                    │  RessourceServiceImpl  │  validation, unicité,
                    │  (@Service)            │  génération d'identifiant
                    └───────────┬────────────┘
                                ▼
                    ┌────────────────────────┐
                    │ RessourceRepositoryImpl│  HQL + API Criteria
                    │ (@Repository)          │
                    └───────────┬────────────┘
                                ▼
                    ┌────────────────────────┐
                    │  Hibernate 5 → JDBC    │
                    └───────────┬────────────┘
                                ▼
                        MySQL : table ressource
```

**Pourquoi autant de couches pour une application aussi simple ?** Parce que chaque
couche n'a qu'une seule raison de changer : le DAO change si l'on change de base,
le service si les règles de gestion évoluent, le contrôleur si les URL changent,
la JSP si le design change. C'est précisément ce que l'on demande à une
architecture en couches — et c'est ce qui rend possible la coexistence de trois
présentations sans duplication.

---

## 6. Le code expliqué, module par module

### 6.1 Module `common` — le DTO partagé

```java
public class Ressource implements Serializable {
    private String  id;       // identifiant fonctionnel (clé primaire)
    private String  nom;      // libellé
    private String  nature;   // catégorie
    private boolean etat;     // true = disponible, false = indisponible
    ...
}
```

Ce module n'a **aucune dépendance** : ni Spring, ni Hibernate. C'est volontaire.
Il est importé par tous les autres ; s'il dépendait d'une bibliothèque, celle-ci
remonterait partout par transitivité et le DTO cesserait d'être un simple objet
Java.

Trois détails :

- **`implements Serializable`** : l'objet peut être placé en session HTTP et
  sérialisé par Jackson (JSON) comme par JAXB (XML).
- **Constructeur vide obligatoire** : Spring (liaison des formulaires), Jackson et
  JAXB instancient l'objet par réflexion.
- **`equals`/`hashCode` sur l'`id`** : deux ressources sont identiques si elles
  portent le même identifiant.

### 6.2 Module `repository` — la vraie persistance

#### La `SessionFactory` : `HibernateUtil`

```java
public final class HibernateUtil {

    private static SessionFactory sessionFactory;

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            PropertiesReader reader = new PropertiesReader("database.properties");

            Properties settings = new Properties();
            settings.put(AvailableSettings.DRIVER,  reader.getProperty("db.driver"));
            settings.put(AvailableSettings.URL,     reader.getProperty("db.url"));
            settings.put(AvailableSettings.USER,    reader.getProperty("db.username"));
            settings.put(AvailableSettings.PASS,    reader.getProperty("db.password", ""));
            settings.put(AvailableSettings.DIALECT, reader.getProperty("db.dialect"));

            // C'est cette ligne qui crée la table automatiquement
            settings.put(AvailableSettings.HBM2DDL_AUTO,
                    reader.getProperty("hibernate.hbm2ddl.auto", "update"));

            Configuration configuration = new Configuration();
            configuration.setProperties(settings);
            configuration.addAnnotatedClass(RessourceEntity.class);   // ← chaque @Entity

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties())
                    .build();

            sessionFactory = configuration.buildSessionFactory(serviceRegistry);
        }
        return sessionFactory;
    }
}
```

**Pourquoi un singleton ?** La `SessionFactory` est un objet *lourd* : elle analyse
toutes les entités, construit les métadonnées de mapping et ouvre un pool de
connexions JDBC. La construire à chaque requête HTTP écroulerait les performances.
On la construit une fois, puis chaque opération ouvre à partir d'elle une
`Session` légère, aussitôt refermée.

Le mot-clé `synchronized` protège contre le cas où deux requêtes HTTP simultanées
arriveraient au tout premier démarrage et tenteraient de créer deux
`SessionFactory` concurrentes, donc deux pools de connexions.

#### L'entité JPA

```java
@Entity
@Table(name = "ressource")
public class RessourceEntity implements Serializable {

    @Id
    @Column(name = "id", nullable = false, length = 40)
    private String id;                 // ← PAS de @GeneratedValue

    @Column(name = "nom", nullable = false, length = 120)
    private String nom;

    @Column(name = "nature", length = 60)
    private String nature;

    @Column(name = "etat", nullable = false)
    private boolean etat;
}
```

| Annotation | Traduction SQL générée |
|------------|------------------------|
| `@Entity` + `@Table(name="ressource")` | `CREATE TABLE ressource (…)` |
| `@Id` | `PRIMARY KEY (id)` |
| `@Column(length = 40)` | `VARCHAR(40)` |
| `@Column(nullable = false)` | `NOT NULL` |
| `boolean etat` | `BIT(1)` (équivalent de `TINYINT(1)`) |

**L'absence de `@GeneratedValue` est le point le plus important de cette classe.**
Le sujet impose un identifiant `String` : il ne peut donc pas être auto-incrémenté
par la base. On parle d'**identifiant assigné**. Conséquence directe : Hibernate ne
peut plus deviner tout seul si un objet est neuf (INSERT) ou déjà présent
(UPDATE) — avec un `Long` auto-incrémenté, il lui suffisait de regarder si l'id
était `null`. C'est donc la **couche métier** qui devra trancher, en vérifiant
explicitement l'existence de l'identifiant.

#### Le DAO générique

`Repository.java` définit un contrat CRUD réutilisable, **paramétré sur deux
types** :

```java
public interface Repository<T, ID> {
    T save(T entity);
    T update(T entity);
    boolean delete(ID id);
    Optional<T> findById(ID id);
    List<T> findAll();
    long count();
    boolean existsById(ID id);
}
```

Le second paramètre `ID` est générique justement parce que le sujet impose un
`String` et non le traditionnel `Long`. `Optional` est préféré à un retour `null` :
le compilateur force alors l'appelant à traiter explicitement le cas
« non trouvé ».

`RepositoryImpl.java` en fournit l'implémentation Hibernate :

```java
public abstract class RepositoryImpl<T, ID> implements Repository<T, ID> {

    /** Nécessaire car le type générique T est effacé à la compilation. */
    private final Class<T> entityClass;

    protected RepositoryImpl(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public T save(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.save(entity);            // identifiant assigné → INSERT
            transaction.commit();
            return entity;
        } catch (Exception e) {
            rollback(transaction);           // ← on annule tout en cas d'échec
            throw new DataAccessException("Echec de l enregistrement en base", e);
        }
    }

    /** Lecture via l'API Criteria de JPA : typée et immunisée contre l'injection SQL. */
    @Override
    public List<T> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<T> query = cb.createQuery(entityClass);
            Root<T> root = query.from(entityClass);
            query.select(root).orderBy(cb.asc(root.get("nom")));
            return session.createQuery(query).getResultList();
        } catch (Exception e) {
            throw new DataAccessException("Echec de la lecture de la liste", e);
        }
    }
}
```

Trois choix techniques importants :

- **Une `Session` par opération**, ouverte et refermée par le
  `try-with-resources`. Conserver une `Session` dans un attribut d'instance
  provoquerait des fuites de connexions et des mélanges de données entre
  utilisateurs simultanés.
- **`rollback()` systématique en cas d'exception**, pour ne jamais laisser la base
  dans un état incohérent (une écriture à moitié faite).
- **`merge()` plutôt que `update()`** en modification : `merge` fonctionne même si
  une instance portant le même identifiant est déjà attachée à la session.

#### Le DAO spécifique et le HQL

```java
@Repository
public class RessourceRepositoryImpl extends RepositoryImpl<RessourceEntity, String>
        implements IRessourceRepository {

    public RessourceRepositoryImpl() {
        super(RessourceEntity.class);
    }

    @Override
    public List<RessourceEntity> rechercher(String motCle) {
        if (motCle == null || motCle.trim().isEmpty()) {
            return findAll();
        }
        String hql = "FROM RessourceEntity r "
                + "WHERE lower(r.id)     LIKE :motCle "
                + "   OR lower(r.nom)    LIKE :motCle "
                + "   OR lower(r.nature) LIKE :motCle "
                + "ORDER BY r.nom ASC";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, RessourceEntity.class)
                    .setParameter("motCle", "%" + motCle.trim().toLowerCase() + "%")
                    .getResultList();
        }
    }
}
```

> 🔒 **Sécurité.** Le paramètre nommé `:motCle` n'est pas une coquetterie. Écrire
> `"… LIKE '%" + motCle + "%'"` ouvrirait la porte à l'**injection SQL** : un
> utilisateur saisissant `' OR '1'='1` récupérerait toute la table. Avec un
> paramètre nommé, la valeur est transmise séparément au pilote JDBC et ne peut
> jamais être interprétée comme du code.

Noter aussi que le HQL manipule des **noms de classes et d'attributs Java**
(`RessourceEntity`, `r.nom`), pas des noms de tables et de colonnes SQL.

Enfin, les comptages sont délégués à la base :

```java
@Override
public long countByEtat(boolean etat) {
    String hql = "SELECT count(r) FROM RessourceEntity r WHERE r.etat = :etat";
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
        return session.createQuery(hql, Long.class)
                .setParameter("etat", etat)
                .getSingleResult();
    }
}
```

On aurait pu charger toutes les lignes puis compter en Java — c'est ce que fait
souvent un débutant. Ici la base ne renvoie qu'un seul entier : le réseau et la
mémoire du serveur d'application sont préservés.

### 6.3 Module `metier` — les règles de gestion

#### Le mapper Entity ⇄ DTO

```java
public interface RessourceMapper {

    static RessourceEntity toEntity(Ressource ressource) { ... }
    static Ressource       toDto(RessourceEntity entity) { ... }

    static List<Ressource> toDtoList(List<RessourceEntity> entities) {
        return entities.stream()
                .map(RessourceMapper::toDto)
                .collect(Collectors.toList());
    }
}
```

**Pourquoi ne pas exposer directement l'entité ?** Trois raisons :

1. l'entité est liée à Hibernate (proxies, chargement paresseux) ; la sérialiser
   en JSON ou en XML provoque des erreurs difficiles à diagnostiquer ;
2. elle expose le schéma exact de la base à l'extérieur : renommer une colonne
   casserait alors l'API publique ;
3. le DTO permet de choisir précisément ce que l'on publie.

#### Le service : là où vivent les règles

```java
@Service
public class RessourceServiceImpl implements IRessourceService {

    private final IRessourceRepository ressourceRepository;

    /** Injection par constructeur : dépendance obligatoire et immuable. */
    @Autowired
    public RessourceServiceImpl(IRessourceRepository ressourceRepository) {
        this.ressourceRepository = ressourceRepository;
    }

    @Override
    public Ressource save(Ressource ressource) {
        valider(ressource);

        String id = normaliserId(ressource.getId());
        if (id.isEmpty()) {
            id = genererId();                                    // aucun id fourni
        } else if (ressourceRepository.existsById(id)) {
            throw new EntityAlreadyExistsException(
                    "L identifiant " + id + " est deja utilise par une autre ressource.");
        }

        RessourceEntity entity = new RessourceEntity(
                id, ressource.getNom().trim(), ressource.getNature().trim(), ressource.isEtat());

        return RessourceMapper.toDto(ressourceRepository.save(entity));
    }
}
```

**Injection par constructeur plutôt que par attribut** : la dépendance devient
obligatoire (impossible de construire le service sans DAO), l'attribut peut être
`final` donc immuable, et la classe reste testable sans Spring puisqu'il suffit de
passer un faux DAO au constructeur.

**La génération de l'identifiant** est la réponse directe à la contrainte du sujet :

```java
private String genererId() {
    String candidat;
    do {
        candidat = "RES-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    } while (ressourceRepository.existsById(candidat));
    return candidat;
}
```

L'identifiant étant une chaîne, il n'y a pas d'auto-incrément possible. On tire
les 6 premiers caractères d'un UUID, ce qui évite pratiquement toute collision
sans avoir à interroger la table ; la boucle de sécurité couvre le cas résiduel.

**La normalisation** évite un piège classique :

```java
private String normaliserId(String id) {
    return id == null ? "" : id.trim().toUpperCase();
}
```

Sans elle, `res-01` et `RES-01` seraient deux ressources distinctes en base — alors
que pour un utilisateur, c'est manifestement la même.

**La modification ne touche jamais la clé primaire :**

```java
@Override
public Ressource update(String id, Ressource ressource) {
    valider(ressource);

    RessourceEntity existante = ressourceRepository.findById(normaliserId(id))
            .orElseThrow(() -> new EntityNotFoundException(
                    "Aucune ressource trouvee pour l identifiant " + id));

    // On ne recopie que les champs modifiables
    existante.setNom(ressource.getNom().trim());
    existante.setNature(ressource.getNature().trim());
    existante.setEtat(ressource.isEtat());

    return RessourceMapper.toDto(ressourceRepository.update(existante));
}
```

**Les statistiques** utilisent un `LinkedHashMap` :

```java
@Override
public Map<String, Object> statistiques() {
    long total       = ressourceRepository.count();
    long disponibles = ressourceRepository.countByEtat(true);

    Map<String, Object> stats = new LinkedHashMap<>();
    stats.put("total",             total);
    stats.put("disponibles",       disponibles);
    stats.put("indisponibles",     total - disponibles);
    stats.put("natures",           (long) ressourceRepository.naturesDistinctes().size());
    stats.put("tauxDisponibilite", total == 0 ? 0 : Math.round(disponibles * 100d / total));
    return stats;
}
```

`LinkedHashMap` et non `HashMap` : il conserve l'ordre d'insertion, donc l'ordre
d'affichage des cartes dans la vue.

#### Les exceptions métier

| Exception | Sens | ihm | api | webservices |
|-----------|------|-----|-----|-------------|
| `ValidationException` | données invalides | formulaire réaffiché | `400 Bad Request` | SOAP Fault |
| `EntityAlreadyExistsException` | identifiant déjà pris | formulaire réaffiché | `409 Conflict` | SOAP Fault |
| `EntityNotFoundException` | identifiant inconnu | page d'erreur | `404 Not Found` | SOAP Fault |
| `DataAccessException` | panne technique | page d'erreur | `503 Service Unavailable` | SOAP Fault |

C'est ce tableau qui matérialise la séparation des responsabilités : **la couche
métier lève une exception Java, chaque module de présentation la traduit dans son
propre langage.** Le métier n'a jamais besoin de savoir ce qu'est un code HTTP.

#### `MetierContext` : le pont vers les modules non-Spring

```java
public final class MetierContext {

    private static final String[] PAQUETS_A_SCANNER = {
            "com.groupeisi.metier",
            "com.groupeisi.repository"
    };

    private static ApplicationContext context;

    public static synchronized ApplicationContext getContext() {
        if (context == null) {
            context = new AnnotationConfigApplicationContext(PAQUETS_A_SCANNER);
        }
        return context;
    }

    public static IRessourceService ressourceService() {
        return getContext().getBean(IRessourceService.class);
    }
}
```

Le module `ihm` a une `DispatcherServlet` : Spring y crée et injecte lui-même les
beans. Les modules `api` (JAX-RS) et `webservices` (JAX-WS), eux, sont instanciés
par leur propre runtime, qui ignore tout de Spring. Ils doivent donc **demander**
le service métier à un contexte Spring.

Dans le projet d'origine, chaque classe écrivait dans son constructeur :

```java
// springmvc-jsp — répété dans api/StudentController ET webservices/StudentWebServiceImpl
ApplicationContext context = new AnnotationConfigApplicationContext(
        "com.groupeisi.metier", "com.groupeisi.repository");
```

Chaque instanciation reconstruisait un conteneur Spring complet, avec son propre
scan de classes. En centralisant, le contexte est construit **une seule fois** par
application déployée — et la liste des paquets à scanner n'est écrite qu'à un seul
endroit.

### 6.4 Module `ihm` — l'interface web

#### Le démarrage sans `web.xml`

```java
public class MyServletInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    /** Contexte racine : services partagés. Non utilisé ici. */
    @Override
    protected Class<?>[] getRootConfigClasses() { return new Class[0]; }

    /** Contexte web : controllers, view resolvers, handler mappings. */
    @Override
    protected Class<?>[] getServletConfigClasses() { return new Class[]{SpringWebConfig.class}; }

    /** La DispatcherServlet intercepte toutes les URL de l'application. */
    @Override
    protected String[] getServletMappings() { return new String[]{"/"}; }

    /** Force l'UTF-8 sur les requêtes et les réponses. */
    @Override
    protected Filter[] getServletFilters() {
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter();
        encodingFilter.setEncoding(StandardCharsets.UTF_8.name());
        encodingFilter.setForceEncoding(true);
        return new Filter[]{encodingFilter};
    }
}
```

**Comment Tomcat trouve-t-il cette classe ?** Depuis la spécification Servlet 3.0,
le serveur scanne les JAR de `WEB-INF/lib` à la recherche d'implémentations de
`ServletContainerInitializer`. Spring en fournit une
(`SpringServletContainerInitializer`) qui va elle-même chercher toutes les classes
implémentant `WebApplicationInitializer` — dont hérite notre classe. Aucun fichier
XML n'est nécessaire.

Le `CharacterEncodingFilter` n'est pas un détail cosmétique : sans lui, saisir
« Vidéoprojecteur » dans le formulaire enregistrerait « VidÃ©oprojecteur » en base.

> Le projet contient tout de même un `web.xml` **minimal**, qui ne déclare aucune
> servlet. Il ne sert qu'à deux choses : donner un `<display-name>` lisible dans le
> manager Tomcat, et poser un `<absolute-ordering>` qui évite à Tomcat de rescanner
> inutilement tous les JAR au démarrage.

#### La configuration Spring MVC

```java
@EnableWebMvc
@Configuration
@ComponentScan({
        "com.groupeisi.ihm.controller",   // les @Controller de ce module
        "com.groupeisi.metier.service",   // le @Service de la couche métier
        "com.groupeisi.repository.dao"    // le @Repository de la couche persistance
})
public class SpringWebConfig implements WebMvcConfigurer {
    ...
}
```

**Le `@ComponentScan` est la pièce maîtresse de l'architecture en modules.** Il ne
scanne pas seulement les contrôleurs de ce `.war` : il scanne aussi les paquets
`metier` et `repository`, qui vivent dans deux JAR distincts embarqués dans
`WEB-INF/lib`. C'est ainsi que le `@Service` et le `@Repository` deviennent des
beans injectables dans le contrôleur.

Puis trois beans :

```java
@Override
public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/resources/**")
            .addResourceLocations("/resources/")
            .setCachePeriod(3600);
}

@Bean
public TilesViewResolver tilesViewResolver() {      // consulté en PREMIER
    TilesViewResolver resolver = new TilesViewResolver();
    resolver.setViewClass(TilesView.class);
    resolver.setOrder(0);
    return resolver;
}

@Bean
public TilesConfigurer tilesConfigurer() {
    TilesConfigurer configurer = new TilesConfigurer();
    configurer.setDefinitions("/WEB-INF/defs/tiles.xml");
    configurer.setCheckRefresh(true);               // rechargement à chaud
    return configurer;
}

@Bean
public InternalResourceViewResolver viewResolver() { // filet de sécurité
    InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
    viewResolver.setViewClass(JstlView.class);
    viewResolver.setPrefix("/WEB-INF/views/");
    viewResolver.setSuffix(".jsp");
    viewResolver.setOrder(1);
    return viewResolver;
}
```

Trois points méritent d'être détaillés :

**1. `addResourceHandlers` est obligatoire.** La `DispatcherServlet` est mappée sur
`/` : elle intercepte donc *aussi* la requête vers `style.css` et cherche un
contrôleur pour cette URL… qu'elle ne trouve pas, d'où une erreur 404 et une page
sans style.

**2. L'ordre des résolveurs compte.** Spring interroge `tilesViewResolver`
(`order = 0`) en premier. S'il ne connaît pas la vue demandée, la main passe à
`InternalResourceViewResolver` (`order = 1`) qui cherche un fichier JSP direct.

**3. Les JSP sont sous `/WEB-INF/` volontairement.** Le conteneur interdit l'accès
direct à ce dossier depuis le navigateur. Impossible donc d'appeler
`http://localhost:8080/ihm/views/pages/ressources.jsp` et de court-circuiter le
contrôleur : la page s'afficherait sans données.

#### Le contrôleur

**Table de routage complète**

| Méthode | URL | Rôle | Vue |
|---------|-----|------|-----|
| `GET` | `/` | Tableau de bord | `dashboard` |
| `GET` | `/ressources` | Liste + recherche + filtres | `ressources` |
| `GET` | `/ressources/nouveau` | Formulaire vide | `ressourceForm` |
| `GET` | `/ressources/modifier/{id}` | Formulaire pré-rempli | `ressourceForm` |
| `POST` | `/ressources/enregistrer` | Création | redirection |
| `POST` | `/ressources/modifier/{id}` | Modification | redirection |
| `GET` | `/ressources/etat/{id}` | Bascule de l'état | redirection |
| `GET` | `/ressources/supprimer/{id}` | Suppression | redirection |

**Recherche et filtres sur une seule méthode**

```java
@GetMapping("/ressources")
public String liste(@RequestParam(value = "q",      required = false) String motCle,
                    @RequestParam(value = "nature", required = false) String nature,
                    @RequestParam(value = "etat",   required = false) Boolean etat,
                    Model model) {

    List<Ressource> ressources;
    if (motCle != null && !motCle.trim().isEmpty()) {
        ressources = ressourceService.rechercher(motCle);
    } else if (nature != null && !nature.trim().isEmpty()) {
        ressources = ressourceService.findByNature(nature);
    } else if (etat != null) {
        ressources = ressourceService.findByEtat(etat);
    } else {
        ressources = ressourceService.getAll();
    }

    // Chaque addAttribute devient une variable EL dans la JSP : ${ressources}
    model.addAttribute("ressources", ressources);
    model.addAttribute("stats",      ressourceService.statistiques());
    model.addAttribute("natures",    ressourceService.naturesUtilisees());
    model.addAttribute("motCle",     motCle == null ? "" : motCle);
    model.addAttribute("pageActive", "ressources");
    return "ressources";
}
```

`required = false` rend les trois paramètres facultatifs : la même méthode sert
donc à la liste complète, à la recherche et aux filtres.

**Le motif POST-Redirect-GET**

```java
@PostMapping("/ressources/enregistrer")
public String enregistrer(@ModelAttribute("ressource") Ressource ressource,
                          RedirectAttributes flash, Model model) {
    try {
        Ressource creee = ressourceService.save(ressource);
        flash.addFlashAttribute("succes",
                "Ressource " + creee.getId() + " enregistree avec succes.");
        return "redirect:/ressources";

    } catch (ValidationException | EntityAlreadyExistsException e) {
        // On réaffiche le formulaire AVEC les valeurs déjà saisies
        model.addAttribute("erreur",     e.getMessage());
        model.addAttribute("ressource",  ressource);
        model.addAttribute("naturesProposees", NATURES);
        model.addAttribute("modeEdition", false);
        return "ressourceForm";
    }
}
```

- **`@ModelAttribute`** demande à Spring de construire l'objet `Ressource` à partir
  des champs du formulaire dont l'attribut `name` porte le nom d'une propriété
  (`nom`, `nature`, `etat`…). Pas besoin d'écrire un `@RequestParam` par champ.
- **La redirection** évite qu'un simple **F5** après l'enregistrement re-soumette
  le formulaire et crée un doublon. En répondant par une redirection, la dernière
  requête connue du navigateur devient un `GET` inoffensif.
- **`RedirectAttributes`** fait survivre le message de confirmation à cette
  redirection : Spring le stocke une seule fois en session, l'expose à la vue
  suivante, puis le supprime automatiquement.

**Deux URL distinctes pour créer et modifier.** `POST /ressources/enregistrer` crée,
`POST /ressources/modifier/{id}` modifie. L'intention est donc explicite côté
serveur, et l'identifiant d'une modification vient de l'URL — il ne peut pas être
altéré par le corps du formulaire.

**La gestion centralisée des erreurs**

```java
@ExceptionHandler(EntityNotFoundException.class)
public String ressourceIntrouvable(EntityNotFoundException e, Model model) {
    model.addAttribute("erreur", e.getMessage());
    return "erreur";
}

@ExceptionHandler(Exception.class)
public String erreurTechnique(Exception e, Model model) {
    LOG.error("Erreur technique inattendue", e);
    model.addAttribute("erreur",
            "Une erreur technique est survenue. Verifiez que le serveur MySQL est demarre.");
    model.addAttribute("detail", e.getMessage());
    return "erreur";
}
```

Aucune méthode du contrôleur n'a besoin d'un `try/catch` pour le cas
« identifiant introuvable » : `@ExceptionHandler` l'attrape pour toutes.

### 6.5 Module `api` — les services REST

#### Le point d'entrée JAX-RS

```java
@ApplicationPath("/rest")
public class ConfigApplication extends Application {

    private final Set<Object> singletons = new HashSet<>();

    public ConfigApplication() {
        this.singletons.add(new RessourceController());
        this.singletons.add(new EntityNotFoundExceptionMapper());
        this.singletons.add(new EntityAlreadyExistsExceptionMapper());
        this.singletons.add(new ValidationExceptionMapper());
        this.singletons.add(new TechniqueExceptionMapper());
    }

    @Override
    public Set<Object> getSingletons() {
        return this.singletons;      // ← et NON super.getSingletons()
    }
}
```

> ⚠️ **Le piège du projet d'origine.** Sa classe `ConfigApplication` remplissait
> bien un `Set` de singletons… puis retournait `super.getSingletons()`, qui renvoie
> systématiquement une **collection vide**. Le `Set` rempli n'était jamais utilisé.
> C'est corrigé ici.

`@ApplicationPath("/rest")` préfixe toutes les URL du module : une méthode annotée
`@Path("/ressources")` répond donc sous `/api/rest/ressources`, où `/api` vient du
nom du `.war`.

#### Les routes

| Méthode | URL | Rôle | Code |
|---------|-----|------|------|
| `GET` | `/api/rest/ressources` | Liste complète | 200 |
| `GET` | `/api/rest/ressources?q=ecran` | Recherche | 200 |
| `GET` | `/api/rest/ressources?etat=true` | Filtre par disponibilité | 200 |
| `GET` | `/api/rest/ressources?nature=Mobilier` | Filtre par nature | 200 |
| `GET` | `/api/rest/ressources/statistiques` | Indicateurs | 200 |
| `GET` | `/api/rest/ressources/{id}` | Lecture unitaire | 200 / 404 |
| `POST` | `/api/rest/ressources` | Création | **201** / 400 / 409 |
| `PUT` | `/api/rest/ressources/{id}` | Modification | 200 / 400 / 404 |
| `PUT` | `/api/rest/ressources/{id}/etat` | Bascule de l'état | 200 / 404 |
| `DELETE` | `/api/rest/ressources/{id}` | Suppression | **204** / 404 |

```java
@Path("/ressources")
public class RessourceController {

    private final IRessourceService ressourceService;

    public RessourceController() {
        this.ressourceService = MetierContext.ressourceService();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response creer(Ressource ressource) {
        Ressource creee = ressourceService.save(ressource);
        return Response.status(Response.Status.CREATED)
                .header("Location", "ressources/" + creee.getId())
                .entity(creee)
                .build();
    }

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(@PathParam("id") String id) {
        return Response.ok(ressourceService.get(id)).build();   // pas de try/catch
    }

    @DELETE
    @Path("/{id}")
    public Response supprimer(@PathParam("id") String id) {
        ressourceService.delete(id);
        return Response.noContent().build();                    // 204
    }
}
```

Les codes de retour suivent la norme HTTP :

- **201 Created** avec un en-tête `Location` : c'est ainsi que le client découvre
  l'identifiant généré automatiquement par le service.
- **204 No Content** sur une suppression : l'opération a réussi et il n'y a
  volontairement rien à renvoyer.
- **`PUT` et non `POST`** pour la modification, parce que l'opération est
  **idempotente** : la rejouer dix fois laisse la base dans le même état.

#### La traduction des exceptions en codes HTTP

```java
@Provider
public class EntityNotFoundExceptionMapper implements ExceptionMapper<EntityNotFoundException> {

    @Override
    public Response toResponse(EntityNotFoundException exception) {
        ApiError erreur = new ApiError(404, "Ressource introuvable", exception.getMessage());
        return Response.status(Response.Status.NOT_FOUND)
                .entity(erreur)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
```

Sans ces mappers, l'exception remonterait jusqu'à Tomcat qui répondrait une page
HTML 500 contenant la trace Java : illisible pour un client REST, et
accessoirement une fuite d'information sur les internes de l'application.

Le corps d'erreur est toujours le même objet JSON :

```json
{
  "code": 404,
  "erreur": "Ressource introuvable",
  "message": "Aucune ressource trouvee pour l identifiant RES-INEXISTANT"
}
```

#### Essayer l'API

Le fichier `api/http/ressources.http` contient toutes les requêtes prêtes à
exécuter depuis IntelliJ IDEA. En ligne de commande :

```bash
# Liste
curl http://localhost:8080/api/rest/ressources

# Création avec identifiant généré
curl -X POST http://localhost:8080/api/rest/ressources \
     -H "Content-Type: application/json" \
     -d '{"nom":"Tableau blanc mobile","nature":"Mobilier","etat":true}'

# Bascule de l'état
curl -X PUT http://localhost:8080/api/rest/ressources/RES-001/etat

# Suppression
curl -X DELETE http://localhost:8080/api/rest/ressources/RES-001
```

### 6.6 Module `webservices` — le service SOAP

#### Le contrat (SEI)

```java
@WebService(name = "RessourceWebService",
            targetNamespace = "http://service.webservices.groupeisi.com/")
public interface RessourceWebService {

    @WebMethod(operationName = "getRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "getRessourceRequest")
    RessourceXmlResponse get(@WebParam(name = "id") String id);

    @WebMethod(operationName = "saveRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "saveRessourceRequest")
    RessourceXmlResponse save(@WebParam(name = "ressource") RessourceXml ressource);

    // ... getAll, rechercher, findByEtat, update, changerEtat, delete
}
```

C'est cette interface qui détermine le **WSDL** généré. Chaque annotation a un
effet direct sur le document publié :

| Annotation | Effet dans le WSDL |
|------------|--------------------|
| `@WebService` | la classe devient un service SOAP |
| `@WebMethod(operationName)` | nomme l'opération |
| `@WebParam(name)` | nomme le paramètre — sans lui, le WSDL afficherait `arg0`, `arg1`… |
| `@WebResult(name)` | nomme l'élément de réponse |
| `@RequestWrapper(localName)` | nomme l'élément racine du message de requête |

> `@RequestWrapper` est **indispensable** ici : en style *document/literal
> wrapped*, deux opérations différentes ne peuvent pas partager le même nom
> d'élément racine. Sans lui, le déploiement échoue avec une erreur de génération
> de WSDL.

Les huit opérations publiées :

| Opération | Paramètres | Rôle |
|-----------|------------|------|
| `getRessource` | `id` | Lecture unitaire |
| `getAllRessources` | — | Liste complète |
| `rechercherRessources` | `motCle` | Recherche |
| `getRessourcesParEtat` | `etat` | Filtre par disponibilité |
| `saveRessource` | `ressource` | Création |
| `updateRessource` | `id`, `ressource` | Modification |
| `changerEtatRessource` | `id` | Bascule de l'état |
| `deleteRessource` | `id` | Suppression |

#### Un troisième DTO : pourquoi ?

```java
@XmlRootElement(name = "ressource")
@XmlType(name = "ressource", propOrder = {"id", "nom", "nature", "etat"})
@XmlAccessorType(XmlAccessType.FIELD)
public class RessourceXml implements Serializable {
    @XmlElement(name = "id")                    private String  id;
    @XmlElement(name = "nom",    required = true) private String  nom;
    @XmlElement(name = "nature", required = true) private String  nature;
    @XmlElement(name = "etat",   required = true) private boolean etat;
}
```

Il y a donc **trois représentations de la même donnée**, chacune adaptée à sa
couche :

```
   RessourceEntity   ←  persistance   (annotations JPA)
        ⇕
   Ressource         ←  échange interne (Java pur, aucune dépendance)
        ⇕
   RessourceXml      ←  contrat SOAP  (annotations JAXB)
```

Ce n'est pas de la duplication gratuite : le contrat SOAP est un contrat
**publié**. Une fois le WSDL diffusé, des clients écrits dans d'autres langages en
dépendent. Si l'on exposait directement le DTO commun, renommer un champ pour les
besoins de l'IHM casserait tous ces clients.

`@XmlAccessorType(FIELD)` demande à JAXB de lire les attributs et non les getters :
les annotations se posent alors une seule fois, sur les champs.

#### Une liste bien formée

```java
@XmlRootElement(name = "ressourcesResponse")
@XmlAccessorType(XmlAccessType.FIELD)
public class RessourceXmlListResponse implements Serializable {

    @XmlElement(name = "total")
    private int total;

    @XmlElementWrapper(name = "ressources")     // ← la balise parente
    @XmlElement(name = "ressource")             // ← chaque élément
    private List<RessourceXml> ressources = new ArrayList<>();
}
```

produit :

```xml
<ressourcesResponse>
  <total>16</total>
  <ressources>
    <ressource><id>RES-001</id>…</ressource>
    <ressource><id>RES-002</id>…</ressource>
  </ressources>
</ressourcesResponse>
```

Sans `@XmlElementWrapper`, les éléments `<ressource>` seraient tous à plat, sans
balise parente : bien plus difficile à parcourir côté client.

#### La publication de l'endpoint

`WEB-INF/sun-jaxws.xml` fait le lien entre la classe Java et l'URL :

```xml
<endpoints xmlns="http://java.sun.com/xml/ns/jax-ws/ri/runtime" version="2.0">
    <endpoint name="RessourceWebService"
              implementation="com.groupeisi.webservices.service.RessourceWebServiceImpl"
              url-pattern="/ressourceWebService"/>
</endpoints>
```

et `web.xml` déclare le listener qui le lit, puis la servlet qui reçoit les
enveloppes SOAP :

```xml
<listener>
  <listener-class>com.sun.xml.ws.transport.http.servlet.WSServletContextListener</listener-class>
</listener>

<servlet>
  <servlet-name>RessourceWebService</servlet-name>
  <servlet-class>com.sun.xml.ws.transport.http.servlet.WSServlet</servlet-class>
  <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
  <servlet-name>RessourceWebService</servlet-name>
  <url-pattern>/ressourceWebService</url-pattern>
</servlet-mapping>
```

Le WSDL est ensuite généré **à la volée** et consultable sur
<http://localhost:8080/webservices/ressourceWebService?wsdl>.

#### Essayer le service SOAP

Enregistrez cette enveloppe dans `requete.xml` :

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
               xmlns:ser="http://service.webservices.groupeisi.com/">
  <soap:Body>
    <ser:saveRessourceRequest>
      <ressource>
        <id>RES-800</id>
        <nom>Onduleur APC Back-UPS 1400</nom>
        <nature>Materiel informatique</nature>
        <etat>true</etat>
      </ressource>
    </ser:saveRessourceRequest>
  </soap:Body>
</soap:Envelope>
```

puis envoyez-la :

```bash
curl -X POST http://localhost:8080/webservices/ressourceWebService \
     -H 'Content-Type: text/xml;charset=UTF-8' \
     -H 'SOAPAction: ""' \
     --data-binary @requete.xml
```

Réponse :

```xml
<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/">
  <S:Body>
    <ns2:saveRessourceResponse xmlns:ns2="http://service.webservices.groupeisi.com/">
      <ressourceResponse>
        <ressource>
          <id>RES-800</id>
          <nom>Onduleur APC Back-UPS 1400</nom>
          <nature>Materiel informatique</nature>
          <etat>true</etat>
        </ressource>
      </ressourceResponse>
    </ns2:saveRessourceResponse>
  </S:Body>
</S:Envelope>
```

La ressource `RES-800` est **immédiatement** visible dans l'IHM
(`http://localhost:8080/ihm/ressources?q=onduleur`) et dans l'API
(`http://localhost:8080/api/rest/ressources?q=onduleur`). C'est la démonstration
concrète de ce que demandait le sujet.

---

## 7. La vue : JSP + JSTL + Apache Tiles

### 7.1 Le principe de Tiles

Une page n'est plus un fichier JSP monolithique mais un **assemblage de
fragments**. On décrit le squelette une fois, et chaque page ne redéfinit que ce
qui change.

```
              baseLayout.jsp (le squelette)
        ┌───────────────────────────────────────┐
        │  <tiles:insertAttribute name="header"/>│ ← header.jsp
        ├───────────────────────────────────────┤
        │  <tiles:insertAttribute name="menu"/>  │ ← menu.jsp
        ├───────────────────────────────────────┤
        │                                       │
        │  <tiles:insertAttribute name="body"/>  │ ← dashboard.jsp
        │                                       │   ou ressources.jsp
        │                                       │   ou form.jsp
        │                                       │   ou erreur.jsp
        ├───────────────────────────────────────┤
        │  <tiles:insertAttribute name="footer"/>│ ← footer.jsp
        └───────────────────────────────────────┘
```

### 7.2 Le fichier de définitions

```xml
<!-- WEB-INF/defs/tiles.xml -->
<tiles-definitions>

    <!-- 1. LE SQUELETTE COMMUN -->
    <definition name="baseLayout" template="/WEB-INF/views/layouts/baseLayout.jsp">
        <put-attribute name="title"     value="Gestion des ressources" type="string"/>
        <put-attribute name="soustitre" value="" type="string"/>
        <put-attribute name="header"    value="/WEB-INF/views/fragments/header.jsp"/>
        <put-attribute name="menu"      value="/WEB-INF/views/fragments/menu.jsp"/>
        <put-attribute name="body"      value=""/>
        <put-attribute name="footer"    value="/WEB-INF/views/fragments/footer.jsp"/>
    </definition>

    <!-- 2. LES PAGES : elles HÉRITENT du squelette -->
    <definition name="ressources" extends="baseLayout">
        <put-attribute name="title"     value="Inventaire" type="string"/>
        <put-attribute name="soustitre" value="Toutes les ressources enregistrees en base" type="string"/>
        <put-attribute name="body"      value="/WEB-INF/views/pages/ressources.jsp"/>
    </definition>

</tiles-definitions>
```

Le nom de chaque définition correspond **exactement** à la chaîne retournée par le
contrôleur : `return "ressources";` → définition `ressources`.

Les régions non redéfinies (`header`, `menu`, `footer`) sont héritées telles
quelles. Ajouter une page à l'application ne demande donc plus de recopier
l'en-tête et le pied.

### 7.3 Le template

```jsp
<%@ taglib prefix="tiles" uri="http://tiles.apache.org/tags-tiles" %>

<%-- Rend ${title} et ${soustitre} accessibles aux fragments inclus --%>
<tiles:importAttribute name="title"     scope="request" ignore="true"/>
<tiles:importAttribute name="soustitre" scope="request" ignore="true"/>

<!DOCTYPE html>
<html lang="fr">
<head>
    <title>${title} &middot; Gestion des ressources</title>
    <link rel="stylesheet" href="${ctx}/resources/css/style.css">
</head>
<body>
    <tiles:insertAttribute name="header"/>
    <tiles:insertAttribute name="menu"/>
    <main class="page">
        <tiles:insertAttribute name="body"/>
    </main>
    <tiles:insertAttribute name="footer"/>
</body>
</html>
```

**Pourquoi `importAttribute` ?** Les fragments inclus par `<tiles:insertAttribute>`
sont rendus dans leur propre contexte : la balise `<tiles:getAsString>` n'y voit
plus les attributs de la définition. En les important ici, dans le template, ils
deviennent de simples variables EL (`${title}`, `${soustitre}`) accessibles par
tous les fragments.

### 7.4 Les balises JSTL utilisées

#### `c:forEach` — parcourir la liste

```jsp
<c:forEach items="${ressources}" var="r" varStatus="ligne">
    <tr>
        <td class="muted">${ligne.count}</td>
        <td><span class="code"><c:out value="${r.id}"/></span></td>
        <td>
            <div class="avatar ${r.etat ? 'avatar-green' : 'avatar-red'}">
                ${fn:toUpperCase(fn:substring(r.nom, 0, 2))}
            </div>
            <div class="identity-name"><c:out value="${r.nom}"/></div>
        </td>
    </tr>
</c:forEach>
```

- `items` reçoit la liste placée dans le `Model` par le contrôleur ;
- `var` nomme l'élément courant ;
- `varStatus` donne l'index, le rang (`count`), `first`, `last`… ;
- `<c:out>` **échappe le HTML** au passage : protection contre les injections XSS.

`${r.etat}` fonctionne bien qu'il n'existe pas de méthode `getEtat()` : pour un
booléen, l'EL appelle automatiquement `isEtat()`.

#### `c:choose` — le si / sinon de JSTL

```jsp
<c:choose>
    <c:when test="${empty ressources}">
        <div class="empty">
            <div class="empty-title">Aucune ressource trouvée</div>
            <a class="btn btn-primary" href="${ctx}/ressources/nouveau">Ajouter une ressource</a>
        </div>
    </c:when>
    <c:otherwise>
        <table class="table"> … </table>
    </c:otherwise>
</c:choose>
```

L'opérateur `empty` couvre à la fois `null` et « collection vide » : une seule
condition suffit.

Le même mécanisme choisit la couleur du badge d'état :

```jsp
<c:choose>
    <c:when test="${r.etat}">
        <span class="badge badge-green">Disponible</span>
    </c:when>
    <c:otherwise>
        <span class="badge badge-red">Indisponible</span>
    </c:otherwise>
</c:choose>
```

#### `c:if` — les messages flash

```jsp
<c:if test="${not empty succes}">
    <div class="alert alert-success">
        <svg viewBox="0 0 24 24"><path d="M20 6L9 17l-5-5"/></svg>
        <span><c:out value="${succes}"/></span>
    </div>
</c:if>
```

Placé dans `menu.jsp`, ce bloc s'affiche automatiquement sur **toutes** les pages :
il n'y a pas à le recopier dans chaque vue. C'est un bénéfice direct de Tiles.

#### `c:url` — construire des liens sûrs

```jsp
<c:forEach items="${natures}" var="n">
    <c:url var="lienNature" value="/ressources">
        <c:param name="nature" value="${n}"/>
    </c:url>
    <a class="chip" href="${lienNature}"><c:out value="${n}"/></a>
</c:forEach>
```

`<c:url>` + `<c:param>` encodent la valeur pour l'URL : une nature contenant un
espace (« Matériel informatique ») devient `Mat%C3%A9riel+informatique` et le lien
reste valide. Une simple concaténation aurait produit un lien cassé.

#### `fn:length` et `fn:substring`

```jsp
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

${fn:length(ressources)} ressource<c:if test="${fn:length(ressources) > 1}">s</c:if>
```

### 7.5 Un seul JSP pour créer **et** modifier

```jsp
<c:choose>
    <c:when test="${modeEdition}">
        <c:set var="action" value="${ctx}/ressources/modifier/${ressource.id}"/>
    </c:when>
    <c:otherwise>
        <c:set var="action" value="${ctx}/ressources/enregistrer"/>
    </c:otherwise>
</c:choose>

<form action="${action}" method="post" class="form-grid">

    <c:choose>
        <c:when test="${modeEdition}">
            <%-- "readonly" laisse le champ dans l'envoi du formulaire,
                 contrairement à "disabled" qui l'en exclurait. --%>
            <input type="text" name="id" value="<c:out value='${ressource.id}'/>" readonly>
        </c:when>
        <c:otherwise>
            <input type="text" name="id" placeholder="Laisser vide pour générer automatiquement">
        </c:otherwise>
    </c:choose>

    <input type="text" name="nom" value="<c:out value='${ressource.nom}'/>" required>

    <select name="nature" required>
        <option value="">— Choisir une nature —</option>
        <c:forEach items="${naturesProposees}" var="n">
            <option value="<c:out value='${n}'/>" ${ressource.nature == n ? 'selected' : ''}>
                <c:out value="${n}"/>
            </option>
        </c:forEach>
    </select>

    <select name="etat" required>
        <option value="true"  ${ressource.etat      ? 'selected' : ''}>Disponible</option>
        <option value="false" ${not ressource.etat  ? 'selected' : ''}>Indisponible</option>
    </select>
</form>
```

Deux détails valent la peine d'être soulignés :

**`readonly` et non `disabled`.** Un champ `disabled` n'est pas envoyé par le
navigateur ; `readonly` l'est. On veut afficher l'identifiant sans permettre sa
modification, tout en le conservant dans la requête.

**Un `<select>` plutôt qu'une case à cocher pour l'état.** Une case décochée n'est
**pas envoyée** par le navigateur, ce qui rend la liaison d'un booléen ambiguë.
Avec deux options explicites, Spring reçoit toujours `"true"` ou `"false"`.

Enfin, l'expression ternaire de l'EL (`${ressource.nature == n ? 'selected' : ''}`)
ajoute l'attribut `selected` sur la bonne option : la liste se pré-sélectionne
toute seule en modification.

---

## 8. L'interface et le CSS

**Aucun framework CSS n'est utilisé** : ni Bootstrap, ni Tailwind. Le fichier
`ihm/src/main/webapp/resources/css/style.css` est écrit intégralement à la main
(≈ 700 lignes) et organisé en neuf sections qui suivent le découpage des fragments
Tiles : variables, base, header, menu, contenu, tableau, formulaire, pied de page,
responsive.

### 8.1 Un thème piloté par des variables CSS

```css
:root {
    --cyan-950: #083344;
    --cyan-800: #155e75;
    --cyan-700: #0e7490;
    --cyan-600: #0891b2;

    --slate-900: #0f172a;
    --slate-500: #64748b;
    --slate-200: #e2e8f0;
    --slate-50:  #f8fafc;

    --green-600: #16a34a;
    --red-600:   #dc2626;

    --radius: 14px;
    --shadow-sm: 0 1px 2px rgba(8, 51, 68, .07);
}
```

Changer l'identité visuelle de toute l'application revient à modifier une dizaine
de lignes en haut du fichier.

### 8.2 Un conteneur partagé par les quatre régions Tiles

```css
.page,
.topbar-inner,
.mainnav-inner,
.sitefooter-inner {
    width: 100%;
    max-width: var(--page-max);
    margin: 0 auto;
    padding-left: 32px;
    padding-right: 32px;
}
```

Les quatre régions sont alignées sur la même colonne, alors qu'elles vivent dans
quatre fichiers JSP différents.

### 8.3 Les cartes d'indicateurs : CSS Grid

```css
.stats {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 18px;
}
```

### 8.4 Les icônes : du SVG en ligne

```css
svg { fill: none; stroke: currentColor; stroke-width: 1.9; }
```

Aucune police d'icônes ni image à télécharger (donc aucune requête réseau
supplémentaire), un rendu net à toutes les résolutions, et `currentColor` qui fait
suivre automatiquement la couleur du texte au survol.

### 8.5 L'accessibilité au clavier

```css
a:focus-visible,
button:focus-visible,
input:focus-visible,
select:focus-visible {
    outline: 2px solid var(--cyan-600);
    outline-offset: 2px;
}
```

`:focus-visible` (et non `:focus`) n'affiche l'anneau que lors d'une navigation au
clavier, pas au clic de souris.

### 8.6 Le responsive

```css
@media (max-width: 1100px) { .stats { grid-template-columns: repeat(2, 1fr); } }

@media (max-width: 900px) {
    .form-grid  { grid-template-columns: 1fr; }
    .topbar-page { border-left: 0; padding-left: 0; flex-basis: 100%; order: 3; }
}

@media (max-width: 640px) {
    .stats { grid-template-columns: 1fr; }
    /* Le tableau devient scrollable horizontalement plutôt que de casser la page */
    .card  { overflow-x: auto; }
    .table { min-width: 720px; }
}
```

---

## 9. Ce qui change par rapport au projet d'origine

| Sujet | `springmvc-jsp` (origine) | `gestion-ressources` (cet examen) |
|-------|---------------------------|-----------------------------------|
| **Entité** | `Student(nom, prenom, matricule, numeroTelephone)` | `Ressource(id, nom, nature, etat)` — celle du sujet |
| **Persistance** | Aucune : le DAO recrée un objet en mémoire | **Hibernate 5 + MySQL 8**, table `ressource` |
| **Portée de la base** | — | **Les 3 modules de présentation** écrivent dans la même base |
| **Opérations** | `save`, `get` (factices) | CRUD complet + recherche + filtres + bascule d'état + statistiques |
| **Contrat DAO** | `IStudentRepository` sans généricité | `Repository<T, ID>` générique + `RepositoryImpl<T, ID>` réutilisable |
| **Identifiant** | `matricule` sans contrainte | Clé primaire `String`, unique, normalisée, générée si absente |
| **Versions Maven** | Redéclarées dans chaque module | Centralisées dans `dependencyManagement` |
| **Contexte Spring (api/ws)** | `new AnnotationConfigApplicationContext(...)` dupliqué dans chaque classe | `MetierContext`, construit une seule fois |
| **`ConfigApplication`** | `getSingletons()` retourne `super.getSingletons()` → toujours vide | Retourne le `Set` réellement rempli |
| **Erreurs REST** | Aucune gestion : trace Java en HTML | 4 `ExceptionMapper` → 400 / 404 / 409 / 503 + corps JSON `ApiError` |
| **Erreurs IHM** | Aucune gestion | `@ExceptionHandler` + page d'erreur dédiée |
| **Vues IHM** | 3 JSP squelettes (`index`, `save`, `find`) sans données | 4 pages complètes assemblées par Tiles, CSS écrit à la main |
| **Tiles** | Déclaré mais inutilisé (une définition `login` orpheline) | Réellement utilisé : 1 layout, 3 fragments, 4 pages |
| **SOAP** | 2 opérations | 8 opérations, réponses enveloppées, listes bien formées |
| **Conflits de JAR** | — | Duplication JAXB identifiée et corrigée par exclusions Maven |
| **Encodage** | Non forcé | `CharacterEncodingFilter` en UTF-8 |

> Ces différences ne sont pas des « améliorations gratuites » : chacune répond à
> un besoin créé par le sujet. Passer d'une persistance factice à une vraie base
> oblige à gérer l'unicité, les pannes, les transactions et les erreurs — et donc
> à outiller les trois canaux pour les signaler correctement.

---

## 10. Vérifications effectuées

Le projet a été construit et déployé réellement avant livraison.

**Environnement de test** — JDK 11.0.28 · Maven 3.9.11 · Tomcat 9.0.112 ·
MariaDB 10.4.32 (XAMPP), dialecte `MySQL8Dialect`.

| # | Vérification | Résultat |
|---|--------------|----------|
| 1 | `mvn clean install` sur les 6 modules | BUILD SUCCESS |
| 2 | Contenu des 3 `.war` : `common`, `repository`, `metier` + `database.properties` présents | OK |
| 3 | Absence de doublons de JAR (JAXB, activation) dans `webservices` | OK |
| 4 | `sql/schema.sql` : base + table + 16 lignes | OK |
| 5 | `GET /ihm/` — tableau de bord, assemblage Tiles complet | 200 |
| 6 | `GET /ihm/ressources` — 16 lignes, filtres, badges | 200 |
| 7 | IHM : création avec identifiant imposé puis avec identifiant généré | 302 + ligne en base |
| 8 | IHM : modification, bascule d'état, suppression | 302 + base à jour |
| 9 | IHM : nom vide → formulaire réaffiché avec la saisie conservée | OK |
| 10 | IHM : identifiant en doublon → message « déjà utilisé » | OK |
| 11 | IHM : identifiant inconnu → page d'erreur (pas de trace Java) | OK |
| 12 | API : `GET`, `POST` (201), `PUT` (200), `PUT /etat`, `DELETE` (204) | OK |
| 13 | API : `GET ?q=`, `?nature=`, `?etat=`, `/statistiques` | OK |
| 14 | API : 404 / 400 / 409 avec corps JSON `ApiError` | OK |
| 15 | SOAP : WSDL généré et servi sur `?wsdl` | 200 |
| 16 | SOAP : `getRessource`, `getAllRessources`, `saveRessource` | OK |
| 17 | **Cohérence multi-canal** : ressource créée en SOAP, relue en REST et affichée dans l'IHM | OK |
| 18 | Suppression via IHM → l'API répond ensuite 404 sur le même identifiant | OK |

Extrait réel des réponses de l'API :

```
POST /api/rest/ressources          → 201
{"id":"RES-ED4B19","nom":"Rallonge electrique 10m","nature":"Fourniture","etat":true}

GET  /api/rest/ressources/statistiques  → 200
{"total":18,"disponibles":14,"indisponibles":4,"natures":7,"tauxDisponibilite":78}

GET  /api/rest/ressources/RES-INEXISTANT → 404
{"code":404,"erreur":"Ressource introuvable",
 "message":"Aucune ressource trouvee pour l identifiant RES-INEXISTANT"}
```

---

## 11. Ce qu'il faut retenir

| Notion | Mise en œuvre dans ce projet |
|--------|------------------------------|
| **Projet Maven multi-modules** | 6 modules, un POM parent qui fixe toutes les versions, un ordre de construction déduit des dépendances. |
| **Architecture en couches** | Présentation → Métier → Persistance → MySQL, avec une interface à chaque frontière. |
| **Une base, trois présentations** | `ihm`, `api` et `webservices` appellent la **même** `IRessourceService`. Aucune règle n'est contournable en changeant de canal. |
| **Entity vs DTO** | L'entité JPA ne sort jamais du module `repository` ; le DTO commun circule ; un troisième DTO isole le contrat SOAP. |
| **Identifiant `String`** | Pas d'`AUTO_INCREMENT` : c'est le métier qui génère, normalise et garantit l'unicité de la clé. |
| **Spring MVC sans XML** | `MyServletInitializer` + `@Configuration` remplacent `web.xml` et `dispatcher-servlet.xml`. |
| **Injection de dépendances** | Injection par constructeur, attributs `final`, aucun `new` sur un service ou un DAO. |
| **Sécurité SQL** | Paramètres nommés HQL + API Criteria : jamais de concaténation de chaînes. |
| **Transactions** | `commit` en cas de succès, `rollback` systématique en cas d'exception, une `Session` par opération. |
| **POST-Redirect-GET** | Empêche la double soumission au rafraîchissement de la page. |
| **Exceptions métier** | Levées une fois, traduites trois fois : page d'erreur, code HTTP, SOAP Fault. |
| **Apache Tiles 3** | Un layout, trois fragments, quatre pages : l'en-tête et le pied ne sont écrits qu'une fois. |
| **JSTL** | `c:forEach`, `c:if`, `c:choose`, `c:out`, `c:url`, `fn:*` : aucun scriptlet `<% … %>` dans les JSP de l'IHM. |
| **REST** | Verbes et codes normalisés : 201 + `Location`, 204, 400, 404, 409, 503. |
| **SOAP** | Contrat décrit par une interface annotée, WSDL généré, réponses enveloppées et extensibles. |
| **CSS sans framework** | Variables CSS, Flexbox, Grid, `focus-visible`, media queries. |

### Les projets du module

| # | Projet | Technologie de vue | Dépôt |
|---|--------|--------------------|-------|
| 1 | ISI Campus — Gestion des étudiants | JSP + JSTL | `gestion-etudiants-jsp` |
| 2 | Bibliothèque ISI — Gestion documentaire | JSP + JSTL + Apache Tiles 3 | `gestion-bibliotheque-tiles` |
| 3 | ISI Store — Gestion de boutique | Thymeleaf 3 | `gestion-boutique-thymeleaf` |
| **★** | **ISI Ressources — Gestion des ressources** | **JSP + JSTL + Tiles 3 + REST + SOAP** | ***ce dépôt (examen)*** |

---

<div align="center">

**Groupe ISI** — Examen JEE
Spring MVC 5 · JSP · JSTL · Apache Tiles 3 · JAX-RS (RESTEasy) · JAX-WS (Metro)
Hibernate 5 · MySQL 8 · Tomcat 9 · Maven multi-modules

</div>
