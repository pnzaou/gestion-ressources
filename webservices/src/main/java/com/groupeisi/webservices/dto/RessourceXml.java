package com.groupeisi.webservices.dto;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;
import java.io.Serializable;

/**
 * Representation XML d une ressource, publiee dans le WSDL.
 *
 * <p><b>Pourquoi un DTO de plus, alors que {@code common.dto.Ressource} existe
 * deja ?</b> Parce que le contrat SOAP est un contrat PUBLIE : une fois le WSDL
 * diffuse, ses clients (souvent ecrits dans un autre langage) en dependent.
 * Si l on exposait directement le DTO commun, renommer un champ pour les
 * besoins de l ihm casserait tous ces clients. Cette classe isole donc le
 * contrat SOAP du reste de l application.</p>
 *
 * <p>{@code @XmlAccessorType(FIELD)} demande a JAXB de lire les ATTRIBUTS et non
 * les getters : les annotations se posent alors une seule fois, sur les champs.</p>
 */
@XmlRootElement(name = "ressource")
@XmlType(name = "ressource", propOrder = {"id", "nom", "nature", "etat"})
@XmlAccessorType(XmlAccessType.FIELD)
public class RessourceXml implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Identifiant. Non "required" : il peut etre absent lors d une creation. */
    @XmlElement(name = "id")
    private String id;

    @XmlElement(name = "nom", required = true)
    private String nom;

    @XmlElement(name = "nature", required = true)
    private String nature;

    /** true = disponible, false = indisponible. */
    @XmlElement(name = "etat", required = true)
    private boolean etat;

    public RessourceXml() {
    }

    public RessourceXml(String id, String nom, String nature, boolean etat) {
        this.id = id;
        this.nom = nom;
        this.nature = nature;
        this.etat = etat;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getNature() {
        return nature;
    }

    public void setNature(String nature) {
        this.nature = nature;
    }

    public boolean isEtat() {
        return etat;
    }

    public void setEtat(boolean etat) {
        this.etat = etat;
    }
}
