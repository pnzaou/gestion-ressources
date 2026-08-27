package com.groupeisi.webservices.dto;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlElementWrapper;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Enveloppe de reponse pour les operations qui renvoient PLUSIEURS ressources.
 *
 * <p>{@code @XmlElementWrapper} produit un XML propre et lisible :</p>
 *
 * <pre>
 * &lt;ressourcesResponse&gt;
 *   &lt;total&gt;2&lt;/total&gt;
 *   &lt;ressources&gt;
 *     &lt;ressource&gt;...&lt;/ressource&gt;
 *     &lt;ressource&gt;...&lt;/ressource&gt;
 *   &lt;/ressources&gt;
 * &lt;/ressourcesResponse&gt;
 * </pre>
 *
 * <p>Sans lui, les elements &lt;ressource&gt; seraient tous a plat, sans
 * balise parente : plus difficile a parcourir cote client.</p>
 */
@XmlRootElement(name = "ressourcesResponse")
@XmlType(name = "ressourcesResponse", propOrder = {"total", "ressources"})
@XmlAccessorType(XmlAccessType.FIELD)
public class RessourceXmlListResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "total")
    private int total;

    @XmlElementWrapper(name = "ressources")
    @XmlElement(name = "ressource")
    private List<RessourceXml> ressources = new ArrayList<>();

    public RessourceXmlListResponse() {
    }

    public RessourceXmlListResponse(List<RessourceXml> ressources) {
        this.ressources = ressources == null ? new ArrayList<>() : ressources;
        this.total = this.ressources.size();
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<RessourceXml> getRessources() {
        return ressources;
    }

    public void setRessources(List<RessourceXml> ressources) {
        this.ressources = ressources;
        this.total = ressources == null ? 0 : ressources.size();
    }
}
