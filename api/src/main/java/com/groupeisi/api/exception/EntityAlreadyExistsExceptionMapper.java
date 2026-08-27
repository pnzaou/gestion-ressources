package com.groupeisi.api.exception;

import com.groupeisi.api.dto.ApiError;
import com.groupeisi.metier.exception.EntityAlreadyExistsException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Traduit une {@link EntityAlreadyExistsException} en HTTP 409 Conflict.
 *
 * <p>409 est le code prevu par la norme HTTP pour "la demande est bien formee
 * mais entre en conflit avec l etat actuel de la ressource" : c est exactement
 * le cas d un identifiant deja utilise.</p>
 */
@Provider
public class EntityAlreadyExistsExceptionMapper implements ExceptionMapper<EntityAlreadyExistsException> {

    @Override
    public Response toResponse(EntityAlreadyExistsException exception) {
        ApiError erreur = new ApiError(
                Response.Status.CONFLICT.getStatusCode(),
                "Identifiant deja utilise",
                exception.getMessage());

        return Response.status(Response.Status.CONFLICT)
                .entity(erreur)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
