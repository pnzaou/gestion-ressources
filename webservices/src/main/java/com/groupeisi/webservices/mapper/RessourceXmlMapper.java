package com.groupeisi.webservices.mapper;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.webservices.dto.RessourceXml;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Traducteur entre le DTO commun et le DTO XML publie dans le WSDL.
 *
 * <p>C est le pendant, cote SOAP, de
 * {@code com.groupeisi.metier.service.mapper.RessourceMapper} qui traduit
 * lui entre l entite JPA et le DTO commun. On a donc trois representations de
 * la meme donnee, chacune adaptee a sa couche :</p>
 *
 * <pre>
 *   RessourceEntity   (persistance : annotations JPA)
 *        |
 *   Ressource         (echange interne : Java pur)
 *        |
 *   RessourceXml      (contrat SOAP : annotations JAXB)
 * </pre>
 */
public interface RessourceXmlMapper {

    static RessourceXml toXml(Ressource ressource) {
        if (ressource == null) {
            return null;
        }
        return new RessourceXml(
                ressource.getId(),
                ressource.getNom(),
                ressource.getNature(),
                ressource.isEtat());
    }

    static Ressource toDto(RessourceXml ressourceXml) {
        if (ressourceXml == null) {
            return null;
        }
        return new Ressource(
                ressourceXml.getId(),
                ressourceXml.getNom(),
                ressourceXml.getNature(),
                ressourceXml.isEtat());
    }

    static List<RessourceXml> toXmlList(List<Ressource> ressources) {
        if (ressources == null || ressources.isEmpty()) {
            return Collections.emptyList();
        }
        return ressources.stream()
                .map(RessourceXmlMapper::toXml)
                .collect(Collectors.toList());
    }
}
