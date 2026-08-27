package com.groupeisi.metier.service;

import com.groupeisi.common.dto.Ressource;

import java.util.List;
import java.util.Map;

/**
 * Contrat de la couche metier : le point d entree UNIQUE des trois modules de
 * presentation.
 *
 * <p>ihm, api et webservices appellent exactement les memes methodes. Une regle
 * de gestion ecrite ici (identifiant unique, nom obligatoire, generation
 * automatique du code) s applique donc automatiquement aux trois canaux : il
 * est impossible de contourner une regle en passant par le service SOAP plutot
 * que par le formulaire web.</p>
 *
 * <p>Toutes les signatures manipulent des {@link Ressource} (DTO) et jamais des
 * entites JPA.</p>
 */
public interface IRessourceService {

    /** Cree une nouvelle ressource. Genere son identifiant s il est absent. */
    Ressource save(Ressource ressource);

    /** Met a jour une ressource existante. L identifiant ne change jamais. */
    Ressource update(String id, Ressource ressource);

    /** Lit une ressource ; leve EntityNotFoundException si elle n existe pas. */
    Ressource get(String id);

    /** Toutes les ressources, triees par nom. */
    List<Ressource> getAll();

    /** Recherche sur identifiant / nom / nature. Mot cle vide = liste complete. */
    List<Ressource> rechercher(String motCle);

    /** Filtre par categorie. */
    List<Ressource> findByNature(String nature);

    /** Filtre par disponibilite. */
    List<Ressource> findByEtat(boolean etat);

    /** Supprime une ressource ; leve EntityNotFoundException si elle n existe pas. */
    void delete(String id);

    /** Bascule disponible / indisponible et retourne la ressource mise a jour. */
    Ressource changerEtat(String id);

    /** Indicateurs du tableau de bord (total, disponibles, indisponibles, natures). */
    Map<String, Object> statistiques();

    /** Natures reellement presentes en base, pour alimenter les filtres. */
    List<String> naturesUtilisees();
}
