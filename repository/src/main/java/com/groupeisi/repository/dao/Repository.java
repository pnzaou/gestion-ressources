package com.groupeisi.repository.dao;

import java.util.List;
import java.util.Optional;

/**
 * Contrat CRUD generique.
 *
 * <p>Deux parametres de type :</p>
 * <ul>
 *   <li>{@code T} : le type de l entite geree (ici {@code RessourceEntity}) ;</li>
 *   <li>{@code ID} : le type de sa cle primaire. Il est generique justement
 *       parce que le sujet impose un identifiant {@code String} et non le
 *       traditionnel {@code Long} auto-incremente.</li>
 * </ul>
 *
 * <p>Le fait de passer par une interface permet de changer completement
 * d implementation (Hibernate, JDBC pur, une liste en memoire pour les tests)
 * sans toucher une seule ligne de la couche metier.</p>
 *
 * <p>{@link Optional} est prefere a un retour {@code null} : le compilateur
 * force alors l appelant a traiter explicitement le cas "non trouve".</p>
 */
public interface Repository<T, ID> {

    /** Insere une nouvelle ligne et retourne l entite persistee. */
    T save(T entity);

    /** Met a jour une ligne existante et retourne l entite fusionnee. */
    T update(T entity);

    /** Supprime la ligne portant cet identifiant. Retourne false si elle n existait pas. */
    boolean delete(ID id);

    /** Recherche par cle primaire. */
    Optional<T> findById(ID id);

    /** Retourne toutes les lignes de la table. */
    List<T> findAll();

    /** Nombre total de lignes. */
    long count();

    /** Teste l existence d une ligne sans la charger entierement. */
    boolean existsById(ID id);
}
