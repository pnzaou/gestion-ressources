package com.groupeisi.webservices.dto;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;
import java.io.Serializable;

/**
 * Enveloppe de reponse pour les operations qui renvoient UNE ressource.
 *
 * <p>Pourquoi ne pas renvoyer directement un {@link RessourceXml} ? Parce
 * qu une enveloppe reste extensible : on peut y ajouter demain un champ
 * "message" ou "horodatage" sans modifier la structure de la ressource
 * elle meme, donc sans casser les clients existants.</p>
 */
@XmlRootElement(name = "ressourceResponse")
@XmlType(name = "ressourceResponse", propOrder = {"ressource"})
@XmlAccessorType(XmlAccessType.FIELD)
public class RessourceXmlResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "ressource", required = true)
    private RessourceXml ressource;

    public RessourceXmlResponse() {
    }

    public RessourceXmlResponse(RessourceXml ressource) {
        this.ressource = ressource;
    }

    public RessourceXml getRessource() {
        return ressource;
    }

    public void setRessource(RessourceXml ressource) {
        this.ressource = ressource;
    }
}
