package com.groupeisi.metier.config;

import com.groupeisi.metier.service.IRessourceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * Contexte Spring autonome, partage par les modules de presentation qui ne sont
 * PAS des applications Spring MVC.
 *
 * <p>Le module {@code ihm} a une {@code DispatcherServlet} : Spring y cree et
 * injecte lui meme les beans. Les modules {@code api} (JAX-RS/RESTEasy) et
 * {@code webservices} (JAX-WS/SOAP), eux, sont instancies par leur propre
 * runtime, qui ignore tout de Spring. Ils doivent donc demander explicitement
 * le service metier a un contexte Spring.</p>
 *
 * <p><b>Le probleme resolu ici.</b> Dans le projet d origine, chaque classe
 * ecrivait dans son constructeur :</p>
 *
 * <pre>
 * new AnnotationConfigApplicationContext("com.groupeisi.metier", "com.groupeisi.repository");
 * </pre>
 *
 * <p>Chaque instanciation reconstruisait donc un conteneur Spring complet, avec
 * son propre scan de classes et ses propres beans. En centralisant ici, le
 * contexte est construit UNE SEULE FOIS par application deployee.</p>
 *
 * <p>Le mot cle {@code synchronized} protege le cas de deux appels simultanes
 * au tout premier demarrage (meme raisonnement que pour la SessionFactory).</p>
 */
public final class MetierContext {

    private static final Logger LOG = LoggerFactory.getLogger(MetierContext.class);

    /** Les deux paquets a scanner : les @Service du metier et les @Repository des DAO. */
    private static final String[] PAQUETS_A_SCANNER = {
            "com.groupeisi.metier",
            "com.groupeisi.repository"
    };

    private static ApplicationContext context;

    private MetierContext() {
    }

    public static synchronized ApplicationContext getContext() {
        if (context == null) {
            context = new AnnotationConfigApplicationContext(PAQUETS_A_SCANNER);
            LOG.info("Contexte Spring metier initialise ({} beans)", context.getBeanDefinitionCount());
        }
        return context;
    }

    /** Raccourci de lecture : recupere le service des ressources. */
    public static IRessourceService ressourceService() {
        return getContext().getBean(IRessourceService.class);
    }
}
