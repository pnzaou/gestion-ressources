package com.groupeisi.ihm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import org.springframework.web.servlet.view.JstlView;
import org.springframework.web.servlet.view.tiles3.TilesConfigurer;
import org.springframework.web.servlet.view.tiles3.TilesView;
import org.springframework.web.servlet.view.tiles3.TilesViewResolver;

/**
 * Configuration Spring MVC (remplace l ancien {@code dispatcher-servlet.xml}).
 *
 * <p><b>Le @ComponentScan est la piece maitresse de l architecture en modules.</b>
 * Il ne scanne pas seulement les controleurs de ce .war : il scanne aussi les
 * paquets {@code metier} et {@code repository}, qui vivent dans deux JAR
 * distincts embarques dans {@code WEB-INF/lib}. C est ainsi que le
 * {@code @Service} et le {@code @Repository} deviennent des beans injectables
 * dans le controleur.</p>
 */
@EnableWebMvc
@Configuration
@ComponentScan({
        "com.groupeisi.ihm.controller",   // les @Controller de ce module
        "com.groupeisi.metier.service",   // le @Service de la couche metier
        "com.groupeisi.repository.dao"    // le @Repository de la couche persistance
})
public class SpringWebConfig implements WebMvcConfigurer {

    /**
     * Sert les fichiers statiques (CSS, images, JS).
     *
     * <p><b>Obligatoire.</b> La DispatcherServlet est mappee sur "/" : elle
     * intercepte donc AUSSI la requete vers {@code style.css} et cherche un
     * controleur pour cette URL... qu elle ne trouve pas, d ou une erreur 404 et
     * une page sans style. Ce handler indique a Spring de servir directement les
     * fichiers du dossier {@code /resources/}.</p>
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/resources/**")
                .addResourceLocations("/resources/")
                .setCachePeriod(3600);
    }

    /**
     * Resolveur Tiles : traduit un nom de vue en DEFINITION du fichier tiles.xml.
     *
     * <p>{@code setOrder(0)} le place en PREMIER : Spring lui demande d abord
     * s il connait la vue ; s il ne la connait pas, la main passe au resolveur
     * JSP classique declare plus bas.</p>
     */
    @Bean
    public TilesViewResolver tilesViewResolver() {
        TilesViewResolver resolver = new TilesViewResolver();
        resolver.setViewClass(TilesView.class);
        resolver.setOrder(0);
        return resolver;
    }

    /**
     * Initialise Apache Tiles au demarrage et indique ou se trouve le fichier
     * de definitions.
     *
     * <p>{@code setCheckRefresh(true)} recharge tiles.xml a chaud : pratique en
     * developpement, a desactiver en production.</p>
     */
    @Bean
    public TilesConfigurer tilesConfigurer() {
        TilesConfigurer configurer = new TilesConfigurer();
        configurer.setDefinitions("/WEB-INF/defs/tiles.xml");
        configurer.setCheckRefresh(true);
        return configurer;
    }

    /**
     * Resolveur JSP classique, utilise en dernier recours.
     *
     * <pre>
     * return "erreur";  --&gt;  /WEB-INF/views/  +  erreur  +  .jsp
     *                          (prefix)          (nom)       (suffix)
     * </pre>
     *
     * <p>Les JSP sont volontairement placees sous {@code /WEB-INF/} : le
     * conteneur en interdit l acces direct depuis le navigateur. Impossible donc
     * d appeler {@code .../views/pages/ressources.jsp} et de court-circuiter le
     * controleur, ce qui afficherait une page sans donnees.</p>
     */
    @Bean
    public InternalResourceViewResolver viewResolver() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setViewClass(JstlView.class);
        viewResolver.setPrefix("/WEB-INF/views/");
        viewResolver.setSuffix(".jsp");
        viewResolver.setOrder(1);
        return viewResolver;
    }
}
