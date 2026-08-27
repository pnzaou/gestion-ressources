package com.groupeisi.ihm;

import com.groupeisi.ihm.config.SpringWebConfig;
import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

import javax.servlet.Filter;
import java.nio.charset.StandardCharsets;

/**
 * Demarrage de l application web SANS {@code web.xml}.
 *
 * <p><b>Comment Tomcat trouve-t-il cette classe ?</b> Depuis la specification
 * Servlet 3.0, le serveur scanne les JAR de {@code WEB-INF/lib} a la recherche
 * d implementations de {@code ServletContainerInitializer}. Spring en fournit
 * une ({@code SpringServletContainerInitializer}) qui va elle meme chercher
 * toutes les classes implementant {@code WebApplicationInitializer} : notre
 * classe en herite, elle est donc appelee automatiquement au demarrage.</p>
 */
public class MyServletInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    /**
     * Contexte RACINE : services partages, sources de donnees.
     * Non utilise ici, tout est declare dans le contexte web.
     */
    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class[0];
    }

    /** Contexte WEB : controleurs, resolveurs de vues, handler mappings. */
    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class[]{SpringWebConfig.class};
    }

    /** La DispatcherServlet intercepte toutes les URL de l application. */
    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }

    /**
     * Force l UTF-8 sur les requetes et les reponses.
     *
     * <p>Ce n est pas un detail cosmetique : sans ce filtre, saisir
     * "Videoprojecteur reserve" dans le formulaire enregistrerait
     * "VidÃ©oprojecteur rÃ©servÃ©" en base.</p>
     */
    @Override
    protected Filter[] getServletFilters() {
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter();
        encodingFilter.setEncoding(StandardCharsets.UTF_8.name());
        encodingFilter.setForceEncoding(true);
        return new Filter[]{encodingFilter};
    }
}
