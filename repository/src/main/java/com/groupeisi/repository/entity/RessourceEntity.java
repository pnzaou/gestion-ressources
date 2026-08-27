package com.groupeisi.repository.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/**
 * Entite JPA mappee sur la table {@code ressource}.
 *
 * <p>Elle correspond exactement au sujet d examen :
 * {@code ressources(id String, nom String, nature String, etat booleen)}.</p>
 *
 * <p>Point important : l identifiant est une CHAINE fournie par l application
 * (identifiant dit "assigne"), il n y a donc PAS de {@code @GeneratedValue}.
 * Hibernate ne peut pas deviner si un objet portant un id assigne est neuf ou
 * deja present en base : c est la couche metier qui tranche en verifiant
 * l existence de l id avant d appeler {@code save()} ou {@code update()}.</p>
 */
@Entity
@Table(name = "ressource")
public class RessourceEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Cle primaire : VARCHAR(40) NOT NULL. */
    @Id
    @Column(name = "id", nullable = false, length = 40)
    private String id;

    /** Libelle de la ressource : VARCHAR(120) NOT NULL. */
    @Column(name = "nom", nullable = false, length = 120)
    private String nom;

    /** Categorie de la ressource : VARCHAR(60). */
    @Column(name = "nature", length = 60)
    private String nature;

    /**
     * Disponibilite : BIT(1) / TINYINT(1) NOT NULL.
     * On utilise le type primitif {@code boolean} et non {@code Boolean} :
     * une ressource est forcement disponible OU indisponible, jamais "inconnue".
     */
    @Column(name = "etat", nullable = false)
    private boolean etat;

    /** Constructeur sans argument exige par la specification JPA. */
    public RessourceEntity() {
    }

    public RessourceEntity(String id, String nom, String nature, boolean etat) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RessourceEntity)) {
            return false;
        }
        return Objects.equals(id, ((RessourceEntity) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "RessourceEntity{id='" + id + "', nom='" + nom + "', nature='" + nature + "', etat=" + etat + '}';
    }
}
