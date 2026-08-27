package com.groupeisi.api.exception;

import com.groupeisi.api.dto.ApiError;
import com.groupeisi.repository.exception.DataAccessException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Traduit une panne de persistance en HTTP 503 Service Unavailable.
 *
 * <p>503 (et non 500) parce que la cause est presque toujours temporaire :
 * serveur MySQL arrete, mot de passe change, reseau coupe. Le message renvoye
 * au client reste volontairement generique : la trace Java complete, elle, part
 * dans les logs du serveur et non sur le reseau.</p>
 */
@Provider
public class TechniqueExceptionMapper implements ExceptionMapper<DataAccessException> {

    @Override
    public Response toResponse(DataAccessException exception) {
        ApiError erreur = new ApiError(
                Response.Status.SERVICE_UNAVAILABLE.getStatusCode(),
                "Base de donnees indisponible",
                "L operation n a pas pu etre effectuee. Verifiez que le serveur MySQL est demarre.");

        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .entity(erreur)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
