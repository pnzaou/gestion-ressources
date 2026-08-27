package com.groupeisi.api.controller;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.metier.config.MetierContext;
import com.groupeisi.metier.service.IRessourceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

/**
 * Ressource REST exposant l entite {@code ressource} en JSON.
 *
 * <p>Toutes les URL sont prefixees par {@code /api/rest} :
 * {@code /api} vient du nom du .war, {@code /rest} de
 * {@code @ApplicationPath} declare dans {@code ConfigApplication}.</p>
 *
 * <pre>
 * GET    /api/rest/ressources                  liste complete
 * GET    /api/rest/ressources?q=ecran          recherche
 * GET    /api/rest/ressources?etat=true        filtre par disponibilite
 * GET    /api/rest/ressources?nature=Mobilier  filtre par nature
 * GET    /api/rest/ressources/statistiques     indicateurs
 * GET    /api/rest/ressources/{id}             lecture unitaire
 * POST   /api/rest/ressources                  creation           (201)
 * PUT    /api/rest/ressources/{id}             modification       (200)
 * PUT    /api/rest/ressources/{id}/etat        bascule de l etat  (200)
 * DELETE /api/rest/ressources/{id}             suppression        (204)
 * </pre>
 *
 * <p><b>Point d architecture.</b> Ce controleur n est PAS gere par Spring :
 * c est RESTEasy qui l instancie. Il va donc chercher lui meme le service
 * metier dans le contexte Spring partage {@link MetierContext}. La couche
 * metier appelee est exactement la meme que celle du module {@code ihm} : une
 * regle de gestion ne peut pas etre contournee en passant par l API.</p>
 */
@Path("/ressources")
public class RessourceController {

    private static final Logger LOG = LoggerFactory.getLogger(RessourceController.class);

    private final IRessourceService ressourceService;

    public RessourceController() {
        this.ressourceService = MetierContext.ressourceService();
    }

    // ==================================================================
    //  LECTURE
    // ==================================================================

    /**
     * Liste, recherche et filtres reunis sur une seule URL.
     *
     * <p>Les {@code @QueryParam} sont facultatifs : appeler
     * {@code /ressources} sans parametre retourne tout, ajouter {@code ?q=}
     * declenche la recherche. C est la convention REST habituelle : une
     * collection, des criteres en query string.</p>
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response liste(@QueryParam("q") String motCle,
                          @QueryParam("nature") String nature,
                          @QueryParam("etat") Boolean etat) {

        List<Ressource> ressources;
        if (motCle != null && !motCle.trim().isEmpty()) {
            ressources = ressourceService.rechercher(motCle);
        } else if (nature != null && !nature.trim().isEmpty()) {
            ressources = ressourceService.findByNature(nature);
        } else if (etat != null) {
            ressources = ressourceService.findByEtat(etat);
        } else {
            ressources = ressourceService.getAll();
        }

        LOG.info("GET /ressources -> {} element(s)", ressources.size());
        return Response.ok(ressources).build();
    }

    /** Indicateurs du parc, utilisables par un tableau de bord externe. */
    @GET
    @Path("/statistiques")
    @Produces(MediaType.APPLICATION_JSON)
    public Response statistiques() {
        Map<String, Object> stats = ressourceService.statistiques();
        return Response.ok(stats).build();
    }

    /**
     * Lecture unitaire.
     *
     * <p>Si l identifiant n existe pas, le service leve
     * {@code EntityNotFoundException} : le mapper JAX-RS la transforme en 404,
     * il n y a donc aucun {@code try/catch} a ecrire ici.</p>
     */
    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(@PathParam("id") String id) {
        Ressource ressource = ressourceService.get(id);
        return Response.ok(ressource).build();
    }

    // ==================================================================
    //  ECRITURE
    // ==================================================================

    /**
     * Creation.
     *
     * <p>Reponse <b>201 Created</b> avec l en-tete {@code Location} pointant sur
     * l URL de la ressource creee : c est ainsi que le client decouvre
     * l identifiant genere automatiquement par le service.</p>
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response creer(Ressource ressource) {
        Ressource creee = ressourceService.save(ressource);
        LOG.info("POST /ressources -> creation de {}", creee.getId());

        return Response.status(Response.Status.CREATED)
                .header("Location", "ressources/" + creee.getId())
                .entity(creee)
                .build();
    }

    /**
     * Modification complete.
     *
     * <p>PUT et non POST : l operation est IDEMPOTENTE, la rejouer dix fois
     * laisse la base dans le meme etat. L identifiant vient de l URL, il ne
     * peut donc pas etre modifie par le corps de la requete.</p>
     */
    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response modifier(@PathParam("id") String id, Ressource ressource) {
        Ressource modifiee = ressourceService.update(id, ressource);
        LOG.info("PUT /ressources/{} -> modification", id);
        return Response.ok(modifiee).build();
    }

    /** Bascule disponible / indisponible sans avoir a renvoyer tout l objet. */
    @PUT
    @Path("/{id}/etat")
    @Produces(MediaType.APPLICATION_JSON)
    public Response changerEtat(@PathParam("id") String id) {
        Ressource ressource = ressourceService.changerEtat(id);
        LOG.info("PUT /ressources/{}/etat -> {}", id, ressource.isEtat());
        return Response.ok(ressource).build();
    }

    /**
     * Suppression.
     *
     * <p>Reponse <b>204 No Content</b> : l operation a reussi et il n y a
     * volontairement rien a renvoyer.</p>
     */
    @DELETE
    @Path("/{id}")
    public Response supprimer(@PathParam("id") String id) {
        ressourceService.delete(id);
        LOG.info("DELETE /ressources/{}", id);
        return Response.noContent().build();
    }
}
