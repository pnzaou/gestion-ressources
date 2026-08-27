package com.groupeisi.api.config;

import com.groupeisi.api.controller.RessourceController;
import com.groupeisi.api.exception.EntityAlreadyExistsExceptionMapper;
import com.groupeisi.api.exception.EntityNotFoundExceptionMapper;
import com.groupeisi.api.exception.TechniqueExceptionMapper;
import com.groupeisi.api.exception.ValidationExceptionMapper;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;
import java.util.HashSet;
import java.util.Set;

/**
 * Point d entree de l application JAX-RS.
 *
 * <p>{@code @ApplicationPath("/rest")} prefixe toutes les URL du module :
 * une methode annotee {@code @Path("/ressources")} repond donc sous
 * {@code /api/rest/ressources} (ou {@code /api} est le nom du .war).</p>
 *
 * <p><b>Singletons ou classes ?</b> JAX-RS propose deux modes :</p>
 * <ul>
 *   <li>{@code getClasses()} : le runtime instancie une ressource NEUVE a chaque
 *       requete HTTP ;</li>
 *   <li>{@code getSingletons()} : le runtime reutilise l instance fournie.</li>
 * </ul>
 * <p>On choisit ici les singletons : le controleur va chercher le service
 * metier au moment de sa construction, il serait dommage de refaire ce travail
 * a chaque appel.</p>
 *
 * <p><b>Attention au piege classique :</b> il faut bien retourner
 * {@code this.singletons} et non {@code super.getSingletons()}, qui renvoie
 * toujours une collection VIDE et donnerait des erreurs 404 sur toutes les
 * URL.</p>
 */
@ApplicationPath("/rest")
public class ConfigApplication extends Application {

    private final Set<Object> singletons = new HashSet<>();

    public ConfigApplication() {
        // Les ressources REST
        this.singletons.add(new RessourceController());

        // Les traducteurs d exceptions metier vers des codes HTTP
        this.singletons.add(new EntityNotFoundExceptionMapper());
        this.singletons.add(new EntityAlreadyExistsExceptionMapper());
        this.singletons.add(new ValidationExceptionMapper());
        this.singletons.add(new TechniqueExceptionMapper());
    }

    @Override
    public Set<Object> getSingletons() {
        return this.singletons;
    }
}
