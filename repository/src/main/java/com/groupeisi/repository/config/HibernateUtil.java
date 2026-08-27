package com.groupeisi.repository.config;

import com.groupeisi.repository.entity.RessourceEntity;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * Fabrique unique (singleton) de la {@link SessionFactory} Hibernate.
 *
 * <p><b>Pourquoi un singleton ?</b> La SessionFactory est un objet lourd : elle
 * analyse toutes les entites, construit les metadonnees de mapping et ouvre un
 * pool de connexions JDBC. La reconstruire a chaque requete HTTP ecroulerait les
 * performances. On la construit donc une seule fois, puis chaque operation ouvre
 * a partir d elle une {@code Session} legere, aussitot refermee.</p>
 *
 * <p><b>Pourquoi {@code synchronized} ?</b> Sans lui, deux requetes HTTP
 * simultanees arrivant au tout premier demarrage pourraient construire deux
 * SessionFactory concurrentes, donc deux pools de connexions.</p>
 *
 * <p>Cette classe est le point d entree UNIQUE vers la base pour tout le
 * projet : les modules ihm, api et webservices n y accedent qu indirectement,
 * via la couche metier puis les DAO.</p>
 */
public final class HibernateUtil {

    private static final Logger LOG = LoggerFactory.getLogger(HibernateUtil.class);

    private static final String FICHIER_CONFIGURATION = "database.properties";

    private static SessionFactory sessionFactory;

    /** Classe utilitaire : on interdit l instanciation. */
    private HibernateUtil() {
    }

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            try {
                PropertiesReader reader = new PropertiesReader(FICHIER_CONFIGURATION);

                Properties settings = new Properties();
                settings.put(AvailableSettings.DRIVER, reader.getProperty("db.driver"));
                settings.put(AvailableSettings.URL, reader.getProperty("db.url"));
                settings.put(AvailableSettings.USER, reader.getProperty("db.username"));
                settings.put(AvailableSettings.PASS, reader.getProperty("db.password", ""));
                settings.put(AvailableSettings.DIALECT, reader.getProperty("db.dialect"));

                // hbm2ddl.auto = update : Hibernate cree ou complete la table au demarrage.
                // C est cette ligne qui nous dispense d executer le CREATE TABLE a la main.
                settings.put(AvailableSettings.HBM2DDL_AUTO,
                        reader.getProperty("hibernate.hbm2ddl.auto", "update"));
                settings.put(AvailableSettings.SHOW_SQL,
                        reader.getProperty("hibernate.show_sql", "true"));
                settings.put(AvailableSettings.FORMAT_SQL, "true");
                settings.put(AvailableSettings.POOL_SIZE,
                        reader.getProperty("hibernate.pool_size", "10"));

                Configuration configuration = new Configuration();
                configuration.setProperties(settings);

                // Chaque classe annotee @Entity doit etre declaree ici.
                // Ajouter une nouvelle entite au projet = ajouter une ligne.
                configuration.addAnnotatedClass(RessourceEntity.class);

                ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                        .applySettings(configuration.getProperties())
                        .build();

                sessionFactory = configuration.buildSessionFactory(serviceRegistry);
                LOG.info("SessionFactory Hibernate initialisee avec succes");

            } catch (Exception e) {
                LOG.error("Impossible d initialiser la SessionFactory Hibernate", e);
                throw new IllegalStateException("Echec d initialisation d Hibernate", e);
            }
        }
        return sessionFactory;
    }

    /** Ferme proprement le pool de connexions (appele a l arret de l application). */
    public static synchronized void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            sessionFactory = null;
            LOG.info("SessionFactory Hibernate fermee");
        }
    }
}
