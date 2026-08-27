package com.groupeisi.api.exception;

import com.groupeisi.api.dto.ApiError;
import com.groupeisi.metier.exception.ValidationException;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Traduit une {@link ValidationException} en HTTP 400 Bad Request.
 *
 * <p>400 signifie "la demande est mal formee" : nom vide, nature absente,
 * identifiant trop long. Le client sait alors que c est SA requete qu il doit
 * corriger, et non le serveur qui est en panne.</p>
 */
@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ValidationException> {

    @Override
    public Response toResponse(ValidationException exception) {
        ApiError erreur = new ApiError(
                Response.Status.BAD_REQUEST.getStatusCode(),
                "Donnees invalides",
                exception.getMessage());

        return Response.status(Response.Status.BAD_REQUEST)
                .entity(erreur)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
