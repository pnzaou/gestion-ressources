package com.groupeisi.ihm.controller;

import com.groupeisi.common.dto.Ressource;
import com.groupeisi.metier.exception.EntityAlreadyExistsException;
import com.groupeisi.metier.exception.EntityNotFoundException;
import com.groupeisi.metier.exception.ValidationException;
import com.groupeisi.metier.service.IRessourceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controleur web du module {@code ihm}.
 *
 * <p>Son role est volontairement mince : lire les parametres HTTP, appeler la
 * couche metier, deposer le resultat dans le {@code Model} et nommer la vue.
 * Aucune regle de gestion, aucune requete SQL ici.</p>
 *
 * <p><b>Table de routage</b></p>
 * <pre>
 * GET   /                            tableau de bord
 * GET   /ressources                  liste + recherche + filtres
 * GET   /ressources/nouveau          formulaire vide
 * GET   /ressources/modifier/{id}    formulaire pre-rempli
 * POST  /ressources/enregistrer      creation      -&gt; redirection
 * POST  /ressources/modifier/{id}    modification  -&gt; redirection
 * GET   /ressources/etat/{id}        bascule de l etat -&gt; redirection
 * GET   /ressources/supprimer/{id}   suppression   -&gt; redirection
 * </pre>
 */
@Controller
public class RessourceController {

    private static final Logger LOG = LoggerFactory.getLogger(RessourceController.class);

    /**
     * Natures proposees dans la liste deroulante du formulaire.
     *
     * <p>Elle est definie dans le controleur (et non en base) parce qu il s agit
     * d un choix de PRESENTATION : la base, elle, accepte n importe quelle
     * chaine dans la colonne {@code nature}.</p>
     */
    private static final List<String> NATURES = List.of(
            "Materiel informatique",
            "Mobilier",
            "Vehicule",
            "Salle",
            "Logiciel",
            "Equipement reseau",
            "Fourniture");

    private final IRessourceService ressourceService;

    /** Injection par constructeur : dependance obligatoire et immuable. */
    @Autowired
    public RessourceController(IRessourceService ressourceService) {
        this.ressourceService = ressourceService;
    }

    // ==================================================================
    //  LECTURE
    // ==================================================================

    /** Tableau de bord : indicateurs + 5 dernieres ressources enregistrees. */
    @GetMapping("/")
    public String dashboard(Model model) {
        List<Ressource> ressources = ressourceService.getAll();

        model.addAttribute("stats", ressourceService.statistiques());
        model.addAttribute("natures", ressourceService.naturesUtilisees());
        model.addAttribute("dernieres", ressources.stream().limit(5).collect(java.util.stream.Collectors.toList()));
        model.addAttribute("pageActive", "dashboard");
        return "dashboard";
    }

    /**
     * Liste des ressources avec recherche et filtres.
     *
     * <p>{@code required = false} rend les trois parametres facultatifs : la
     * meme methode sert donc a la liste complete, a la recherche et aux
     * filtres. Les trois criteres sont exclusifs, du plus precis au plus large,
     * ce qui garde des URL lisibles et partageables ({@code /ressources?q=ecran}).</p>
     */
    @GetMapping("/ressources")
    public String liste(@RequestParam(value = "q", required = false) String motCle,
                        @RequestParam(value = "nature", required = false) String nature,
                        @RequestParam(value = "etat", required = false) Boolean etat,
                        Model model) {

        List<Ressource> ressources;
        if (motCle != null && !motCle.trim().isEmpty()) {
            ressources = ressourceService.rechercher(motCle);
        } else if (nature != null && !nature.trim().isEmpty()) {
            ressources = ressourceService.findByNature(nature);
        } else if (etat != null) {
            ressources = ressourceService.findByEtat(etat);
        } else {
            ressources = ressourceService.getAll();
        }

        // Chaque addAttribute devient une variable EL dans la JSP : ${ressources}
        model.addAttribute("ressources", ressources);
        model.addAttribute("stats", ressourceService.statistiques());
        model.addAttribute("natures", ressourceService.naturesUtilisees());
        model.addAttribute("motCle", motCle == null ? "" : motCle);
        model.addAttribute("natureFiltre", nature == null ? "" : nature);
        model.addAttribute("etatFiltre", etat);
        model.addAttribute("pageActive", "ressources");
        return "ressources";
    }

    // ==================================================================
    //  FORMULAIRES
    // ==================================================================

    /** Formulaire de creation : on depose un DTO vide, disponible par defaut. */
    @GetMapping("/ressources/nouveau")
    public String nouveau(Model model) {
        Ressource ressource = new Ressource();
        ressource.setEtat(true);

        model.addAttribute("ressource", ressource);
        model.addAttribute("naturesProposees", NATURES);
        model.addAttribute("modeEdition", false);
        model.addAttribute("pageActive", "nouveau");
        return "ressourceForm";
    }

