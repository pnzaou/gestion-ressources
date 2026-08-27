package com.groupeisi.repository.exception;

/**
 * Exception technique levee lorsqu une operation de persistance echoue
 * (base injoignable, contrainte violee, transaction annulee...).
 *
 * <p>Elle enveloppe l exception d origine d Hibernate pour que les couches
 * superieures n aient jamais a importer une classe {@code org.hibernate.*} :
 * si l on remplacait Hibernate par JPA/EclipseLink demain, seul le module
 * {@code repository} changerait.</p>
 *
 * <p>C est une {@link RuntimeException} (exception non controlee) : une panne de
 * base n est pas un cas que le controleur peut "reparer", il n a donc pas a
 * l attraper systematiquement.</p>
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
