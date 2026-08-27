package com.groupeisi.metier.exception;

/**
 * Levee quand on tente de creer une ressource avec un identifiant deja pris.
 *
 * <p>Traduction cote api : HTTP 409 Conflict, le code prevu par la norme HTTP
 * pour "la demande est valide mais entre en conflit avec l etat actuel".</p>
 */
public class EntityAlreadyExistsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EntityAlreadyExistsException(String message) {
        super(message);
    }
}
