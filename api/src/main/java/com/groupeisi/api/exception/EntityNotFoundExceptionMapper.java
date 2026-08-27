package com.groupeisi.api.exception;

import com.groupeisi.api.dto.ApiError;
import com.groupeisi.metier.exception.EntityNotFoundException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Traduit une {@link EntityNotFoundException} metier en reponse HTTP 404.
 *
 * <p>Sans ce mapper, l exception remonterait jusqu a Tomcat qui repondrait une
 * page HTML 500 contenant la trace Java : illisible pour un client REST, et
 * accessoirement une fuite d information sur les internes de l application.</p>
 *
 * <p>C est ce mecanisme qui permet a la couche metier de rester INDEPENDANTE du
 * protocole : elle leve une exception Java, chaque module de presentation la
 * traduit dans son propre langage (page d erreur pour l ihm, code HTTP ici,
 * SOAP Fault pour les webservices).</p>
 */
@Provider
public class EntityNotFoundExceptionMapper implements ExceptionMapper<EntityNotFoundException> {

    @Override
    public Response toResponse(EntityNotFoundException exception) {
        ApiError erreur = new ApiError(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Ressource introuvable",
                exception.getMessage());

        return Response.status(Response.Status.NOT_FOUND)
                .entity(erreur)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
