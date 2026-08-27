package com.groupeisi.metier.exception;

/**
 * Levee quand aucune ressource ne correspond a l identifiant demande.
 *
 * <p>Chaque module de presentation la traduit dans son propre langage :</p>
 * <ul>
 *   <li>ihm : message flash rouge + redirection vers la liste ;</li>
 *   <li>api : reponse HTTP 404 Not Found ;</li>
 *   <li>webservices : SOAP Fault.</li>
 * </ul>
 */
public class EntityNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String message) {
        super(message);
    }
}
