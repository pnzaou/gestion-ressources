package com.groupeisi.repository.dao.impl;

import com.groupeisi.repository.config.HibernateUtil;
import com.groupeisi.repository.dao.IRessourceRepository;
import com.groupeisi.repository.dao.RepositoryImpl;
import com.groupeisi.repository.entity.RessourceEntity;
import com.groupeisi.repository.exception.DataAccessException;
import org.hibernate.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * DAO concret des ressources : Hibernate + HQL.
 *
 * <p>L annotation {@code @Repository} de Spring fait deux choses :</p>
 * <ol>
 *   <li>elle declare la classe comme bean, detectable par le
 *       {@code @ComponentScan} des modules de presentation ;</li>
 *   <li>elle marque semantiquement la classe comme appartenant a la couche
 *       de persistance (utile aux outils et a la lecture du code).</li>
 * </ol>
 *
 * <p>C est ici que se trouve la difference majeure avec le projet
 * {@code springmvc-jsp} d origine : l implementation ne fabrique plus des objets
 * en memoire, elle dialogue reellement avec MySQL.</p>
 */
@Repository
public class RessourceRepositoryImpl extends RepositoryImpl<RessourceEntity, String>
        implements IRessourceRepository {

    private static final Logger LOG = LoggerFactory.getLogger(RessourceRepositoryImpl.class);

    public RessourceRepositoryImpl() {
        // On transmet la classe reelle au socle generique (contournement du type erasure).
        super(RessourceEntity.class);
    }

    /**
     * Recherche plein texte sur trois colonnes a la fois.
     *
     * <p><b>Securite.</b> Le parametre nomme {@code :motCle} n est pas une
     * coquetterie. Ecrire {@code "... LIKE '%" + motCle + "%'"} ouvrirait la
     * porte a l injection SQL : un utilisateur saisissant {@code ' OR '1'='1}
     * recupererait toute la table. Avec un parametre nomme, la valeur est
     * transmise separement au pilote JDBC et ne peut jamais etre interpretee
     * comme du code.</p>
     *
     * <p>Noter que le HQL manipule des noms de CLASSES et d ATTRIBUTS Java
     * ({@code RessourceEntity}, {@code r.nom}) et non des noms de tables et de
     * colonnes SQL.</p>
     */
    @Override
    public List<RessourceEntity> rechercher(String motCle) {
        if (motCle == null || motCle.trim().isEmpty()) {
            return findAll();
        }
        String hql = "FROM RessourceEntity r "
                + "WHERE lower(r.id)     LIKE :motCle "
                + "   OR lower(r.nom)    LIKE :motCle "
                + "   OR lower(r.nature) LIKE :motCle "
                + "ORDER BY r.nom ASC";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, RessourceEntity.class)
                    .setParameter("motCle", "%" + motCle.trim().toLowerCase() + "%")
                    .getResultList();
        } catch (Exception e) {
            LOG.error("Echec de la recherche sur le mot cle {}", motCle, e);
            throw new DataAccessException("Echec de la recherche", e);
        }
    }

    @Override
    public List<RessourceEntity> findByNature(String nature) {
        String hql = "FROM RessourceEntity r WHERE r.nature = :nature ORDER BY r.nom ASC";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, RessourceEntity.class)
                    .setParameter("nature", nature)
                    .getResultList();
        } catch (Exception e) {
            LOG.error("Echec du filtre par nature {}", nature, e);
            throw new DataAccessException("Echec du filtre par nature", e);
        }
    }

    @Override
    public List<RessourceEntity> findByEtat(boolean etat) {
        String hql = "FROM RessourceEntity r WHERE r.etat = :etat ORDER BY r.nom ASC";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, RessourceEntity.class)
                    .setParameter("etat", etat)
                    .getResultList();
        } catch (Exception e) {
            LOG.error("Echec du filtre par etat {}", etat, e);
            throw new DataAccessException("Echec du filtre par etat", e);
        }
    }

    /**
     * Comptage delegue a la base.
     *
     * <p>On aurait pu charger toutes les lignes puis compter en Java ; c est ce
     * que fait souvent un debutant. Ici la base ne renvoie qu un seul entier :
     * le reseau et la memoire du serveur d application sont preserves.</p>
     */
    @Override
    public long countByEtat(boolean etat) {
        String hql = "SELECT count(r) FROM RessourceEntity r WHERE r.etat = :etat";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, Long.class)
                    .setParameter("etat", etat)
                    .getSingleResult();
        } catch (Exception e) {
            LOG.error("Echec du comptage par etat {}", etat, e);
            throw new DataAccessException("Echec du comptage par etat", e);
        }
    }

    @Override
    public List<String> naturesDistinctes() {
        String hql = "SELECT DISTINCT r.nature FROM RessourceEntity r "
                + "WHERE r.nature IS NOT NULL AND r.nature <> '' ORDER BY r.nature ASC";
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, String.class).getResultList();
        } catch (Exception e) {
            LOG.error("Echec de la lecture des natures distinctes", e);
            throw new DataAccessException("Echec de la lecture des natures", e);
        }
    }
}
