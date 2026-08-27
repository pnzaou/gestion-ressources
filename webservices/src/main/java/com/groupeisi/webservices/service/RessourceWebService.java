package com.groupeisi.webservices.service;

import com.groupeisi.webservices.dto.RessourceXml;
import com.groupeisi.webservices.dto.RessourceXmlListResponse;
import com.groupeisi.webservices.dto.RessourceXmlResponse;

import javax.jws.WebMethod;
import javax.jws.WebParam;
import javax.jws.WebResult;
import javax.jws.WebService;
import javax.xml.ws.RequestWrapper;

/**
 * Contrat du service SOAP (SEI : Service Endpoint Interface).
 *
 * <p>C est cette interface qui determine le WSDL genere. Chaque annotation a un
 * effet direct sur le document publie :</p>
 *
 * <ul>
 *   <li>{@code @WebService} : la classe devient un service SOAP ;</li>
 *   <li>{@code @WebMethod(operationName)} : nomme l operation dans le WSDL ;</li>
 *   <li>{@code @WebParam(name)} : nomme le parametre. Sans lui, le WSDL
 *       afficherait {@code arg0}, {@code arg1}... illisible cote client ;</li>
 *   <li>{@code @WebResult(name)} : nomme l element de reponse ;</li>
 *   <li>{@code @RequestWrapper(localName)} : nomme l element racine du message
 *       de requete. Il est INDISPENSABLE ici, car deux operations differentes
 *       ne peuvent pas partager le meme nom d element dans un WSDL de style
 *       "document/literal wrapped".</li>
 * </ul>
 *
 * <p>Le WSDL est consultable, une fois deploye, sur
 * {@code http://localhost:8080/webservices/ressourceWebService?wsdl}.</p>
 */
@WebService(name = "RessourceWebService", targetNamespace = "http://service.webservices.groupeisi.com/")
public interface RessourceWebService {

    /** Lecture unitaire. */
    @WebMethod(operationName = "getRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "getRessourceRequest")
    RessourceXmlResponse get(@WebParam(name = "id") String id);

    /** Liste complete. */
    @WebMethod(operationName = "getAllRessources")
    @WebResult(name = "ressourcesResponse")
    @RequestWrapper(localName = "getAllRessourcesRequest")
    RessourceXmlListResponse getAll();

    /** Recherche par mot cle sur identifiant / nom / nature. */
    @WebMethod(operationName = "rechercherRessources")
    @WebResult(name = "ressourcesResponse")
    @RequestWrapper(localName = "rechercherRessourcesRequest")
    RessourceXmlListResponse rechercher(@WebParam(name = "motCle") String motCle);

    /** Filtre par disponibilite. */
    @WebMethod(operationName = "getRessourcesParEtat")
    @WebResult(name = "ressourcesResponse")
    @RequestWrapper(localName = "getRessourcesParEtatRequest")
    RessourceXmlListResponse findByEtat(@WebParam(name = "etat") boolean etat);

    /** Creation. L identifiant est genere s il est absent. */
    @WebMethod(operationName = "saveRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "saveRessourceRequest")
    RessourceXmlResponse save(@WebParam(name = "ressource") RessourceXml ressource);

    /** Modification d une ressource existante. */
    @WebMethod(operationName = "updateRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "updateRessourceRequest")
    RessourceXmlResponse update(@WebParam(name = "id") String id,
                                @WebParam(name = "ressource") RessourceXml ressource);

    /** Bascule disponible / indisponible. */
    @WebMethod(operationName = "changerEtatRessource")
    @WebResult(name = "ressourceResponse")
    @RequestWrapper(localName = "changerEtatRessourceRequest")
    RessourceXmlResponse changerEtat(@WebParam(name = "id") String id);

    /** Suppression. Retourne true si la ligne a bien ete supprimee. */
    @WebMethod(operationName = "deleteRessource")
    @WebResult(name = "supprimee")
    @RequestWrapper(localName = "deleteRessourceRequest")
    boolean delete(@WebParam(name = "id") String id);
}
