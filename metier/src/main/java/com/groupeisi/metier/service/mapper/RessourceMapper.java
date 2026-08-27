package com.groupeisi.metier.service.mapper;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.repository.entity.RessourceEntity;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Traducteur entre l entite de persistance et le DTO de presentation.
 *
 * <p><b>Pourquoi ne pas exposer directement l entite ?</b></p>
 * <ul>
 *   <li>l entite est liee a Hibernate (proxies, chargement paresseux) ; la
 *       serialiser en JSON ou en XML provoque des erreurs difficiles a
 *       diagnostiquer ;</li>
 *   <li>elle expose le schema exact de la base a l exterieur : renommer une
 *       colonne casserait alors l API publique ;</li>
 *   <li>le DTO permet de choisir precisement ce que l on publie.</li>
 * </ul>
 *
 * <p>C est une <b>interface a methodes statiques</b> (comme dans le projet
 * d origine) : elle n a pas d etat, on ne l instancie donc jamais.</p>
 */
public interface RessourceMapper {

    /** DTO -> Entite (sens ecriture : ce que la couche web envoie vers la base). */
    static RessourceEntity toEntity(Ressource ressource) {
        if (ressource == null) {
            return null;
        }
        return new RessourceEntity(
                ressource.getId(),
                ressource.getNom(),
                ressource.getNature(),
                ressource.isEtat());
    }

    /** Entite -> DTO (sens lecture : ce que la base renvoie vers la couche web). */
    static Ressource toDto(RessourceEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Ressource(
                entity.getId(),
                entity.getNom(),
                entity.getNature(),
                entity.isEtat());
    }

    /** Conversion d une liste entiere, avec l API Stream. */
    static List<Ressource> toDtoList(List<RessourceEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
                .map(RessourceMapper::toDto)
                .collect(Collectors.toList());
    }
}
