package com.groupeisi.repository.dao;

import com.groupeisi.repository.entity.RessourceEntity;

import java.util.List;

/**
 * Contrat de persistance specifique aux ressources.
 *
 * <p>Il herite du CRUD generique {@link Repository} et n ajoute que ce qui est
 * propre au metier : la recherche plein texte, les filtres par nature et par
 * etat, et les comptages utilises par le tableau de bord.</p>
 */
public interface IRessourceRepository extends Repository<RessourceEntity, String> {

    /** Recherche sur l identifiant, le nom ou la nature (insensible a la casse). */
    List<RessourceEntity> rechercher(String motCle);

    /** Toutes les ressources d une nature donnee. */
    List<RessourceEntity> findByNature(String nature);

    /** Toutes les ressources disponibles (true) ou indisponibles (false). */
    List<RessourceEntity> findByEtat(boolean etat);

    /** Nombre de ressources disponibles / indisponibles, compte par la base. */
    long countByEtat(boolean etat);

    /** Liste des natures distinctes reellement presentes en base. */
    List<String> naturesDistinctes();
}
