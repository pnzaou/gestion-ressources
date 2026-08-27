package com.groupeisi.metier.service.impl;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.metier.exception.EntityAlreadyExistsException;
import com.groupeisi.metier.exception.EntityNotFoundException;
import com.groupeisi.metier.exception.ValidationException;
import com.groupeisi.metier.service.IRessourceService;
import com.groupeisi.metier.service.mapper.RessourceMapper;
import com.groupeisi.repository.dao.IRessourceRepository;
import com.groupeisi.repository.entity.RessourceEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implementation des regles de gestion des ressources.
 *
 * <p>C est le CERVEAU de l application. Le controleur web ne fait que traduire
 * du HTTP, le DAO ne fait que traduire du SQL : toutes les decisions
 * (validation, unicite, generation d identifiant, bascule d etat) sont prises
 * ici, donc en un seul endroit pour les trois canaux de presentation.</p>
 */
@Service
public class RessourceServiceImpl implements IRessourceService {

    private static final Logger LOG = LoggerFactory.getLogger(RessourceServiceImpl.class);

    /** Prefixe des identifiants generes automatiquement. */
    private static final String PREFIXE_ID = "RES-";

    /** Longueur maximale de l identifiant, alignee sur VARCHAR(40) en base. */
    private static final int LONGUEUR_MAX_ID = 40;

    private final IRessourceRepository ressourceRepository;

    /**
     * Injection par CONSTRUCTEUR (et non par attribut).
     *
     * <p>Trois avantages : la dependance devient obligatoire (impossible de
     * construire le service sans DAO), l attribut peut etre {@code final} donc
     * immuable, et la classe reste testable sans Spring puisqu il suffit de
     * passer un faux DAO au constructeur.</p>
     */
    @Autowired
    public RessourceServiceImpl(IRessourceRepository ressourceRepository) {
        this.ressourceRepository = ressourceRepository;
    }

    // ==================================================================
    //  ECRITURE
    // ==================================================================

    @Override
    public Ressource save(Ressource ressource) {
        valider(ressource);

        String id = normaliserId(ressource.getId());
        if (id.isEmpty()) {
            id = genererId();
        } else if (ressourceRepository.existsById(id)) {
            throw new EntityAlreadyExistsException(
                    "L identifiant " + id + " est deja utilise par une autre ressource.");
        }

        RessourceEntity entity = new RessourceEntity(
                id,
                ressource.getNom().trim(),
                ressource.getNature().trim(),
                ressource.isEtat());

        LOG.info("Creation de la ressource {}", id);
        return RessourceMapper.toDto(ressourceRepository.save(entity));
    }

    @Override
    public Ressource update(String id, Ressource ressource) {
        valider(ressource);

        String cle = normaliserId(id);
        RessourceEntity existante = ressourceRepository.findById(cle)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucune ressource trouvee pour l identifiant " + cle));

        // L identifiant est la cle primaire : on ne le modifie jamais,
        // on ne recopie que les champs modifiables.
        existante.setNom(ressource.getNom().trim());
        existante.setNature(ressource.getNature().trim());
        existante.setEtat(ressource.isEtat());

        LOG.info("Mise a jour de la ressource {}", cle);
        return RessourceMapper.toDto(ressourceRepository.update(existante));
    }

    @Override
    public void delete(String id) {
        String cle = normaliserId(id);
        if (!ressourceRepository.delete(cle)) {
            throw new EntityNotFoundException(
                    "Aucune ressource trouvee pour l identifiant " + cle);
        }
        LOG.info("Suppression de la ressource {}", cle);
    }

    @Override
    public Ressource changerEtat(String id) {
        String cle = normaliserId(id);
        RessourceEntity entity = ressourceRepository.findById(cle)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucune ressource trouvee pour l identifiant " + cle));

        entity.setEtat(!entity.isEtat());
        LOG.info("Bascule de l etat de {} vers {}", cle, entity.isEtat() ? "disponible" : "indisponible");
        return RessourceMapper.toDto(ressourceRepository.update(entity));
    }

