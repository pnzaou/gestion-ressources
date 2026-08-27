package com.groupeisi.repository.dao;

import com.groupeisi.repository.config.HibernateUtil;
import com.groupeisi.repository.exception.DataAccessException;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Root;
import java.util.List;
import java.util.Optional;

/**
 * Implementation generique du CRUD avec Hibernate.
 *
 * <p>Ecrite une seule fois, elle sert de socle a tous les DAO du projet :
 * {@code RessourceRepositoryImpl} n a plus qu a ajouter ses requetes
 * specifiques (recherche, filtres, statistiques).</p>
 *
 * <p><b>Deux regles appliquees partout :</b></p>
 * <ol>
 *   <li><b>Une Session par operation</b>, ouverte et refermee par le
 *       {@code try-with-resources}. Conserver une Session dans un attribut
 *       d instance provoquerait des fuites de connexions et des melanges de
 *       donnees entre utilisateurs simultanes.</li>
 *   <li><b>{@code rollback()} systematique en cas d exception</b>, pour ne
 *       jamais laisser la base dans un etat incoherent (une ecriture a moitie
 *       faite).</li>
 * </ol>
 *
 * @param <T>  type d entite
 * @param <ID> type de la cle primaire
 */
public abstract class RepositoryImpl<T, ID> implements Repository<T, ID> {

    private static final Logger LOG = LoggerFactory.getLogger(RepositoryImpl.class);

    /**
     * Necessaire car le type generique T est efface a la compilation
     * (type erasure) : a l execution, la classe reelle doit etre fournie.
     */
    private final Class<T> entityClass;

    protected RepositoryImpl(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    /** Accessible aux sous-classes pour ecrire leurs propres requetes typees. */
    protected Class<T> getEntityClass() {
        return entityClass;
    }

    @Override
    public T save(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            // save() sur un identifiant assigne (String) declenche un INSERT.
            session.save(entity);
            transaction.commit();
            LOG.debug("Insertion reussie : {}", entity);
            return entity;
        } catch (Exception e) {
            rollback(transaction);
            LOG.error("Echec de l insertion de {}", entity, e);
            throw new DataAccessException("Echec de l enregistrement en base", e);
        }
    }

    @Override
    public T update(T entity) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            // merge() et non update() : merge fonctionne meme si une instance
            // portant le meme identifiant est deja attachee a la session.
            @SuppressWarnings("unchecked")
            T fusionnee = (T) session.merge(entity);
            transaction.commit();
            LOG.debug("Mise a jour reussie : {}", fusionnee);
            return fusionnee;
        } catch (Exception e) {
            rollback(transaction);
            LOG.error("Echec de la mise a jour de {}", entity, e);
            throw new DataAccessException("Echec de la mise a jour en base", e);
        }
    }

    @Override
    public boolean delete(ID id) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            T entity = session.get(entityClass, (java.io.Serializable) id);
            if (entity == null) {
                transaction.rollback();
                LOG.warn("Suppression demandee sur un identifiant inexistant : {}", id);
                return false;
            }
            session.delete(entity);
            transaction.commit();
            LOG.debug("Suppression reussie de l identifiant {}", id);
            return true;
        } catch (Exception e) {
            rollback(transaction);
            LOG.error("Echec de la suppression de l identifiant {}", id, e);
            throw new DataAccessException("Echec de la suppression en base", e);
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return Optional.ofNullable(session.get(entityClass, (java.io.Serializable) id));
        } catch (Exception e) {
            LOG.error("Echec de la lecture de l identifiant {}", id, e);
            throw new DataAccessException("Echec de la lecture en base", e);
        }
    }

    /**
     * Lecture de toutes les lignes via l API Criteria de JPA.
     *
     * <p>Avantage sur une requete ecrite en chaine de caracteres : elle est
     * construite objet par objet, donc verifiee par le compilateur et
     * structurellement immunisee contre l injection SQL.</p>
     */
    @Override
    public List<T> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<T> query = cb.createQuery(entityClass);
            Root<T> root = query.from(entityClass);
            query.select(root).orderBy(cb.asc(root.get("nom")));
            return session.createQuery(query).getResultList();
        } catch (Exception e) {
            LOG.error("Echec de la lecture de la liste complete", e);
            throw new DataAccessException("Echec de la lecture de la liste", e);
        }
    }

    @Override
    public long count() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Long> query = cb.createQuery(Long.class);
            query.select(cb.count(query.from(entityClass)));
            return session.createQuery(query).getSingleResult();
        } catch (Exception e) {
            LOG.error("Echec du comptage", e);
            throw new DataAccessException("Echec du comptage", e);
        }
    }

    @Override
    public boolean existsById(ID id) {
        if (id == null) {
            return false;
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Long> query = cb.createQuery(Long.class);
            Root<T> root = query.from(entityClass);
            // On compte au lieu de charger l objet : la base ne renvoie qu un entier.
            query.select(cb.count(root)).where(cb.equal(root.get("id"), id));
            return session.createQuery(query).getSingleResult() > 0;
        } catch (Exception e) {
            LOG.error("Echec du test d existence de l identifiant {}", id, e);
            throw new DataAccessException("Echec du test d existence", e);
        }
    }

    /** Annule la transaction si elle est encore active. */
    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            try {
                transaction.rollback();
            } catch (Exception rollbackError) {
                LOG.error("Echec du rollback", rollbackError);
            }
        }
    }
}
