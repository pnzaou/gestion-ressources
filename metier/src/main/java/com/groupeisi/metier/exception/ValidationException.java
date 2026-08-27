package com.groupeisi.metier.exception;

/**
 * Levee quand les donnees fournies ne respectent pas les regles de gestion
 * (nom vide, nature absente, identifiant trop long...).
 *
 * <p>Traduction cote api : HTTP 400 Bad Request.</p>
 */
public class ValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
