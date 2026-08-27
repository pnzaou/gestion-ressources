package com.groupeisi.webservices.service;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.metier.config.MetierContext;
import com.groupeisi.metier.service.IRessourceService;
import com.groupeisi.webservices.dto.RessourceXml;
import com.groupeisi.webservices.dto.RessourceXmlListResponse;
import com.groupeisi.webservices.dto.RessourceXmlResponse;
import com.groupeisi.webservices.mapper.RessourceXmlMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jws.WebService;

/**
 * Implementation du service SOAP.
 *
 * <p>{@code endpointInterface} relie l implementation a son contrat : c est
 * l interface {@link RessourceWebService} qui decrit le WSDL, cette classe ne
 * fait que l executer.</p>
 *
 * <p>Comme le module {@code api}, cette classe n est pas geree par Spring : le
 * runtime JAX-WS (Metro) l instancie lui meme. Elle recupere donc le service
 * metier via {@link MetierContext}, le meme contexte Spring partage.</p>
 *
 * <p><b>Consequence directe pour l examen :</b> les trois canaux de
 * presentation (JSP, REST, SOAP) tapent dans la MEME base a travers la MEME
 * couche metier. Creer une ressource par SOAP la rend immediatement visible
 * dans l ihm et dans l API, sans aucune synchronisation a ecrire.</p>
 */
@WebService(
        endpointInterface = "com.groupeisi.webservices.service.RessourceWebService",
        serviceName = "RessourceWebService",
        portName = "RessourceWebServicePort",
        targetNamespace = "http://service.webservices.groupeisi.com/")
public class RessourceWebServiceImpl implements RessourceWebService {

    private static final Logger LOG = LoggerFactory.getLogger(RessourceWebServiceImpl.class);

    private final IRessourceService ressourceService;

    public RessourceWebServiceImpl() {
        this.ressourceService = MetierContext.ressourceService();
    }

    @Override
    public RessourceXmlResponse get(String id) {
        LOG.info("SOAP getRessource({})", id);
        return new RessourceXmlResponse(
                RessourceXmlMapper.toXml(ressourceService.get(id)));
    }

    @Override
    public RessourceXmlListResponse getAll() {
        LOG.info("SOAP getAllRessources()");
        return new RessourceXmlListResponse(
                RessourceXmlMapper.toXmlList(ressourceService.getAll()));
    }

    @Override
    public RessourceXmlListResponse rechercher(String motCle) {
        LOG.info("SOAP rechercherRessources({})", motCle);
        return new RessourceXmlListResponse(
                RessourceXmlMapper.toXmlList(ressourceService.rechercher(motCle)));
    }

    @Override
    public RessourceXmlListResponse findByEtat(boolean etat) {
        LOG.info("SOAP getRessourcesParEtat({})", etat);
        return new RessourceXmlListResponse(
                RessourceXmlMapper.toXmlList(ressourceService.findByEtat(etat)));
    }

    @Override
    public RessourceXmlResponse save(RessourceXml ressourceXml) {
        Ressource ressource = RessourceXmlMapper.toDto(ressourceXml);
        Ressource creee = ressourceService.save(ressource);
        LOG.info("SOAP saveRessource -> {}", creee.getId());
        return new RessourceXmlResponse(RessourceXmlMapper.toXml(creee));
    }

    @Override
    public RessourceXmlResponse update(String id, RessourceXml ressourceXml) {
        Ressource ressource = RessourceXmlMapper.toDto(ressourceXml);
        Ressource modifiee = ressourceService.update(id, ressource);
        LOG.info("SOAP updateRessource({})", id);
        return new RessourceXmlResponse(RessourceXmlMapper.toXml(modifiee));
    }

    @Override
    public RessourceXmlResponse changerEtat(String id) {
        Ressource ressource = ressourceService.changerEtat(id);
        LOG.info("SOAP changerEtatRessource({}) -> {}", id, ressource.isEtat());
        return new RessourceXmlResponse(RessourceXmlMapper.toXml(ressource));
    }

    /**
     * Suppression.
     *
     * <p>Le service metier leve une exception si l identifiant est inconnu ;
     * on la laisse remonter volontairement : JAX-WS la transforme en
     * <b>SOAP Fault</b>, ce qui est la maniere normale de signaler une erreur
     * en SOAP. Retourner simplement {@code false} masquerait la cause.</p>
     */
    @Override
    public boolean delete(String id) {
        ressourceService.delete(id);
        LOG.info("SOAP deleteRessource({})", id);
        return true;
    }
}
