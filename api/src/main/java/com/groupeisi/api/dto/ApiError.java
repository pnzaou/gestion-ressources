package com.groupeisi.api.dto;

import java.io.Serializable;

/**
 * Corps de reponse standard en cas d erreur.
 *
 * <p>Une API qui repond un simple code HTTP sans explication est penible a
 * consommer. On renvoie donc toujours le meme objet JSON :</p>
 *
 * <pre>
 * {
 *   "code": 404,
 *   "erreur": "Ressource introuvable",
 *   "message": "Aucune ressource trouvee pour l identifiant RES-999"
 * }
 * </pre>
 */
public class ApiError implements Serializable {

    private static final long serialVersionUID = 1L;

    private int code;
    private String erreur;
    private String message;

    public ApiError() {
    }

    public ApiError(int code, String erreur, String message) {
        this.code = code;
        this.erreur = erreur;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getErreur() {
        return erreur;
    }

    public void setErreur(String erreur) {
        this.erreur = erreur;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