    /** Formulaire de modification : le MEME JSP, pre-rempli depuis la base. */
    @GetMapping("/ressources/modifier/{id}")
    public String modifier(@PathVariable("id") String id, Model model) {
        model.addAttribute("ressource", ressourceService.get(id));
        model.addAttribute("naturesProposees", NATURES);
        model.addAttribute("modeEdition", true);
        model.addAttribute("pageActive", "ressources");
        return "ressourceForm";
    }

    // ==================================================================
    //  ECRITURE (motif POST-Redirect-GET)
    // ==================================================================

    /**
     * Creation.
     *
     * <p>{@code @ModelAttribute} demande a Spring de construire l objet
     * {@link Ressource} a partir des champs du formulaire dont l attribut
     * {@code name} porte le nom d une propriete (nom, nature, etat...).</p>
     *
     * <p><b>Pourquoi rediriger apres un POST ?</b> Sans redirection, un simple
     * F5 apres l enregistrement re-soumettrait le formulaire et creerait un
     * doublon. En repondant par une redirection, la derniere requete connue du
     * navigateur devient un GET inoffensif.</p>
     *
     * <p>{@code RedirectAttributes} fait survivre le message de confirmation a
     * cette redirection : Spring le stocke une seule fois en session, l expose a
     * la vue suivante, puis le supprime automatiquement.</p>
     */
    @PostMapping("/ressources/enregistrer")
    public String enregistrer(@ModelAttribute("ressource") Ressource ressource,
                              RedirectAttributes flash,
                              Model model) {
        try {
            Ressource creee = ressourceService.save(ressource);
            flash.addFlashAttribute("succes",
                    "Ressource " + creee.getId() + " enregistree avec succes.");
            return "redirect:/ressources";

        } catch (ValidationException | EntityAlreadyExistsException e) {
            // On reaffiche le formulaire AVEC les valeurs deja saisies :
            // l utilisateur ne perd pas sa saisie.
            LOG.warn("Creation refusee : {}", e.getMessage());
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("ressource", ressource);
            model.addAttribute("naturesProposees", NATURES);
            model.addAttribute("modeEdition", false);
            model.addAttribute("pageActive", "nouveau");
            return "ressourceForm";
        }
    }

    /** Modification : URL distincte de la creation, l intention est explicite. */
    @PostMapping("/ressources/modifier/{id}")
    public String mettreAJour(@PathVariable("id") String id,
                              @ModelAttribute("ressource") Ressource ressource,
                              RedirectAttributes flash,
                              Model model) {
        try {
            ressourceService.update(id, ressource);
            flash.addFlashAttribute("succes", "Ressource " + id + " modifiee avec succes.");
            return "redirect:/ressources";

        } catch (ValidationException e) {
            LOG.warn("Modification refusee : {}", e.getMessage());
            ressource.setId(id);
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("ressource", ressource);
            model.addAttribute("naturesProposees", NATURES);
            model.addAttribute("modeEdition", true);
            model.addAttribute("pageActive", "ressources");
            return "ressourceForm";
        }
    }

    /** Bascule disponible / indisponible en un clic depuis la liste. */
    @GetMapping("/ressources/etat/{id}")
    public String changerEtat(@PathVariable("id") String id, RedirectAttributes flash) {
        Ressource ressource = ressourceService.changerEtat(id);
        flash.addFlashAttribute("succes", "La ressource " + id + " est desormais "
                + (ressource.isEtat() ? "disponible." : "indisponible."));
        return "redirect:/ressources";
    }

    /** Suppression definitive. */
    @GetMapping("/ressources/supprimer/{id}")
    public String supprimer(@PathVariable("id") String id, RedirectAttributes flash) {
        ressourceService.delete(id);
        flash.addFlashAttribute("succes", "Ressource " + id + " supprimee.");
        return "redirect:/ressources";
    }

    // ==================================================================
    //  GESTION CENTRALISEE DES ERREURS
    // ==================================================================

    /**
     * Attrape toutes les {@link EntityNotFoundException} levees par les methodes
     * de CE controleur et affiche une page d erreur propre, au lieu de la trace
     * Java brute de Tomcat.
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public String ressourceIntrouvable(EntityNotFoundException e, Model model) {
        LOG.warn("Ressource introuvable : {}", e.getMessage());
        model.addAttribute("erreur", e.getMessage());
        model.addAttribute("pageActive", "ressources");
        return "erreur";
    }

    /** Filet de securite pour les pannes techniques (base injoignable...). */
    @ExceptionHandler(Exception.class)
    public String erreurTechnique(Exception e, Model model) {
        LOG.error("Erreur technique inattendue", e);
        model.addAttribute("erreur",
                "Une erreur technique est survenue. Verifiez que le serveur MySQL est demarre.");
        model.addAttribute("detail", e.getMessage());
        model.addAttribute("pageActive", "ressources");
        return "erreur";
    }
}