    // ==================================================================
    //  LECTURE
    // ==================================================================

    @Override
    public Ressource get(String id) {
        String cle = normaliserId(id);
        return ressourceRepository.findById(cle)
                .map(RessourceMapper::toDto)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucune ressource trouvee pour l identifiant " + cle));
    }

    @Override
    public List<Ressource> getAll() {
        return RessourceMapper.toDtoList(ressourceRepository.findAll());
    }

    @Override
    public List<Ressource> rechercher(String motCle) {
        return RessourceMapper.toDtoList(ressourceRepository.rechercher(motCle));
    }

    @Override
    public List<Ressource> findByNature(String nature) {
        return RessourceMapper.toDtoList(ressourceRepository.findByNature(nature));
    }

    @Override
    public List<Ressource> findByEtat(boolean etat) {
        return RessourceMapper.toDtoList(ressourceRepository.findByEtat(etat));
    }

    @Override
    public List<String> naturesUtilisees() {
        return ressourceRepository.naturesDistinctes();
    }

    /**
     * Indicateurs du tableau de bord.
     *
     * <p>Les comptages sont demandes a la base ({@code SELECT count(...)}) et
     * non calcules apres avoir charge toute la table en memoire.</p>
     *
     * <p>{@link LinkedHashMap} et non {@code HashMap} : il conserve l ordre
     * d insertion, donc l ordre d affichage des cartes dans la vue.</p>
     */
    @Override
    public Map<String, Object> statistiques() {
        long total = ressourceRepository.count();
        long disponibles = ressourceRepository.countByEtat(true);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", total);
        stats.put("disponibles", disponibles);
        stats.put("indisponibles", total - disponibles);
        stats.put("natures", (long) ressourceRepository.naturesDistinctes().size());
        stats.put("tauxDisponibilite", total == 0 ? 0 : Math.round(disponibles * 100d / total));
        return stats;
    }

    // ==================================================================
    //  OUTILS INTERNES
    // ==================================================================

    /** Regles de validation communes a la creation et a la modification. */
    private void valider(Ressource ressource) {
        if (ressource == null) {
            throw new ValidationException("Aucune donnee recue.");
        }
        if (estVide(ressource.getNom())) {
            throw new ValidationException("Le nom de la ressource est obligatoire.");
        }
        if (ressource.getNom().trim().length() > 120) {
            throw new ValidationException("Le nom ne doit pas depasser 120 caracteres.");
        }
        if (estVide(ressource.getNature())) {
            throw new ValidationException("La nature de la ressource est obligatoire.");
        }
        if (ressource.getNature().trim().length() > 60) {
            throw new ValidationException("La nature ne doit pas depasser 60 caracteres.");
        }
        if (ressource.getId() != null && ressource.getId().trim().length() > LONGUEUR_MAX_ID) {
            throw new ValidationException(
                    "L identifiant ne doit pas depasser " + LONGUEUR_MAX_ID + " caracteres.");
        }
    }

    private boolean estVide(String valeur) {
        return valeur == null || valeur.trim().isEmpty();
    }

    /**
     * Normalise un identifiant saisi : sans espaces superflus et en majuscules.
     * Deux codes ne pourront donc pas differer uniquement par la casse
     * ({@code res-01} et {@code RES-01} deviennent le meme identifiant).
     */
    private String normaliserId(String id) {
        return id == null ? "" : id.trim().toUpperCase();
    }

    /**
     * Genere un identifiant du type {@code RES-4F2A19}.
     *
     * <p>Le sujet impose un identifiant {@code String} : il n y a donc pas
     * d auto-increment possible cote base. On tire les 6 premiers caracteres
     * d un UUID, ce qui evite la collision sans avoir a interroger la table.
     * La boucle de securite couvre le cas (tres improbable) du doublon.</p>
     */
    private String genererId() {
        String candidat;
        do {
            candidat = PREFIXE_ID + UUID.randomUUID().toString()
                    .substring(0, 6).toUpperCase();
        } while (ressourceRepository.existsById(candidat));
        return candidat;
    }
}
