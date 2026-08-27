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
2. [Les fondations : comprendre la pile avant de lire le code](#2-les-fondations--comprendre-la-pile-avant-de-lire-le-code)
3. [Aperçu de l'application](#3-aperçu-de-lapplication)
4. [Environnement et prérequis](#4-environnement-et-prérequis)
5. [Installation et exécution](#5-installation-et-exécution)
6. [Architecture du projet](#6-architecture-du-projet)
7. [Le code expliqué, module par module](#7-le-code-expliqué-module-par-module)
8. [La vue : JSP + JSTL + Apache Tiles](#8-la-vue--jsp--jstl--apache-tiles)
9. [L'interface et le CSS](#9-linterface-et-le-css)
10. [Ce qui change par rapport au projet d'origine](#10-ce-qui-change-par-rapport-au-projet-dorigine)
11. [Vérifications effectuées](#11-vérifications-effectuées)
12. [Ce qu'il faut retenir](#12-ce-quil-faut-retenir)
13. [Glossaire](#13-glossaire)
14. [Savoir l'expliquer à l'oral](#14-savoir-lexpliquer-à-loral)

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

## 2. Les fondations : comprendre la pile avant de lire le code

> Cette section ne parle pas encore de ce projet en particulier. Elle explique
> **ce qu'est** chaque brique de la pile, **à quoi elle sert** et **ce qui casse
> sans elle**. C'est le socle nécessaire pour présenter le projet à l'oral et
> répondre aux « pourquoi ? ».
>
> Si vous connaissez déjà Servlet / Maven / Spring / JPA, passez directement à
> la section suivante.

### 2.1 Ce qui se passe vraiment quand on ouvre une page

Sept acteurs se relaient, et **chacun ne parle qu'à son voisin immédiat**. C'est
cette règle qui fait tenir toute l'architecture.

```
  1. NAVIGATEUR
     │  GET /ihm/ressources  (requête HTTP, texte brut sur TCP:8080)
     ▼
  2. TOMCAT  (conteneur de servlets)
     │  décode HTTP, fabrique HttpServletRequest / HttpServletResponse,
     │  choisit la servlet d'après son mapping, prête un thread
     ▼
  3. DispatcherServlet  (Spring MVC — la « porte d'entrée » unique)
     │  cherche QUELLE méthode de QUEL @Controller correspond à cette URL
     ▼
  4. RessourceController  (couche présentation)
     │  lit les paramètres HTTP, appelle le métier, remplit le Model
     ▼
  5. RessourceServiceImpl  (couche métier)
     │  applique les règles de gestion, décide, valide
     ▼
  6. RessourceRepositoryImpl  →  Hibernate  →  JDBC  (couche persistance)
     │  traduit des objets Java en SQL et inversement
     ▼
  7. MySQL   table `ressource`
```

puis le chemin inverse : les lignes SQL deviennent des entités, les entités
deviennent des DTO, les DTO sont posés dans le `Model`, la vue les transforme en
HTML, Tomcat renvoie ce HTML dans une réponse HTTP, le navigateur l'affiche.

| Acteur | Il reçoit | Il produit | Qui l'a écrit |
|--------|-----------|------------|---------------|
| Navigateur | une URL | une requête HTTP | Google / Mozilla |
| Tomcat | du TCP/HTTP | des objets `HttpServletRequest` | Apache |
| `DispatcherServlet` | une requête | un appel de méthode Java | Spring |
| `RessourceController` | des paramètres | un nom de vue + un `Model` | **nous** |
| `RessourceServiceImpl` | des DTO | des DTO validés | **nous** |
| `RessourceRepositoryImpl` | des critères | des entités | **nous** |
| Hibernate | des objets | du SQL | Red Hat |
| Pilote JDBC | du SQL | des octets sur le réseau | Oracle |
| MySQL | du SQL | des lignes | Oracle |

**Ce qu'il faut retenir :** nous n'écrivons que trois des neuf maillons. Tout le
reste est du code de bibliothèque que nous **configurons**. Savoir expliquer un
projet JEE, c'est d'abord savoir dire qui fait quoi dans cette chaîne.

### 2.2 Le socle : servlet, conteneur, WAR

**Java n'a pas de serveur web intégré.** Pour qu'un programme Java réponde à du
HTTP, il faut deux choses : une **spécification** qui définit le contrat, et un
**serveur** qui l'implémente.

#### La spécification Servlet

Une *servlet* est simplement une classe Java qui sait répondre à une requête :

```java
public class MaServlet extends HttpServlet {
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        resp.getWriter().write("<h1>Bonjour</h1>");
    }
}
```

L'API Servlet (`javax.servlet.*`) définit `HttpServletRequest`,
`HttpServletResponse`, `HttpSession`, `Filter`, `ServletContext`… **Elle ne
contient aucun code exécutable utile** : ce sont des interfaces. C'est le serveur
qui en fournit l'implémentation.

> C'est exactement pour cette raison que la dépendance `javax.servlet-api` est
> déclarée en **`<scope>provided</scope>`** : on en a besoin pour *compiler*,
> mais elle est déjà **fournie** par Tomcat à l'exécution. L'embarquer dans le
> `.war` mettrait deux copies des mêmes interfaces dans la JVM et provoquerait
> des `ClassCastException` impossibles à diagnostiquer.

#### Le conteneur de servlets (Tomcat)

Tomcat est le **conteneur**. Il :

- écoute le port 8080 et décode le protocole HTTP ;
- fabrique les objets `HttpServletRequest` / `HttpServletResponse` ;
- choisit la servlet à appeler selon les `url-pattern` déclarés ;
- gère le **cycle de vie** des servlets : `init()` une fois, `service()` à chaque
  requête, `destroy()` à l'arrêt ;
- gère un **pool de threads** : une requête = un thread ;
- gère les sessions HTTP (le cookie `JSESSIONID`).

> ⚠️ **Point crucial, souvent demandé à l'oral :** une servlet est un
> **singleton** partagé par tous les threads. Un attribut mutable dans une
> servlet — ou dans un `@Controller`, qui est lui aussi un singleton — serait
> partagé entre tous les utilisateurs simultanés. C'est la raison pour laquelle
> nos contrôleurs et nos services n'ont que des dépendances `final` et **aucun
> état**.

#### Le fichier WAR

Un `.war` (*Web ARchive*) est un `.zip` avec une structure imposée :

```
ihm.war
├── resources/css/style.css      ← ressources PUBLIQUES, servies telles quelles
├── index.jsp
└── WEB-INF/                     ← JAMAIS accessible depuis le navigateur
    ├── web.xml                  ← descripteur (facultatif depuis Servlet 3.0)
    ├── classes/                 ← nos .class + src/main/resources
    └── lib/                     ← tous les .jar dont l'application dépend
```

Deux conséquences directes sur ce projet :

1. **Les vues sont sous `WEB-INF/`** précisément parce que le conteneur en
   interdit l'accès direct. Impossible d'appeler la vue à la main dans le
   navigateur pour court-circuiter le contrôleur.
2. **Chaque `.war` a son propre `ClassLoader`**, isolé des autres applications
   déployées sur le même Tomcat. C'est pour cela que deux applications peuvent
   embarquer deux versions différentes d'une même bibliothèque sans se gêner.

#### Le nom du contexte

Le nom du `.war` devient le **contexte** de déploiement : `ihm.war` répond
sous `http://localhost:8080/ihm/`. C'est `<finalName>` dans le `pom.xml` qui
le fixe. D'où l'usage systématique, dans les vues, de :

```jsp
${pageContext.request.contextPath}
```

plutôt que d'un chemin en dur : renommer le `.war` ne casse aucun lien.

#### `javax` ou `jakarta` ?

En 2019, Oracle a cédé Java EE à la fondation Eclipse, qui n'avait pas le droit
d'utiliser la marque « Java » dans les noms de paquets. Java EE est devenu
**Jakarta EE**, et à partir de Jakarta EE 9 **tous les paquets `javax.*` ont été
renommés `jakarta.*`**.

| | Paquets | Serveur |
|---|---------|---------|
| Java EE 8 / Jakarta EE 8 | `javax.servlet`, `javax.persistence` | **Tomcat 9** |
| Jakarta EE 9+ | `jakarta.servlet`, `jakarta.persistence` | Tomcat 10 / 11 |

Spring 5, Hibernate 5 et l'ensemble de ce projet sont en `javax.*`. **C'est la
seule et unique raison pour laquelle Tomcat 9 est obligatoire ici** : sur Tomcat
10, l'application se déploierait sans erreur mais aucune URL ne répondrait.

### 2.3 Maven : bien plus qu'un téléchargeur de JAR

#### Le problème que Maven résout

Sans lui, il faudrait télécharger à la main une quarantaine de `.jar`, vérifier
que leurs versions sont compatibles, les copier dans `WEB-INF/lib`, écrire un
script de compilation, et recommencer sur chaque poste. Maven fait tout cela à
partir d'**un seul fichier déclaratif**, le `pom.xml`.

#### Les coordonnées GAV

Toute bibliothèque du monde Java est identifiée par trois valeurs :

```xml
<groupId>org.springframework</groupId>     <!-- QUI la publie   -->
<artifactId>spring-webmvc</artifactId>     <!-- QUELLE brique   -->
<version>5.2.22.RELEASE</version>          <!-- QUELLE version  -->
```

Maven les cherche d'abord dans le **dépôt local** (`~/.m2/repository`), puis dans
le **dépôt central** (`repo.maven.apache.org`) et met le résultat en cache. C'est
pour cela que le premier `mvn install` est long et les suivants rapides.

#### Convention plutôt que configuration

Maven impose une arborescence, et en échange ne demande aucune configuration :

| Dossier | Contenu | Devient, dans le `.war` |
|---------|---------|--------------------------|
| `src/main/java` | code source | `WEB-INF/classes` |
| `src/main/resources` | `.properties`, `.xml` de config | `WEB-INF/classes` |
| `src/main/webapp` | JSP, CSS, `WEB-INF` | la racine du `.war` |
| `src/test/java` | tests | *(jamais empaqueté)* |
| `target/` | tout ce qui est généré | — |

> À retenir : **`src/main/resources` finit dans le classpath**. C'est pour cela
> que `database.properties` se lit avec
> `getClassLoader().getResourceAsStream("database.properties")` et non avec un
> chemin de fichier — le fichier n'existe plus en tant que tel, il est *dans* une
> archive.

#### Le cycle de vie et les phases

`mvn` n'exécute pas des tâches mais des **phases**, et toutes les phases
précédentes sont jouées automatiquement :

```
validate → compile → test → package → verify → install → deploy
```

| Commande | Ce qu'elle fait réellement |
|----------|----------------------------|
| `mvn clean` | supprime `target/` |
| `mvn compile` | compile `src/main/java` vers `target/classes` |
| `mvn test` | compile et exécute les tests |
| `mvn package` | produit le `.jar` / `.war` dans `target/` |
| `mvn install` | fait `package` **puis copie le résultat dans `~/.m2`**, ce qui le rend visible aux autres projets de la machine |

#### Les portées (`scope`) — un tableau à connaître

| Scope | Compilation | Tests | Dans `WEB-INF/lib` | Exemple ici |
|-------|-------------|-------|--------------------|-------------|
| `compile` *(défaut)* | ✅ | ✅ | ✅ | `spring-webmvc`, `hibernate-core` |
| `provided` | ✅ | ✅ | ❌ | `javax.servlet-api` — fourni par Tomcat |
| `runtime` | ❌ | ✅ | ✅ | `mysql-connector-java` — chargé par son nom |
| `test` | ❌ | ✅ | ❌ | `junit-jupiter`, `spring-test` |

Comprendre `provided` et `runtime` suffit souvent à expliquer 90 % des problèmes
de déploiement.

#### La transitivité

Déclarer une dépendance amène **aussi les siennes**. `spring-webmvc` seul fait
venir `spring-web`, `spring-context`, `spring-beans`, `spring-core`,
`spring-aop`, `spring-expression`, `spring-jcl`. On déclare 8 dépendances, on en
obtient une quarantaine.

Pour voir l'arbre réel :

```bash
mvn dependency:tree
```

Quand deux chemins amènent deux versions différentes de la même bibliothèque,
Maven applique la règle du **plus proche dans l'arbre** (*nearest wins*). Si le
choix est mauvais, on force la version, ou on écarte le coupable :

```xml
<dependency>
  <groupId>…</groupId>
  <artifactId>…</artifactId>
  <exclusions>
    <exclusion><groupId>…</groupId><artifactId>…</artifactId></exclusion>
  </exclusions>
</dependency>
```

#### Les plugins

Maven n'exécute rien lui-même : tout est fait par des plugins attachés aux
phases.

| Plugin | Phase | Rôle |
|--------|-------|------|
| `maven-compiler-plugin` | `compile` | appelle `javac` avec `source`/`target` 11 |
| `maven-surefire-plugin` | `test` | exécute les tests JUnit |
| `maven-war-plugin` | `package` | assemble le `.war` |

`<failOnMissingWebXml>false</failOnMissingWebXml>` est indispensable ici : par
défaut le plugin refuse de construire un `.war` sans `web.xml`, or ce projet
démarre en Java Config.

### 2.4 Spring : l'inversion de contrôle et l'injection de dépendances

#### Le problème du `new`

```java
public class RessourceController {
    private IRessourceService service = new RessourceServiceImpl(new RessourceRepositoryImpl());   // ✗
}
```

Ce code **fonctionne**, mais :

- le contrôleur est soudé à une implémentation précise ; changer de DAO oblige à
  modifier le contrôleur ;
- impossible de le tester sans base de données ;
- chaque contrôleur recrée sa propre chaîne d'objets ;
- toute la configuration (URL de la base, etc.) remonte jusqu'ici.

#### L'inversion de contrôle (IoC)

L'idée tient en une phrase : **ce n'est plus mon code qui crée ses dépendances,
c'est un conteneur qui les lui fournit**. Le contrôle est « inversé ».

L'**injection de dépendances** (DI) est la mise en œuvre concrète de cette idée.
Ma classe se contente de *déclarer* ce dont elle a besoin :

```java
@Controller
public class RessourceController {

    private final IRessourceService service;      // une INTERFACE, pas une implémentation

    @Autowired
    public RessourceController(IRessourceService service) {  // je déclare mon besoin
        this.service = service;
    }
}
```

#### Le conteneur : `ApplicationContext`

`ApplicationContext` est le conteneur Spring. Il contient des **beans** (des
objets qu'il a créés et dont il gère le cycle de vie). Au démarrage il :

1. scanne les paquets indiqués par `@ComponentScan` ;
2. repère les classes portant un **stéréotype** ;
3. les instancie dans le bon ordre en résolvant leurs constructeurs ;
4. les garde à disposition.

```java
@Configuration
@ComponentScan({
        "com.groupeisi.ihm.controller",   // les @Controller de ce module
        "com.groupeisi.metier.service",   // le @Service, vit dans metier.jar
        "com.groupeisi.repository.dao"    // le @Repository, vit dans repository.jar
})
public class SpringWebConfig implements WebMvcConfigurer { … }
```

#### Les stéréotypes

| Annotation | Couche | Différence réelle |
|------------|--------|-------------------|
| `@Component` | générique | la base : « fais de moi un bean » |
| `@Repository` | persistance | un `@Component` + éligible à la traduction d'exceptions de persistance |
| `@Service` | métier | un `@Component` — la différence est **sémantique** |
| `@Controller` | présentation | un `@Component` + ses méthodes deviennent scrutées par Spring MVC |
| `@Configuration` | configuration | une classe qui **déclare des beans** via des méthodes `@Bean` |

> Question fréquente : « quelle est la différence entre `@Service` et
> `@Component` ? » Réponse honnête : **techniquement aucune** dans ce projet.
> C'est une convention de lisibilité, qui indique la couche à laquelle appartient
> la classe. `@Controller` et `@Configuration`, en revanche, changent réellement
> le comportement.

#### Injection par constructeur, et pourquoi

| | Par attribut (`@Autowired` sur le champ) | Par constructeur |
|---|---|---|
| Dépendance obligatoire | non garantie | garantie |
| Champ `final` (immuable) | impossible | possible |
| Test sans Spring | nécessite de la réflexion | un simple `new` suffit |
| Dépendances circulaires | masquées | détectées au démarrage |

C'est la raison pour laquelle **tout le projet injecte par constructeur**.

#### Le scope par défaut : singleton

Sauf indication contraire, un bean Spring est un **singleton** : une seule
instance de `RessourceServiceImpl` sert toutes les requêtes de tous les utilisateurs. Elle
doit donc être **sans état** — pas d'attribut modifiable, uniquement des
dépendances `final`. C'est exactement la même contrainte que pour les servlets.

#### Java Config plutôt que XML

Historiquement Spring se configurait en XML (`applicationContext.xml`,
`dispatcher-servlet.xml`). Depuis Spring 3, on utilise des classes annotées
`@Configuration` : le compilateur vérifie les types, l'IDE permet la navigation
et le refactoring. C'est ce que fait `SpringWebConfig`.

### 2.5 Spring MVC : le patron *Front Controller*

#### Le problème

Sans framework, chaque page demanderait sa propre servlet et son propre
`web.xml`. Vingt écrans = vingt servlets, avec vingt fois le même code de lecture
de paramètres, de gestion d'erreurs et de redirection.

#### La solution : une seule porte d'entrée

Le patron **Front Controller** consiste à faire passer *toutes* les requêtes par
une servlet unique qui **délègue**. Chez Spring, cette servlet s'appelle la
`DispatcherServlet`.

```
requête HTTP
    │
    ▼
┌──────────────────────┐
│  DispatcherServlet   │  ← une seule servlet, mappée sur "/"
└──────────┬───────────┘
           │ 1. quelle méthode traite cette URL ?
           ▼
   ┌──────────────────┐
   │  HandlerMapping  │  lit les @GetMapping / @PostMapping
   └────────┬─────────┘
            │ 2. je convertis les paramètres HTTP en arguments Java
            ▼
   ┌──────────────────┐
   │  HandlerAdapter  │  @RequestParam, @PathVariable, @ModelAttribute…
   └────────┬─────────┘
            │ 3. appel réel
            ▼
   ┌──────────────────┐
   │  @Controller     │  ← RessourceController : renvoie un nom de vue
   └────────┬─────────┘     et remplit le Model
            │ 4. "ressources" → quel fichier ?
            ▼
   ┌──────────────────┐
   │   ViewResolver   │  TilesViewResolver, puis InternalResourceViewResolver
   └────────┬─────────┘
            │ 5. rendu
            ▼
        HTML → réponse HTTP
```

#### Le `Model`

`Model` est, en pratique, une `Map<String, Object>`. Tout ce qu'on y dépose est
recopié dans les **attributs de la requête**, donc lisible depuis la vue :

```java
model.addAttribute("ressources", …);   // côté Java
```
```
${ressources}                              <!-- côté vue -->
```

#### Ce que peut renvoyer une méthode de contrôleur

| Retour | Effet |
|--------|-------|
| `"ressources"` | rendu de la vue du même nom (*forward* interne : l'URL ne change pas) |
| `"redirect:/xxx"` | réponse HTTP **302** : le navigateur refait une requête, l'URL change |
| `"forward:/xxx"` | transfert interne vers une autre URL |

#### Pourquoi mapper sur `/` (et la conséquence)

`getServletMappings()` renvoie `"/"` : la `DispatcherServlet` prend **toutes** les
URL, y compris `/resources/css/style.css`. Elle chercherait un contrôleur pour le
CSS, n'en trouverait pas, et renverrait 404 — d'où une page sans style. C'est
exactement le rôle de :

```java
@Override
public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/resources/**")
            .addResourceLocations("/resources/");
}
```

#### Le démarrage sans `web.xml`

Depuis **Servlet 3.0**, le conteneur scanne les `.jar` de `WEB-INF/lib` à la
recherche d'implémentations de `ServletContainerInitializer`. Spring en fournit
une, `SpringServletContainerInitializer`, qui cherche à son tour toutes les
classes implémentant `WebApplicationInitializer`. Notre `MyServletInitializer`
hérite de `AbstractAnnotationConfigDispatcherServletInitializer`, qui implémente
cette interface : Tomcat l'appelle donc automatiquement, sans aucun XML.

```java
public class MyServletInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    protected Class<?>[] getRootConfigClasses()    { return new Class[0]; }
    protected Class<?>[] getServletConfigClasses() { return new Class[]{SpringWebConfig.class}; }
    protected String[]   getServletMappings()      { return new String[]{"/"}; }

    protected Filter[] getServletFilters() {                 // UTF-8 forcé
        CharacterEncodingFilter f = new CharacterEncodingFilter();
        f.setEncoding("UTF-8");
        f.setForceEncoding(true);
        return new Filter[]{f};
    }
}
```

> **Contexte racine et contexte web.** Spring MVC prévoit deux conteneurs
> imbriqués : le *root context* (services, sources de données — partagé) et le
> *servlet context* (contrôleurs, vues). Ce projet n'utilise que le second, d'où
> `getRootConfigClasses()` qui renvoie un tableau vide. C'est une simplification
> volontaire, correcte pour une application à une seule `DispatcherServlet`.

### 2.6 JPA et Hibernate : l'ORM

#### Le problème : deux mondes qui ne se ressemblent pas

| Monde objet | Monde relationnel |
|-------------|-------------------|
| objets, références | lignes, clés étrangères |
| héritage, polymorphisme | n'existe pas |
| identité par référence | identité par clé primaire |
| navigation `a.getB().getC()` | jointures |

Cet écart s'appelle l'*impedance mismatch*. Un **ORM** (*Object-Relational
Mapping*) fait le pont : on manipule des objets, il produit le SQL.

#### JPA ≠ Hibernate

| | JPA | Hibernate |
|---|-----|-----------|
| Nature | une **spécification** | une **implémentation** |
| Livré sous forme de | annotations et interfaces (`javax.persistence`) | code exécutable |
| Autres implémentations | EclipseLink, OpenJPA | — |

Dans ce projet, **les annotations de l'entité sont du JPA pur** (`@Entity`,
`@Id`, `@Column`, `@Table`) : elles sont portables. En revanche `SessionFactory`,
`Session` et le HQL sont spécifiques à Hibernate. C'est un compromis assumé, et
c'est aussi pourquoi tout ce code est confiné dans **une seule couche**.

#### Les trois objets d'Hibernate

| Objet | Coût | Durée de vie | Thread-safe |
|-------|------|--------------|-------------|
| `SessionFactory` | **très lourd** (analyse des entités, pool de connexions) | toute l'application | ✅ oui |
| `Session` | léger | une **unité de travail** | ❌ **non** |
| `Transaction` | — | une opération | — |

D'où le patron employé partout dans le projet :

```java
try (Session session = HibernateUtil.getSessionFactory().openSession()) {
    Transaction tx = session.beginTransaction();
    …
    tx.commit();
} catch (Exception e) {
    tx.rollback();     // on ne laisse JAMAIS une écriture à moitié faite
}
```

- **`SessionFactory` en singleton** : la reconstruire à chaque requête
  écroulerait les performances.
- **Une `Session` par opération**, ouverte et fermée par le
  `try-with-resources` : conserver une `Session` dans un attribut provoquerait
  des fuites de connexions et des mélanges de données entre utilisateurs
  simultanés (elle n'est pas thread-safe).

#### Le cycle de vie d'une entité

```
   new RessourceEntity()          ┌──────────────┐
        │                    │  TRANSIENT   │  simple objet Java,
        │                    └──────┬───────┘  la base l'ignore
        │  session.save(e)          │
        ▼                           ▼
   ┌──────────────┐  session.evict / close   ┌──────────────┐
   │  PERSISTENT  │ ───────────────────────► │   DETACHED   │
   │  (managed)   │ ◄─────────────────────── │              │
   └──────┬───────┘      session.merge(e)    └──────────────┘
          │ session.delete(e)
          ▼
   ┌──────────────┐
   │   REMOVED    │
   └──────────────┘
```

Deux mécanismes en découlent, et ils expliquent le code du DAO :

- **Le cache de premier niveau.** La `Session` *est* ce cache. Deux `get()` du
  même identifiant dans la même session ne déclenchent **qu'une seule** requête
  SQL.
- **Le *dirty checking*.** Sur un objet `PERSISTENT`, un simple
  `entite.setNom("…")` suffit : au `commit`, Hibernate compare l'état de l'objet
  à celui qu'il avait au chargement et émet l'`UPDATE` tout seul.

> **Pourquoi `merge()` et non `update()` dans `RepositoryImpl` ?** Parce qu'ici
> la session est refermée à chaque opération : tout objet qui remonte vers le
> service est **détaché**. `merge()` sait recoller un objet détaché à une
> nouvelle session, et fonctionne même si une instance portant le même
> identifiant y est déjà attachée — là où `update()` lèverait une exception.

#### Les trois façons d'interroger la base

| Moyen | Ressemble à | Vérifié par le compilateur | Utilisé ici pour |
|-------|-------------|-----------------------------|------------------|
| **HQL / JPQL** | du SQL, mais sur des **classes** | non (chaîne) | recherches, filtres, agrégats |
| **API Criteria** | du code Java | **oui** | `findAll`, `count`, `existsById` |
| **SQL natif** | du SQL | non | *(non utilisé)* |

```java
// HQL : RessourceEntity et r.nom sont des noms JAVA, pas des noms de colonnes
"FROM RessourceEntity e WHERE lower(e.nom) LIKE :motCle"

// Criteria : la même idée, construite objet par objet
CriteriaQuery<RessourceEntity> q = cb.createQuery(RessourceEntity.class);
Root<RessourceEntity> root = q.from(RessourceEntity.class);
q.select(root).orderBy(cb.asc(root.get("nom")));
```

> 🔒 **Les paramètres nommés (`:motCle`) ne sont pas une coquetterie.** Écrire
> `"… LIKE '%" + motCle + "%'"` ouvre la porte à l'**injection SQL** : un
> utilisateur saisissant `' OR '1'='1` récupérerait toute la table. Avec un
> paramètre nommé, la valeur est transmise séparément au pilote JDBC (via un
> `PreparedStatement`) et ne peut **jamais** être interprétée comme du code.

#### Le dialecte

Le même HQL doit produire du SQL différent selon la base (limite de pagination,
types, fonctions). Le **dialecte** est la classe qui sait faire cette traduction :

```properties
db.dialect=org.hibernate.dialect.MySQL8Dialect
# MariaDB (XAMPP) : org.hibernate.dialect.MariaDB103Dialect
```

#### `hbm2ddl.auto` : la génération du schéma

| Valeur | Effet | Quand l'utiliser |
|--------|-------|------------------|
| `none` | ne touche à rien | production |
| `validate` | vérifie que la table correspond, échoue sinon | production prudente |
| `update` | crée la table, ajoute les colonnes manquantes | **développement — utilisé ici** |
| `create` | **supprime** puis recrée à chaque démarrage | tests jetables |
| `create-drop` | idem + supprime à l'arrêt | tests d'intégration |

> ⚠️ `update` n'enlève ni ne modifie jamais une colonne existante, et `create`
> **efface les données à chaque démarrage**. Ne jamais mettre `create` sur une
> base qui compte.

#### Les transactions

Une transaction garantit les propriétés **ACID** : *Atomicité* (tout ou rien),
*Cohérence*, *Isolation* (les transactions concurrentes ne se voient pas à
moitié), *Durabilité*. Concrètement, dans ce projet, cela signifie qu'une
opération qui échoue à mi-chemin est **intégralement annulée** par le
`rollback()`.

### 2.7 JDBC et le pilote MySQL

**Hibernate ne remplace pas JDBC : il l'utilise.** JDBC est l'API standard Java
pour dialoguer avec une base relationnelle :

| Interface JDBC | Rôle |
|----------------|------|
| `Driver` | sait ouvrir une connexion vers un SGBD donné |
| `Connection` | une connexion ouverte |
| `PreparedStatement` | une requête **paramétrée** (précompilée, protégée de l'injection) |
| `ResultSet` | le curseur sur les lignes retournées |

Comme l'API Servlet, JDBC n'est qu'un ensemble d'interfaces : il faut un
**pilote** qui les implémente pour un SGBD précis. C'est le rôle de
`mysql-connector-java`.

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/gestion_ressources_db?useUnicode=true&characterEncoding=UTF-8&…
```

Le pilote est déclaré en **`<scope>runtime</scope>`** parce qu'aucune ligne de
notre code ne le nomme : c'est Hibernate qui le charge dynamiquement à partir de
la chaîne `com.mysql.cj.jdbc.Driver`. Il n'est donc pas nécessaire à la
compilation.

| Paramètre de l'URL | Pourquoi il est là |
|--------------------|--------------------|
| `characterEncoding=UTF-8` | sans lui, les accents sont stockés en `?` |
| `serverTimezone=UTC` | le pilote MySQL 8 refuse de se connecter si le fuseau est ambigu |
| `allowPublicKeyRetrieval=true` | nécessaire avec `caching_sha2_password` en connexion non chiffrée |
| `useSSL=false` | acceptable en local uniquement |

Enfin, `hibernate.pool_size=10` active le **pool de connexions** intégré :
ouvrir une connexion TCP + authentification coûte des dizaines de millisecondes,
on les recycle donc au lieu d'en ouvrir une par requête.

### 2.8 La vue : JSP, EL et JSTL

#### Une JSP **est** une servlet

C'est le point le plus souvent ignoré. Au premier appel, Tomcat (via son
compilateur *Jasper*) **traduit le fichier `.jsp` en code Java**, le compile, puis
exécute la servlet obtenue. Le HTML statique devient une suite de
`out.write("…")`.

```
ressources.jsp  ──Jasper──►  ressources_jsp.java  ──javac──►  ressources_jsp.class
```

Conséquences pratiques : la première ouverture d'une page est plus lente que les
suivantes, et une erreur de syntaxe JSP apparaît comme une **erreur de
compilation Java** dans les logs de Tomcat.

#### Comment on arrive sur la JSP

Le contrôleur ne renvoie pas un fichier mais un **nom logique** :

```java
return "ressources";
```

Le `ViewResolver` le transforme en chemin :

```
nom logique   : "ressources"
prefix        : /WEB-INF/views/
suffix        : .jsp
fichier rendu : /WEB-INF/views/ressources.jsp
```

> Dans le module `ihm`, ce résolveur n'est que le **second** consulté :
> Spring interroge d'abord le `TilesViewResolver`, qui cherche une définition
> portant ce nom dans `tiles.xml`. Voir la sous-section suivante.

puis effectue un **forward interne** (`RequestDispatcher.forward`) : le serveur
passe la main à la JSP **sans que le navigateur en sache rien**. L'URL affichée
reste celle du contrôleur.

#### EL — le langage d'expression `${…}`

`${ressource.nom}` n'est pas de la magie : l'EL cherche un attribut nommé
`ressource` en parcourant **quatre portées, dans cet ordre** :

```
page  →  request  →  session  →  application
```

`model.addAttribute("ressources", liste)` place la valeur dans la portée
**request** : c'est là que l'EL la trouve.

Ensuite, `.nom` suit la **convention JavaBean** : l'EL appelle
`getNom()`. Pour un booléen, elle appelle `isEtat()` — c'est
pourquoi `${ressource.etat}` fonctionne sans qu'il existe de méthode
`getEtat()`.

#### JSTL — la bibliothèque de balises standard

JSTL ajoute à la JSP les structures de contrôle qui lui manquent. Elle se déclare
en tête de page :

```jsp
<%@ taglib prefix="c"   uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn"  uri="http://java.sun.com/jsp/jstl/functions" %>
```

| Bibliothèque | Préfixe | Contenu |
|--------------|---------|---------|
| **Core** | `c:` | `forEach`, `if`, `choose`, `set`, `out`, `url` |
| **Formatting** | `fmt:` | `formatNumber`, `formatDate`, `message` |
| **Functions** | `fn:` | `length`, `substring`, `toUpperCase`, `contains` |

> ⚠️ La dépendance `javax.servlet:jstl` est **indispensable** : sans elle, les
> balises `<c:forEach>` ne sont pas reconnues et sont recopiées telles quelles
> dans le HTML envoyé au navigateur.

#### Pourquoi aucun scriptlet `<% … %>`

Il serait techniquement possible d'écrire du Java directement dans la JSP :

```jsp
<%  List<Ressource> l = (List<Ressource>) request.getAttribute("ressources");
    for (Ressource e : l) { %>
        <tr><td><%= e.getNom() %></td></tr>
<%  } %>
```

C'est proscrit : le code métier se disperse dans les pages, rien n'est testable,
le typage n'est plus vérifié, et la moindre modification demande de relire du
HTML mélangé à du Java. **Aucune JSP de ce projet ne contient de scriptlet.**

#### `<c:out>` et la protection XSS

```jsp
<c:out value="${ressource.nom}"/>
```

`<c:out>` **échappe le HTML** : si un utilisateur enregistre un texte contenant
`<script>alert(1)</script>`, la page affichera le texte au lieu de l'exécuter.
C'est la protection de base contre les attaques **XSS** (*Cross-Site Scripting*).


#### Le patron *Composite View* — ce que Tiles ajoute

JSTL sait afficher des données, mais pas **assembler une page**. Sans Tiles,
chaque JSP doit recopier l'en-tête, le menu et le pied de page : dix pages =
dix copies à maintenir, et un lien de menu ajouté = dix fichiers à modifier.

Le patron **Composite View** consiste à décrire une page comme un **assemblage de
régions**. Tiles 3 en est l'implémentation :

```
              baseLayout.jsp  (le squelette, écrit UNE fois)
        ┌────────────────────────────────────────────┐
        │  <tiles:insertAttribute name="header"/>    │ ← header.jsp
        ├────────────────────────────────────────────┤
        │  <tiles:insertAttribute name="menu"/>      │ ← menu.jsp
        ├────────────────────────────────────────────┤
        │                                            │
        │  <tiles:insertAttribute name="body"/>      │ ← la SEULE région
        │                                            │   qui change
        ├────────────────────────────────────────────┤
        │  <tiles:insertAttribute name="footer"/>    │ ← footer.jsp
        └────────────────────────────────────────────┘
```

Trois pièces suffisent :

| Pièce | Rôle |
|-------|------|
| `tiles.xml` | déclare le squelette et, pour chaque page, ce qui remplit chaque région |
| `baseLayout.jsp` | le squelette : du HTML plus des « trous » `<tiles:insertAttribute>` |
| les fragments | `header.jsp`, `menu.jsp`, `footer.jsp`, et le contenu propre à chaque page |

Le nom de la définition Tiles correspond **exactement** à la chaîne retournée par
le contrôleur : `return "ressources";` → `<definition name="ressources" …>`.

Enfin, l'intégration à Spring (`TilesConfigurer`, `TilesViewResolver`,
`TilesView`) est fournie par **`spring-webmvc` lui-même** : aucune dépendance
supplémentaire n'est nécessaire de ce côté.

### 2.9 REST et JAX-RS : le module `api`

#### Ce qu'est REST

REST n'est pas une technologie mais un **style d'architecture**. Ses principes
utiles ici :

| Principe | Traduction concrète |
|----------|---------------------|
| Tout est **ressource**, identifiée par une URL | `/rest/ressources/RES-001` |
| Le **verbe HTTP** porte l'intention | `GET` lire, `POST` créer, `PUT` remplacer, `DELETE` supprimer |
| Les réponses sont **auto-descriptives** | le **code de statut** dit ce qui s'est passé |
| Sans état | aucune session : chaque requête est complète |

On ne met donc pas le verbe dans l'URL : ni `/getRessource`, ni `/deleteRessource`.
L'URL nomme la chose, la méthode HTTP dit ce qu'on en fait.

| Verbe | Idempotent | Sens |
|-------|-----------|------|
| `GET` | ✅ | lire, jamais modifier |
| `POST` | ❌ | créer — rejouer crée un second exemplaire |
| `PUT` | ✅ | remplacer — rejouer laisse le même état |
| `DELETE` | ✅ | supprimer |

Les codes de statut employés dans ce projet :

| Code | Nom | Utilisé quand |
|------|-----|---------------|
| `200` | OK | lecture ou modification réussie |
| `201` | Created | création réussie — avec l'en-tête `Location` |
| `204` | No Content | suppression réussie, rien à renvoyer |
| `400` | Bad Request | données invalides — c'est **la requête** qui est fautive |
| `404` | Not Found | l'identifiant demandé n'existe pas |
| `409` | Conflict | la demande est valide mais entre en conflit (identifiant déjà pris) |
| `503` | Service Unavailable | panne temporaire (base injoignable) |

#### JAX-RS et RESTEasy

Encore une fois : **une spécification et une implémentation**.

| | JAX-RS | RESTEasy |
|---|--------|----------|
| Nature | spécification (`javax.ws.rs`) | implémentation (Red Hat) |
| Fournit | `@Path`, `@GET`, `@Produces`, `Response` | le moteur qui les exécute |
| Alternatives | — | Jersey, Apache CXF |

Les annotations principales :

| Annotation | Rôle |
|------------|------|
| `@ApplicationPath("/rest")` | préfixe commun à toutes les URL du module |
| `@Path("/ressources")` | URL de la ressource |
| `@GET` / `@POST` / `@PUT` / `@DELETE` | verbe traité |
| `@Produces(APPLICATION_JSON)` | format renvoyé |
| `@Consumes(APPLICATION_JSON)` | format accepté en entrée |
| `@PathParam("id")` | segment variable de l'URL |
| `@QueryParam("q")` | paramètre de la *query string* |
| `@Provider` + `ExceptionMapper<E>` | traduit une exception Java en réponse HTTP |

#### Comment le JSON est produit

Le contrôleur renvoie un objet Java ; c'est un **fournisseur** (`provider`) qui le
sérialise. Ici `resteasy-jackson2-provider` branche **Jackson**, qui lit les
getters du DTO pour produire le JSON, et inversement appelle les setters pour
reconstruire l'objet à partir du corps de la requête. C'est aussi pourquoi le DTO
doit posséder un **constructeur sans argument**.

#### Le démarrage, là encore sans servlet déclarée

`resteasy-servlet-initializer` s'appuie sur le même mécanisme
`ServletContainerInitializer` de Servlet 3.0 : il détecte la classe annotée
`@ApplicationPath` et enregistre lui-même la servlet JAX-RS. Le `web.xml` du
module ne contient donc aucune `<servlet>`.

### 2.10 SOAP et JAX-WS : le module `webservices`

#### SOAP en une page

SOAP est un protocole d'échange de messages **XML**, bien plus ancien et bien plus
formel que REST.

| | REST | SOAP |
|---|------|------|
| Format | JSON (souvent) | **XML obligatoirement** |
| Transport | HTTP | HTTP, mais aussi JMS, SMTP… |
| Contrat | documentation | **WSDL**, lisible par une machine |
| Verbe HTTP | porteur de sens | toujours `POST` |
| Génération de client | manuelle | **automatique** depuis le WSDL |
| Poids | léger | verbeux |

Un message SOAP est une **enveloppe** :

```xml
<soap:Envelope>
  <soap:Header>…</soap:Header>   <!-- facultatif : sécurité, transaction -->
  <soap:Body>
      …la demande ou la réponse…
      <soap:Fault>…</soap:Fault> <!-- en cas d'erreur -->
  </soap:Body>
</soap:Envelope>
```

Une erreur ne se signale pas par un code HTTP mais par un **`<soap:Fault>`** :
c'est la raison pour laquelle le service laisse volontairement remonter ses
exceptions métier.

#### Le WSDL

Le **WSDL** (*Web Services Description Language*) est le contrat, en XML : il
décrit les opérations, leurs paramètres, leurs types et l'adresse du service. Son
intérêt est qu'il est **exploitable par un outil** : à partir du WSDL, SoapUI ou
`wsimport` génèrent un client complet dans n'importe quel langage. C'est ce que
REST n'offre pas nativement.

Ici il est **généré automatiquement** à partir des annotations Java, et servi
sur `…/ressourceWebService?wsdl`.

#### JAX-WS, Metro et JAXB

| Brique | Rôle |
|--------|------|
| **JAX-WS** (`javax.jws`, `javax.xml.ws`) | la spécification : `@WebService`, `@WebMethod`, `@WebParam` |
| **Metro / JAX-WS RI** (`jaxws-rt`) | l'implémentation : publie l'endpoint, génère le WSDL, fournit `WSServlet` |
| **JAXB** (`javax.xml.bind`) | la traduction **objet ⇄ XML** : `@XmlRootElement`, `@XmlElement` |

JAXB joue exactement le rôle que Jackson joue pour le JSON du module `api`.

| Annotation JAXB | Effet |
|-----------------|-------|
| `@XmlRootElement` | la classe peut devenir un élément racine XML |
| `@XmlAccessorType(FIELD)` | JAXB lit les **attributs** et non les getters |
| `@XmlElement(name=…)` | nomme la balise produite |
| `@XmlElementWrapper` | encadre une liste d'une balise parente |
| `@XmlType(propOrder=…)` | fixe l'ordre des balises, imposé par le schéma |

#### Le rôle de chaque annotation JAX-WS sur le contrat

| Annotation | Effet dans le WSDL |
|------------|--------------------|
| `@WebService` | la classe devient un service |
| `@WebMethod(operationName)` | nomme l'opération |
| `@WebParam(name)` | nomme le paramètre — sans elle, le WSDL affiche `arg0`, `arg1`… |
| `@WebResult(name)` | nomme l'élément de réponse |
| `@RequestWrapper(localName)` | nomme l'élément racine de la requête |

`@RequestWrapper` est **obligatoire** dès qu'il y a plusieurs opérations : en
style *document/literal wrapped*, deux opérations ne peuvent pas partager le même
nom d'élément racine, et le déploiement échouerait.

#### La publication

Contrairement aux deux autres modules, celui-ci **déclare** sa servlet, parce que
le runtime Metro a besoin d'un descripteur :

| Fichier | Rôle |
|---------|------|
| `WEB-INF/sun-jaxws.xml` | associe la classe d'implémentation à une URL |
| `WEB-INF/web.xml` | déclare `WSServletContextListener` (qui lit le fichier ci-dessus) et `WSServlet` (qui reçoit les enveloppes) |

### 2.11 Maven multi-modules : le *reactor*

#### Pourquoi découper

Un projet mono-module aurait fonctionné. Le découpage apporte trois choses que
l'examen demandait implicitement :

1. **Une dépendance à sens unique, vérifiée par le compilateur.** `repository` ne
   compile pas contre `ihm` : il lui est donc *physiquement impossible* d'appeler
   du code web depuis la persistance. Dans un mono-module, seule la discipline
   l'empêcherait.
2. **Un artefact réutilisable.** `repository.jar` et `metier.jar` sont produits
   une fois et embarqués dans les **trois** `.war`. Il n'existe qu'un seul
   exemplaire du code métier.
3. **Trois livrables séparés.** On peut redéployer l'API sans toucher à l'IHM.

#### Le POM parent

```xml
<packaging>pom</packaging>          <!-- ne produit aucun binaire -->
<modules>
    <module>common</module>
    <module>repository</module>
    <module>metier</module>
    <module>ihm</module>
    <module>api</module>
    <module>webservices</module>
</modules>
```

Un POM parent `<packaging>pom</packaging>` ne produit rien : il **agrège** des
modules et leur **lègue** ses propriétés, son `dependencyManagement` et son
`pluginManagement`.

#### Le *reactor*

`mvn install` à la racine construit les six modules. **L'ordre écrit dans
`<modules>` n'est pas celui qui est suivi** : Maven lit les dépendances déclarées
entre modules et calcule lui-même un ordre valide — c'est le *reactor*.

```
common → repository → metier → ihm → api → webservices
```

#### `dependencyManagement` : le vrai bénéfice

```xml
<!-- dans le parent : on FIXE la version, on ne déclare rien -->
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework</groupId>
      <artifactId>spring-webmvc</artifactId>
      <version>5.2.22.RELEASE</version>
    </dependency>
  </dependencies>
</dependencyManagement>
```

```xml
<!-- dans un enfant : on DÉCLARE, sans version -->
<dependency>
  <groupId>org.springframework</groupId>
  <artifactId>spring-webmvc</artifactId>
</dependency>
```

`dependencyManagement` **n'ajoute aucune dépendance** : il fixe la version de
celles que les enfants déclareront. Résultat : il ne peut pas exister deux
versions de Spring dans le projet, donc pas de `NoSuchMethodError` au
déploiement. `pluginManagement` fait la même chose pour les plugins.

#### `mvn install` plutôt que `mvn package`

`package` s'arrête à `target/`. `install` **copie les artefacts dans
`~/.m2/repository`**, ce qui les rend visibles aux autres modules. Sans lui, un
module construit seul (`mvn -pl ihm package`) ne trouverait pas `metier`.

### 2.12 SLF4J et Logback : façade et implémentation

Deux artefacts pour une seule fonctionnalité, et c'est volontaire :

| Artefact | Rôle |
|----------|------|
| `slf4j-api` | la **façade** : les interfaces `Logger` / `LoggerFactory` que le code appelle |
| `logback-classic` | l'**implémentation** : celle qui écrit réellement dans la console |

Le code ne dépend que de la façade :

```java
private static final Logger LOG = LoggerFactory.getLogger(MaClasse.class);
LOG.info("Enregistrement de {}", identifiant);
```

Remplacer Logback par Log4j2 se ferait donc **sans toucher une ligne de code**,
en changeant une dépendance. C'est le même principe que JPA/Hibernate ou
Servlet/Tomcat : programmer contre une abstraction, choisir l'implémentation au
déploiement.

> **Pourquoi `LOG.info("… {}", x)` et non `LOG.info("… " + x)` ?** Avec les
> accolades, la concaténation n'a lieu **que si** le niveau est actif. Un
> `LOG.debug()` en production ne coûte alors presque rien.

La configuration se fait dans `src/main/resources/logback.xml` :

```xml
<configuration>
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder><pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern></encoder>
    </appender>

    <logger name="com.groupeisi"   level="INFO"/>   <!-- nos classes -->
    <logger name="org.hibernate.SQL" level="INFO"/>  <!-- DEBUG pour voir chaque requête -->

    <root level="WARN"><appender-ref ref="CONSOLE"/></root>
</configuration>
```

Les loggers sont **hiérarchiques** : un niveau posé sur `com.groupeisi` s'applique à
tous ses sous-paquets. Les niveaux vont de `TRACE` (tout) à `ERROR` (seulement
les pannes).

### 2.13 Le rôle de chaque dépendance

| Artefact | Module(s) | Scope | Rôle exact |
|----------|-----------|-------|------------|
| `org.springframework:spring-context` | `repository`, `metier` | compile | le conteneur IoC seul (`@Service`, `@Autowired`, `AnnotationConfigApplicationContext`) — **sans** la couche web, qui n'a rien à faire dans la persistance |
| `org.springframework:spring-webmvc` | `ihm` | compile | `DispatcherServlet`, `@Controller`, les `ViewResolver` **et** l'intégration Tiles |
| `javax.servlet:javax.servlet-api` | les 3 `.war` | **provided** | les interfaces Servlet, implémentées par Tomcat |
| `javax.servlet:jstl` | `ihm` | compile | les balises `c:`, `fn:` des JSP |
| `org.apache.tiles:tiles-jsp` | `ihm` | compile | la taglib `tiles:` et le moteur de composition |
| `org.hibernate:hibernate-core` | `repository` | compile | l'ORM : `SessionFactory`, `Session`, HQL, API Criteria |
| `mysql:mysql-connector-java` | `repository` | **runtime** | le pilote JDBC, chargé dynamiquement par Hibernate |
| `org.jboss.resteasy:resteasy-servlet-initializer` | `api` | compile | l'implémentation JAX-RS, et l'enregistrement automatique de la servlet REST |
| `org.jboss.resteasy:resteasy-jackson2-provider` | `api` | compile | branche **Jackson** : objets Java ⇄ JSON |
| `com.sun.xml.ws:jaxws-rt` | `webservices` | compile | le runtime SOAP **Metro** : `WSServlet`, génération du WSDL |
| `jakarta.jws:jakarta.jws-api` | `webservices` | compile | les annotations `@WebService`, `@WebMethod`, `@WebParam` (paquets `javax.jws`) |
| `jakarta.xml.bind:jakarta.xml.bind-api` | `webservices` | compile | l'API JAXB : objets Java ⇄ XML |
| `jakarta.xml.ws:jakarta.xml.ws-api` | `webservices` | compile | `@RequestWrapper` et le reste de l'API JAX-WS |
| `org.slf4j:slf4j-api` | tous | compile | la **façade** de journalisation |
| `ch.qos.logback:logback-classic` | les 3 `.war` | compile | l'**implémentation** de journalisation |
| `org.junit.jupiter:junit-jupiter` | `ihm` | test | moteur JUnit 5 |
| `org.springframework:spring-test` | `ihm` | test | support Spring dans les tests |

> Toutes les versions sont fixées **une seule fois**, dans le
> `dependencyManagement` du POM parent : les modules enfants déclarent
> `groupId` + `artifactId` sans `<version>`.

### 2.14 Le rôle de chaque module Maven

| Module | Packaging | Dépend de | Rôle | Il ne doit **jamais** connaître |
|--------|-----------|-----------|------|-------------------------------|
| `common` | `jar` | **rien** | le DTO `Ressource`, seul objet qui circule entre les couches | Spring, Hibernate, HTTP |
| `repository` | `jar` | `spring-context`, `hibernate-core` | l'entité JPA, `HibernateUtil`, le CRUD générique et les requêtes HQL | HTTP, JSON, SOAP |
| `metier` | `jar` | `common`, `repository`, `spring-context` | les **règles de gestion**, les exceptions métier, le mapper Entity ⇄ DTO | HTTP, JSON, SOAP |
| `ihm` | **`war`** | `metier`, `spring-webmvc`, `jstl`, `tiles-jsp` | l'interface web : contrôleur, vues JSP assemblées par Tiles, CSS | le SQL |
| `api` | **`war`** | `metier`, RESTEasy | l'API REST/JSON : ressources JAX-RS, mappers d'exceptions | le SQL |
| `webservices` | **`war`** | `metier`, JAX-WS RI | le service SOAP : contrat annoté, DTO XML, mapper | le SQL |

**La règle de lecture :** `common` est en bas, les trois `.war` sont en haut, et
les flèches ne remontent jamais. Le module `repository` ne compile pas contre
`ihm` : il lui est donc *physiquement impossible* d'appeler du code web depuis la
persistance.

> **Le point clé de l'examen se lit dans ce tableau :** les trois modules de
> présentation dépendent tous de `metier`, et d'aucun autre. Une règle de gestion
> écrite une fois s'applique donc aux trois canaux, et il est impossible de la
> contourner en passant par SOAP plutôt que par le formulaire web.

### 2.15 Les patrons de conception utilisés

Savoir **nommer** ce que l'on a écrit change complètement une présentation orale.

| Patron | Où il est dans le projet | Le problème qu'il résout |
|--------|--------------------------|--------------------------|
| **MVC** (Modèle-Vue-Contrôleur) | toute l'application | séparer les données, leur affichage et le pilotage des interactions |
| **Front Controller** | `DispatcherServlet` | une seule porte d'entrée qui délègue, au lieu d'une servlet par page |
| **Layered Architecture** | présentation → métier → persistance | chaque couche n'a qu'une seule raison de changer |
| **DAO** (*Data Access Object*) | `IRessourceRepository` / `RessourceRepositoryImpl` | isoler l'accès aux données derrière une interface : changer de base ne touche pas le métier |
| **Repository** | `Repository<T, ID>` / `RepositoryImpl` | offrir une collection d'objets d'apparence en mémoire, au-dessus du DAO |
| **Template Method** | `RepositoryImpl` abstrait, `RessourceRepositoryImpl` concret | le squelette CRUD est écrit une fois, la sous-classe n'ajoute que ses requêtes |
| **DTO** (*Data Transfer Object*) | `Ressource` | ce qui circule vers la vue n'est pas ce qui est stocké en base |
| **Mapper** | `RessourceMapper` | centraliser la traduction Entity ⇄ DTO au lieu de la disperser |
| **Service Layer** | `IRessourceService` / `RessourceServiceImpl` | un point d'entrée unique aux règles de gestion, indépendant du protocole |
| **Singleton** | `HibernateUtil.getSessionFactory()` | un objet coûteux construit une seule fois, de façon thread-safe |
| **Dependency Injection** | `@Autowired` sur les constructeurs | ne pas coder en dur les dépendances, rester testable |
| **Facade** | `slf4j-api` devant Logback | dépendre d'une abstraction, choisir l'implémentation au déploiement |
| **POST-Redirect-GET** | `return "redirect:/…"` | empêcher la double soumission d'un formulaire au rafraîchissement |
| **Composite View** | Apache Tiles : `baseLayout.jsp` + fragments | décrire une page comme un assemblage de régions |
| **Adapter** | les `ExceptionMapper` JAX-RS | traduire une exception métier en réponse HTTP sans que le métier connaisse HTTP |
| **Multi-tier / modularisation** | les 6 modules Maven | rendre la règle de dépendance vérifiable par le compilateur, pas seulement par la discipline |

---

## 3. Aperçu de l'application

### 3.1 Tableau de bord

![Tableau de bord](docs/01-tableau-de-bord.jpg)

L'écran d'accueil réunit quatre zones :

| Zone | Rôle |
|------|------|
| **Bandeau supérieur** | Identité de l'application, titre et sous-titre de la page courante. C'est un **fragment Tiles** : il est écrit une seule fois pour toute l'application. |
| **Quatre cartes d'indicateurs** | Total, disponibles, indisponibles, natures distinctes. Ces chiffres sont **comptés par MySQL** (`SELECT count(...)`), jamais calculés dans la JSP. |
| **Jauge de disponibilité** | Le pourcentage est calculé en Java par `RessourceServiceImpl.statistiques()` ; la JSP ne fait que poser la largeur de la barre. |
| **Filtres par nature** | La liste vient d'un `SELECT DISTINCT nature` : elle s'enrichit toute seule quand on ajoute une nouvelle catégorie. |

### 3.2 Inventaire

![Inventaire](docs/02-inventaire.jpg)

Le tableau affiche une ligne par ressource avec sa pastille d'initiales (verte si
disponible, rouge sinon), son identifiant, son nom, sa nature, son état et trois
actions : **basculer l'état**, **modifier**, **supprimer**.

Les compteurs des filtres (`Toutes (16)`, `Disponibles (12)`, `Indisponibles (4)`)
proviennent des mêmes statistiques que le tableau de bord : une seule méthode
métier alimente les deux pages.

### 3.3 Recherche

![Recherche](docs/06-recherche.jpg)

La recherche porte simultanément sur l'**identifiant**, le **nom** et la
**nature**. Le formulaire utilise la méthode `GET` : le mot-clé reste visible dans
l'URL (`/ihm/ressources?q=salle`), ce qui rend le résultat partageable et
« bookmarkable ».

### 3.4 Formulaire de création

![Formulaire de création](docs/03-formulaire-creation.jpg)

L'identifiant est **facultatif** : laissé vide, il est généré par le service sous
la forme `RES-4F2A19`. C'est la conséquence directe du sujet, qui impose un
identifiant `String` : il n'y a pas d'`AUTO_INCREMENT` possible.

### 3.5 Formulaire de modification

![Formulaire de modification](docs/04-formulaire-modification.jpg)

C'est **le même fichier JSP** que pour la création. Seul l'indicateur
`modeEdition` change : le titre, l'URL d'envoi et le libellé du bouton s'adaptent,
et le champ identifiant passe en lecture seule — c'est la clé primaire, elle ne
se modifie pas.

### 3.6 Erreur de validation métier

![Erreur de validation](docs/10-erreur-validation.jpg)

L'identifiant doit être unique. Lorsqu'un doublon est détecté, le formulaire est
**réaffiché avec les valeurs déjà saisies** — l'utilisateur ne perd pas sa saisie —
et le message d'erreur apparaît en haut de page.

### 3.7 Message de confirmation

![Message de succès](docs/05-message-succes.jpg)

Après une écriture, l'utilisateur est redirigé vers l'inventaire et un bandeau vert
confirme l'opération. Le message survit à la redirection grâce aux **attributs
flash** de Spring.

### 3.8 Page d'erreur fonctionnelle

![Page d'erreur](docs/07-page-erreur.jpg)

Un identifiant inconnu ne produit pas une trace Java de Tomcat, mais une page
propre servie par un `@ExceptionHandler` du contrôleur.

### 3.9 Le module `api`

![API REST](docs/08-api-rest.jpg)

### 3.10 Le module `webservices`

![Service SOAP](docs/09-service-soap.jpg)

---

## 4. Environnement et prérequis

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

### 4.1 Le pilotage des versions : `dependencyManagement`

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

### 4.2 Les dépendances principales, commentées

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

### 4.3 Un conflit de bibliothèques réglé explicitement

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

## 5. Installation et exécution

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

## 6. Architecture du projet

### 6.1 Les six modules et leurs dépendances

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

### 6.2 Arborescence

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

### 6.3 Le flux d'une requête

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

## 7. Le code expliqué, module par module

### 7.1 Module `common` — le DTO partagé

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

### 7.2 Module `repository` — la vraie persistance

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

### 7.3 Module `metier` — les règles de gestion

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

### 7.4 Module `ihm` — l'interface web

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

### 7.5 Module `api` — les services REST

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

### 7.6 Module `webservices` — le service SOAP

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

## 8. La vue : JSP + JSTL + Apache Tiles

### 8.1 Le principe de Tiles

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

### 8.2 Le fichier de définitions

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

### 8.3 Le template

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

### 8.4 Les balises JSTL utilisées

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

### 8.5 Un seul JSP pour créer **et** modifier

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

## 9. L'interface et le CSS

**Aucun framework CSS n'est utilisé** : ni Bootstrap, ni Tailwind. Le fichier
`ihm/src/main/webapp/resources/css/style.css` est écrit intégralement à la main
(≈ 700 lignes) et organisé en neuf sections qui suivent le découpage des fragments
Tiles : variables, base, header, menu, contenu, tableau, formulaire, pied de page,
responsive.

### 9.1 Un thème piloté par des variables CSS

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

### 9.2 Un conteneur partagé par les quatre régions Tiles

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

### 9.3 Les cartes d'indicateurs : CSS Grid

```css
.stats {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 18px;
}
```

### 9.4 Les icônes : du SVG en ligne

```css
svg { fill: none; stroke: currentColor; stroke-width: 1.9; }
```

Aucune police d'icônes ni image à télécharger (donc aucune requête réseau
supplémentaire), un rendu net à toutes les résolutions, et `currentColor` qui fait
suivre automatiquement la couleur du texte au survol.

### 9.5 L'accessibilité au clavier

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

### 9.6 Le responsive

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

## 10. Ce qui change par rapport au projet d'origine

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

## 11. Vérifications effectuées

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

## 12. Ce qu'il faut retenir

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

## 13. Glossaire

Les termes qu'il faut pouvoir définir en une phrase.

### Java / Web

| Terme | Définition courte |
|-------|-------------------|
| **Servlet** | classe Java capable de répondre à une requête HTTP, exécutée par un conteneur. |
| **Conteneur de servlets** | serveur (Tomcat) qui décode HTTP, gère les threads, le cycle de vie et les sessions. |
| **WAR** | archive `.zip` structurée contenant une application web (`WEB-INF/classes`, `WEB-INF/lib`). |
| **Contexte** | préfixe d'URL sous lequel une application est déployée ; vient du nom du `.war`. |
| **ClassLoader** | composant qui charge les classes ; chaque `.war` a le sien, isolé des autres. |
| **`WEB-INF`** | dossier du `.war` jamais servi au navigateur — d'où les vues qui y sont placées. |
| **`javax` / `jakarta`** | ancien et nouveau nom des paquets Java EE ; Tomcat 9 = `javax`, Tomcat 10+ = `jakarta`. |
| **Filtre (`Filter`)** | intercepteur exécuté avant/après une servlet (ici : forcer l'UTF-8). |
| **Session HTTP** | espace de stockage côté serveur associé à un visiteur via le cookie `JSESSIONID`. |
| **Forward** | transfert interne au serveur : l'URL du navigateur ne change pas. |
| **Redirect (302)** | le serveur demande au navigateur de refaire une requête : l'URL change. |
| **Idempotent** | opération que l'on peut rejouer sans changer le résultat (`GET`, `PUT`, `DELETE`). |

### Maven

| Terme | Définition courte |
|-------|-------------------|
| **POM** | `pom.xml`, le fichier qui décrit le projet, ses dépendances et sa construction. |
| **GAV** | `groupId` + `artifactId` + `version` : l'identité unique d'une bibliothèque. |
| **Dépôt local** | `~/.m2/repository`, le cache des `.jar` téléchargés. |
| **Phase** | étape du cycle de vie (`compile`, `test`, `package`, `install`). |
| **Scope** | portée d'une dépendance : `compile`, `provided`, `runtime`, `test`. |
| **Transitivité** | fait qu'une dépendance amène automatiquement les siennes. |
| **Exclusion** | mécanisme pour écarter une dépendance transitive indésirable. |
| **`finalName`** | nom du fichier produit — et donc le contexte de déploiement. |

### Spring

| Terme | Définition courte |
|-------|-------------------|
| **IoC** | *Inversion of Control* : le conteneur crée les objets, pas notre code. |
| **DI** | *Dependency Injection* : mise en œuvre de l'IoC, ici par constructeur. |
| **Bean** | objet créé et géré par le conteneur Spring. |
| **`ApplicationContext`** | le conteneur lui-même. |
| **`@ComponentScan`** | indique à Spring quels paquets scanner à la recherche de beans. |
| **Stéréotype** | `@Component`, `@Service`, `@Repository`, `@Controller`. |
| **Singleton (scope)** | portée par défaut d'un bean : une seule instance partagée. |
| **`DispatcherServlet`** | la servlet unique de Spring MVC (*front controller*). |
| **`HandlerMapping`** | associe une URL à une méthode de contrôleur. |
| **`ViewResolver`** | traduit un nom logique de vue en fichier réellement rendu. |
| **`Model`** | dictionnaire clé/valeur transmis du contrôleur à la vue. |
| **Attribut flash** | donnée qui survit à une redirection puis disparaît. |
| **`@ExceptionHandler`** | méthode qui traite les exceptions levées par un contrôleur. |

### Persistance

| Terme | Définition courte |
|-------|-------------------|
| **ORM** | *Object-Relational Mapping* : traduction automatique objets ⇄ lignes. |
| **JPA** | la spécification standard (`javax.persistence`). |
| **Hibernate** | une implémentation de JPA — celle utilisée ici. |
| **JDBC** | l'API Java standard pour envoyer du SQL à une base. |
| **Pilote (driver)** | implémentation JDBC propre à un SGBD (`mysql-connector-java`). |
| **`SessionFactory`** | fabrique de sessions, coûteuse, construite une seule fois. |
| **`Session`** | unité de travail Hibernate ; **non thread-safe**. |
| **Entité** | classe annotée `@Entity`, mappée sur une table. |
| **Transient / Persistent / Detached** | les trois états d'une entité vis-à-vis de la session. |
| **Cache de 1er niveau** | la `Session` elle-même : elle mémorise les objets déjà chargés. |
| **Dirty checking** | Hibernate détecte seul les modifications d'un objet géré et émet l'`UPDATE`. |
| **HQL / JPQL** | langage de requête portant sur les **classes**, pas sur les tables. |
| **API Criteria** | construction d'une requête en Java, vérifiée par le compilateur. |
| **Dialecte** | classe qui adapte le SQL généré au SGBD cible. |
| **`hbm2ddl.auto`** | option qui laisse Hibernate créer/mettre à jour le schéma. |
| **Transaction / ACID** | atomicité, cohérence, isolation, durabilité. |
| **Injection SQL** | faille où une saisie devient du code SQL ; évitée par les paramètres nommés. |

### Architecture

| Terme | Définition courte |
|-------|-------------------|
| **DTO** | objet de transport, exposé à la vue ou à l'API. |
| **Entité** | objet de persistance, jamais exposé hors de sa couche. |
| **Mapper** | traducteur Entity ⇄ DTO. |
| **DAO / Repository** | couche d'accès aux données. |
| **Service** | couche des règles de gestion. |
| **Couplage faible** | dépendre d'interfaces plutôt que d'implémentations. |
| **XSS** | injection de HTML/JS dans une page ; évitée par l'échappement à l'affichage. |
| **PRG** | *POST-Redirect-GET*, pour éviter la double soumission. |

### Tiles, REST et SOAP

| Terme | Définition courte |
|-------|-------------------|
| **Composite View** | patron qui décrit une page comme un assemblage de régions (Tiles). |
| **Définition Tiles** | entrée de `tiles.xml` qui dit ce qui remplit chaque région d'une page. |
| **REST** | style d'architecture : des ressources identifiées par URL, manipulées par les verbes HTTP. |
| **JAX-RS** | la spécification Java des services REST (`javax.ws.rs`). |
| **RESTEasy** | l'implémentation de JAX-RS utilisée ici. |
| **Jackson** | la bibliothèque qui convertit objets Java ⇄ JSON. |
| **`ExceptionMapper`** | classe JAX-RS qui traduit une exception en réponse HTTP. |
| **Idempotence** | propriété d'une opération que l'on peut rejouer sans changer l'état. |
| **SOAP** | protocole d'échange de messages XML encadrés par une enveloppe. |
| **WSDL** | le contrat XML d'un service SOAP, exploitable par un outil. |
| **SOAP Fault** | la façon normalisée de signaler une erreur en SOAP. |
| **JAX-WS** | la spécification Java des services SOAP. |
| **Metro / JAX-WS RI** | son implémentation (`jaxws-rt`). |
| **JAXB** | la traduction objets Java ⇄ XML (`@XmlRootElement`). |
| **SEI** | *Service Endpoint Interface* : l'interface annotée qui définit le contrat SOAP. |
| **Reactor** | le calcul par Maven de l'ordre de construction des modules. |
| **`dependencyManagement`** | bloc du POM parent qui fixe les versions sans déclarer de dépendance. |


---

## 14. Savoir l'expliquer à l'oral

### Le pitch en deux minutes

> « C'est la reprise du projet springmvc-jsp du cours, avec l'ajout demandé : une vraie persistance en base pour les trois modules de la couche présentation. C'est un projet Maven multi-modules à six modules : common porte le DTO, repository la persistance Hibernate sur MySQL, metier les règles de gestion, et par-dessus trois livrables web — une IHM en JSP/JSTL assemblée par Apache Tiles, une API REST en JAX-RS qui répond en JSON, et un service SOAP en JAX-WS décrit par un WSDL. Le point important est que les trois partagent la même couche métier et la même base : une règle de gestion écrite une fois s'applique aux trois canaux et ne peut pas être contournée. L'entité imposée par le sujet, ressource avec un identifiant String, m'a obligé à gérer moi-même la génération et l'unicité de la clé, puisqu'un identifiant chaîne interdit l'auto-incrément. »

### Les questions qui reviennent

<details>
<summary><b>Pourquoi Tomcat 9 et pas Tomcat 10 ?</b></summary>

Parce que Spring 5, Hibernate 5 et l'API Servlet utilisée ici sont dans les
paquets `javax.*`. À partir de Jakarta EE 9, ces paquets ont été renommés
`jakarta.*` — Tomcat 10 ne trouverait plus `javax.servlet.http.HttpServlet`.
L'application se déploierait sans erreur, mais aucune URL ne répondrait.
</details>

<details>
<summary><b>Pourquoi <code>javax.servlet-api</code> est en scope <code>provided</code> ?</b></summary>

Parce que c'est une API composée uniquement d'interfaces, dont l'implémentation
est **fournie par Tomcat**. L'embarquer dans `WEB-INF/lib` mettrait deux copies
des mêmes interfaces dans la JVM, chargées par deux ClassLoaders différents,
d'où des `ClassCastException` incompréhensibles.
</details>

<details>
<summary><b>Pourquoi le pilote MySQL est en scope <code>runtime</code> ?</b></summary>

Parce qu'aucune ligne de notre code ne nomme une classe du pilote : c'est
Hibernate qui le charge dynamiquement à partir de la chaîne
`com.mysql.cj.jdbc.Driver` lue dans `database.properties`. Il n'est donc pas
nécessaire à la compilation, seulement à l'exécution.
</details>

<details>
<summary><b>Qu'est-ce que l'injection de dépendances, concrètement ?</b></summary>

Au lieu qu'une classe fasse `new` sur ses collaborateurs, elle les **déclare**
dans son constructeur et c'est le conteneur Spring qui les lui fournit. Trois
bénéfices : la classe dépend d'une *interface* et non d'une implémentation, elle
devient testable sans base de données, et la configuration ne remonte pas dans
le code métier.
</details>

<details>
<summary><b>Différence entre <code>@Service</code>, <code>@Repository</code> et <code>@Component</code> ?</b></summary>

Techniquement, `@Service` et `@Repository` **sont** des `@Component` : la
différence est sémantique et documente la couche. `@Repository` est en plus
éligible à la traduction automatique des exceptions de persistance, et
`@Controller` change réellement le comportement puisque Spring MVC va scruter
ses méthodes annotées `@GetMapping` / `@PostMapping`.
</details>

<details>
<summary><b>Pourquoi injecter par constructeur plutôt que sur l'attribut ?</b></summary>

La dépendance devient obligatoire (impossible d'instancier la classe sans elle),
l'attribut peut être `final` donc immuable, la classe reste instanciable dans un
test sans Spring, et les dépendances circulaires sont détectées au démarrage
plutôt qu'à l'exécution.
</details>

<details>
<summary><b>Pourquoi les services ne doivent-ils pas avoir d'état ?</b></summary>

Parce qu'un bean Spring est un **singleton** par défaut : une seule instance sert
toutes les requêtes de tous les utilisateurs, et Tomcat les traite en parallèle
sur plusieurs threads. Un attribut modifiable serait partagé entre utilisateurs.
D'où des attributs uniquement `final`, initialisés au constructeur.
</details>

<details>
<summary><b>Qu'est-ce que le patron Front Controller ?</b></summary>

Faire passer toutes les requêtes par une servlet unique qui **délègue**, au lieu
d'écrire une servlet par page. C'est la `DispatcherServlet` : elle demande au
`HandlerMapping` quelle méthode traite l'URL, laisse le `HandlerAdapter`
convertir les paramètres HTTP en arguments Java, appelle notre contrôleur, puis
confie le nom de vue retourné au `ViewResolver`.
</details>

<details>
<summary><b>Comment l'application démarre-t-elle sans <code>web.xml</code> ?</b></summary>

Depuis Servlet 3.0, le conteneur scanne les `.jar` de `WEB-INF/lib` à la
recherche d'implémentations de `ServletContainerInitializer`. Spring en fournit
une qui cherche à son tour les classes implémentant `WebApplicationInitializer` —
dont hérite `MyServletInitializer`. Tomcat l'appelle donc automatiquement et
c'est elle qui enregistre la `DispatcherServlet`.
</details>

<details>
<summary><b>Pourquoi les vues sont-elles sous <code>WEB-INF/</code> ?</b></summary>

Parce que la spécification Servlet interdit au conteneur de servir directement
le contenu de `WEB-INF` au navigateur. Impossible donc d'appeler la vue à la
main et de court-circuiter le contrôleur : la page s'afficherait sans données.
</details>

<details>
<summary><b>Pourquoi faut-il déclarer un <code>ResourceHandler</code> pour le CSS ?</b></summary>

Parce que la `DispatcherServlet` est mappée sur `/` : elle intercepte donc aussi
la requête vers `style.css` et cherche un contrôleur pour cette URL. Sans le
handler, c'est un 404 et une page sans style.
</details>

<details>
<summary><b>Qu'est-ce qu'un ORM et pourquoi en utiliser un ?</b></summary>

Un ORM traduit automatiquement des objets Java en lignes SQL et inversement, pour
combler l'écart entre le modèle objet (références, héritage) et le modèle
relationnel (lignes, clés étrangères). Il évite d'écrire à la main le JDBC
répétitif : ouverture de connexion, `PreparedStatement`, parcours de `ResultSet`,
fermeture des ressources.
</details>

<details>
<summary><b>JPA ou Hibernate ?</b></summary>

JPA est la **spécification** (les annotations `@Entity`, `@Id`, `@Column` du
paquet `javax.persistence`) ; Hibernate en est une **implémentation**. Les
annotations de l'entité sont donc portables ; `SessionFactory`, `Session` et le
HQL, eux, sont spécifiques à Hibernate — raison pour laquelle ils restent
confinés dans la seule couche de persistance.
</details>

<details>
<summary><b>Pourquoi <code>SessionFactory</code> en singleton et <code>Session</code> par opération ?</b></summary>

La `SessionFactory` est très coûteuse : elle analyse toutes les entités et ouvre
un pool de connexions. On la construit une fois pour toute l'application. La
`Session`, elle, est légère mais **non thread-safe** : la partager entre
utilisateurs provoquerait des mélanges de données. On en ouvre donc une par
opération, refermée par le `try-with-resources`.
</details>

<details>
<summary><b>Que fait <code>hbm2ddl.auto=update</code> ?</b></summary>

Hibernate compare le schéma de la base aux entités annotées et crée la table ou
ajoute les colonnes manquantes au démarrage. Pratique en développement. Il ne
supprime ni ne modifie jamais une colonne existante — et il ne faut surtout pas
lui préférer `create`, qui vide la base à chaque démarrage.
</details>

<details>
<summary><b>Comment le projet se protège-t-il de l'injection SQL ?</b></summary>

En n'écrivant jamais de requête par concaténation. Les requêtes HQL utilisent des
**paramètres nommés** (`:motCle`), transmis séparément au pilote JDBC via un
`PreparedStatement` ; les lectures simples passent par l'**API Criteria**, qui
construit la requête objet par objet. Une saisie ne peut donc jamais devenir du
code.
</details>

<details>
<summary><b>Et de l'injection XSS ?</b></summary>

En affichant systématiquement les valeurs avec `<c:out value="${…}"/>` plutôt
qu'avec `${…}` seul. `<c:out>` **échappe le HTML** : un nom contenant
`<script>alert(1)</script>` s'affiche en texte au lieu de s'exécuter.
</details>

<details>
<summary><b>À quoi sert le motif POST-Redirect-GET ?</b></summary>

Sans lui, appuyer sur F5 après l'enregistrement d'un formulaire re-soumettrait la
requête `POST` et créerait un doublon. En répondant par une redirection 302, la
dernière requête connue du navigateur devient un `GET` inoffensif. Le message de
confirmation survit à la redirection grâce aux **attributs flash**, que Spring
stocke une fois en session, expose à la vue suivante, puis supprime.
</details>

<details>
<summary><b>Pourquoi séparer Entité et DTO ?</b></summary>

L'entité est liée à Hibernate (proxies, chargement paresseux) : la sérialiser
directement provoque des erreurs difficiles à diagnostiquer. Elle expose aussi le
schéma exact de la base à l'extérieur — renommer une colonne casserait alors la
vue ou l'API. Le DTO permet de choisir précisément ce que l'on publie.
</details>

<details>
<summary><b>Pourquoi deux dépendances de logs (SLF4J + Logback) ?</b></summary>

`slf4j-api` est la **façade** — les interfaces que le code appelle. `logback-classic`
est l'**implémentation** — celle qui écrit réellement. Le code ne dépend que de
la façade, donc changer de moteur de logs ne demande de modifier aucune ligne de
code. C'est le même principe que JPA/Hibernate ou Servlet/Tomcat.
</details>

<details>
<summary><b>Quel est le point central de cet examen ?</b></summary>

Faire en sorte que **les trois modules de présentation** — l'IHM web, l'API REST
et le service SOAP — écrivent dans **la même base**, à travers **la même couche
métier**. Concrètement : `database.properties` et `HibernateUtil` vivent dans le
module `repository`, dont le `.jar` est embarqué dans les trois `.war` ; et les
trois contrôleurs appellent la même interface `IRessourceService`. Créer une
ressource par SOAP la rend immédiatement visible dans l'IHM et dans l'API, sans
aucune synchronisation à écrire.
</details>

<details>
<summary><b>Pourquoi découper en six modules Maven plutôt qu'un seul projet ?</b></summary>

Pour rendre la règle de dépendance **vérifiable par le compilateur**. Le module
`repository` ne compile pas contre `ihm` : il lui est donc physiquement
impossible d'appeler du code web depuis la persistance. Dans un projet
mono-module, seule la discipline l'en empêcherait. S'y ajoutent deux bénéfices :
`metier.jar` est produit une seule fois et réutilisé par les trois `.war`, et les
trois livrables se redéploient indépendamment.
</details>

<details>
<summary><b>Les modules <code>api</code> et <code>webservices</code> ne sont pas des applications Spring. Comment obtiennent-ils le service métier ?</b></summary>

Leurs classes sont instanciées par leur propre runtime — RESTEasy pour JAX-RS,
Metro pour JAX-WS — qui ignore tout de Spring. Elles vont donc **chercher** le
bean dans un contexte Spring autonome, `MetierContext`, qui construit un
`AnnotationConfigApplicationContext` une seule fois et le partage. Le module
`ihm`, lui, a une `DispatcherServlet` : Spring y injecte directement.
</details>

<details>
<summary><b>Le sujet impose un identifiant <code>String</code>. Quelle conséquence ?</b></summary>

Il n'y a pas d'`AUTO_INCREMENT` possible, donc pas de `@GeneratedValue` sur
l'entité : c'est un identifiant **assigné**. Hibernate ne peut alors plus deviner
seul si un objet est neuf ou déjà en base — avec un `Long` auto-incrémenté, il
lui suffisait de regarder si l'id était `null`. C'est donc la couche métier qui
tranche, en testant l'existence de l'identifiant, et qui en garantit l'unicité,
la normalisation et la génération quand il est absent.
</details>

<details>
<summary><b>Comment une même exception métier produit-elle trois réponses différentes ?</b></summary>

Le service lève une exception Java neutre (`EntityNotFoundException`), sans
jamais savoir ce qu'est un code HTTP. Chaque module de présentation la traduit
ensuite dans son propre langage : un `@ExceptionHandler` affiche une page
d'erreur dans l'IHM, un `ExceptionMapper` JAX-RS renvoie un `404` avec un corps
JSON dans l'API, et JAX-WS la transforme en `SOAP Fault`. C'est ce qui permet à
la couche métier de rester indépendante du protocole.
</details>

<details>
<summary><b>REST ou SOAP : lequel choisiriez-vous, et pourquoi ?</b></summary>

REST pour une application web ou mobile : plus léger, plus simple à consommer,
codes HTTP explicites. SOAP quand un contrat formel est exigé — interopérabilité
entre systèmes d'entreprise, génération automatique de clients depuis le WSDL,
en-têtes de sécurité normalisés. Ce projet expose les deux précisément pour
montrer que le choix se fait **au niveau de la présentation**, sans toucher au
métier.
</details>

<details>
<summary><b>Vous avez dû exclure des dépendances. Pourquoi ?</b></summary>

Dans le module `webservices`, Hibernate apporte le moteur JAXB
`org.glassfish.jaxb:jaxb-runtime` 2.3.1 et JAX-WS apporte
`com.sun.xml.bind:jaxb-impl` 2.3.5. Ce sont deux packagings du **même** moteur :
les garder tous les deux met les mêmes classes `com.sun.xml.bind.*` en double
dans `WEB-INF/lib`, en deux versions. Le chargeur de classes peut alors mélanger
des méthodes des deux, avec un `NoSuchMethodError` au moment de sérialiser une
réponse SOAP — très loin de la cause. `mvn dependency:tree` permet de le voir, et
une exclusion Maven de le régler.
</details>


<details>
<summary><b>Si vous deviez améliorer ce projet, par quoi commenceriez-vous ?</b></summary>

Trois pistes, dans cet ordre :

1. **Les transactions au niveau du service** (`@Transactional` + un
   `PlatformTransactionManager`) plutôt qu'une transaction par appel DAO : une
   règle métier qui enchaîne deux écritures serait alors atomique.
2. **Des tests automatisés** — tests unitaires du service avec un faux DAO, tests
   d'intégration du DAO sur une base H2 en mémoire. Le socle est prêt
   (`junit-jupiter` et `spring-test` sont déjà déclarés) et l'injection par
   constructeur rend les classes directement testables.
3. **Un pool de connexions dédié** (HikariCP) et l'externalisation du mot de
   passe hors du `.war` (variable d'environnement ou `DataSource` JNDI déclarée
   dans Tomcat).
</details>

---

<div align="center">

**Groupe ISI** — Examen JEE
Spring MVC 5 · JSP · JSTL · Apache Tiles 3 · JAX-RS (RESTEasy) · JAX-WS (Metro)
Hibernate 5 · MySQL 8 · Tomcat 9 · Maven multi-modules

</div>
