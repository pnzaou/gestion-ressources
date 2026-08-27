package com.groupeisi.common.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * DTO (Data Transfer Object) representant une ressource.
 *
 * <p>C est le SEUL objet qui circule entre la couche metier et les trois modules
 * de presentation (ihm, api, webservices). L entite JPA
 * {@code com.groupeisi.repository.entity.RessourceEntity}, elle, ne sort jamais
 * du module {@code repository} : ainsi une modification du schema de la base
 * n oblige pas a retoucher les controleurs ni les vues.</p>
 *
 * <p>Il implemente {@link Serializable} car il peut etre place en session HTTP
 * ou serialise par les couches JSON (Jackson) et XML (JAXB).</p>
 *
 * <p>Structure imposee par le sujet d examen :
 * {@code ressources(id String, nom String, nature String, etat booleen)}.</p>
 */
public class Ressource implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Identifiant fonctionnel de la ressource (cle primaire, ex. RES-4F2A19). */
    private String id;

    /** Libelle de la ressource (ex. Videoprojecteur Epson EB-X51). */
    private String nom;

    /** Categorie de la ressource (ex. Materiel informatique, Mobilier...). */
    private String nature;

    /** Etat de la ressource : true = disponible, false = indisponible. */
    private boolean etat;

    public Ressource() {
        // Constructeur vide OBLIGATOIRE : Spring (data binding des formulaires),
        // Jackson (JSON) et JAXB (XML) instancient l objet par reflexion.
    }

    public Ressource(String id, String nom, String nature, boolean etat) {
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

    /**
     * Deux ressources sont identiques si elles portent le meme identifiant.
     * Utile des que le DTO est place dans un Set ou compare dans un test.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ressource)) {
            return false;
        }
        return Objects.equals(id, ((Ressource) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Ressource{id='" + id + "', nom='" + nom + "', nature='" + nature + "', etat=" + etat + '}';
    }
}
