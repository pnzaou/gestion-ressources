package com.groupeisi.repository.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Petit utilitaire de lecture d un fichier {@code .properties} du classpath.
 *
 * <p>Il evite d ecrire l URL, le login et le mot de passe de la base en dur
 * dans le code Java : changer de serveur MySQL ne demande alors qu une
 * modification de {@code database.properties}, sans recompilation.</p>
 *
 * <p>Le fichier vit dans {@code repository/src/main/resources}. Il se retrouve
 * donc a l interieur de {@code repository.jar}, lui meme embarque dans le
 * {@code WEB-INF/lib} des trois .war : les trois modules de presentation
 * partagent ainsi automatiquement la MEME configuration de base.</p>
 */
public class PropertiesReader {

    private final Properties properties;

    public PropertiesReader(String propertyFileName) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(propertyFileName)) {
            if (is == null) {
                throw new IOException("Fichier de configuration introuvable dans le classpath : " + propertyFileName);
            }
            this.properties = new Properties();
            this.properties.load(is);
        }
    }

    public String getProperty(String propertyName) {
        return this.properties.getProperty(propertyName);
    }

    public String getProperty(String propertyName, String defaultValue) {
        return this.properties.getProperty(propertyName, defaultValue);
    }
}
