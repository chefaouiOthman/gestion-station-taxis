package ma.ensam.gestiontaxis.controller;

import jakarta.validation.Valid;
import ma.ensam.gestiontaxis.dto.DecisionDemandeForm;
import ma.ensam.gestiontaxis.dto.DemandeForm;
import ma.ensam.gestiontaxis.dto.DemandeSuiviDTO;
import ma.ensam.gestiontaxis.dto.FileAttenteVueDTO;
import ma.ensam.gestiontaxis.dto.TransmissionDemandeForm;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.TypeDemande;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import ma.ensam.gestiontaxis.service.DemandeService;
import ma.ensam.gestiontaxis.service.EntreeFileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller MVC pour la gestion complète des demandes (F12, F13, F14, F15, F16, F19).
 */
@Controller
public class DemandeController {

    private final DemandeService demandeService;
    private final EntreeFileService entreeFileService;
    private final CurrentUserService currentUserService;

    public DemandeController(
            DemandeService demandeService,
            EntreeFileService entreeFileService,
            CurrentUserService currentUserService
    ) {
        this.demandeService = demandeService;
        this.entreeFileService = entreeFileService;
        this.currentUserService = currentUserService;
    }

    /**
     * Affiche la liste paginée des demandes selon le périmètre de l'utilisateur connecté (F15).
     *
     * @param pageable paramètres de pagination
     * @param model    modèle Thymeleaf
     * @return vue {@code demandes/liste}
     */
    @GetMapping("/demandes")
    public String listerDemandes(
            @PageableDefault(size = 10) Pageable pageable,
            Model model
    ) {
        chargerModeleListeDemandes(pageable, model);
        return "demandes/liste";
    }

    /**
     * Affiche le formulaire de création d'une demande (F12).
     *
     * @param entreeFileId       identifiant optionnel d'entrée pré-sélectionnée
     * @param model              modèle Thymeleaf
     * @param redirectAttributes attributs flash en cas d'erreur d'accès
     * @return vue {@code demandes/form} ou redirection vers {@code /demandes}
     */
    @GetMapping("/demandes/nouvelle")
    public String afficherFormulaireCreation(
            @RequestParam(name = "entreeFileId", required = false) Long entreeFileId,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (!model.containsAttribute("demandeForm")) {
            DemandeForm form = new DemandeForm();
            form.setEntreeFileId(entreeFileId);
            model.addAttribute("demandeForm", form);
        }

        try {
            chargerDonneesFormulaireDemande(model);
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/demandes";
        }

        return "demandes/form";
    }

    /**
     * Traite la création d'une nouvelle demande (F12).
     *
     * @param form               données saisies
     * @param bindingResult      résultat de validation
     * @param model              modèle Thymeleaf en cas d'erreur
     * @param redirectAttributes attributs flash après redirection
     * @return redirection PRG ou retour au formulaire
     */
    @PostMapping("/demandes")
    public String creerDemande(
            @Valid @ModelAttribute("demandeForm") DemandeForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (bindingResult.hasErrors()) {
            try {
                chargerDonneesFormulaireDemande(model);
            } catch (RegleMetierException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return "redirect:/demandes";
            }
            return "demandes/form";
        }

        try {
            demandeService.creerDemande(
                    form.getEntreeFileId(),
                    form.getType(),
                    form.getTaxiRemplacantId(),
                    form.getFileCibleId()
            );
            redirectAttributes.addFlashAttribute(
                    "successMessage", "La demande a été créée avec succès.");
            return "redirect:/demandes";
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (form.getEntreeFileId() != null) {
                redirectAttributes.addAttribute("entreeFileId", form.getEntreeFileId());
            }
            return "redirect:/demandes/nouvelle";
        }
    }

    /**
     * Transmet une demande au responsable de station avec un motif obligatoire (F14).
     *
     * @param form               données de transmission
     * @param bindingResult      résultat de validation
     * @param pageable           pagination courante en cas de retour sur la liste
     * @param model              modèle Thymeleaf
     * @param redirectAttributes attributs flash
     * @return redirection PRG ou retour à la liste avec erreurs
     */
    @PostMapping("/demandes/transmission")
    public String transmettreDemande(
            @Valid @ModelAttribute("transmissionDemandeForm") TransmissionDemandeForm form,
            BindingResult bindingResult,
            @PageableDefault(size = 10) Pageable pageable,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            chargerModeleListeDemandes(pageable, model);
            model.addAttribute("errorMessage", "Veuillez vérifier les informations de transmission.");
            return "demandes/liste";
        }

        try {
            demandeService.transmettreDemande(form.getDemandeId(), form.getMotifTransmission());
            redirectAttributes.addFlashAttribute(
                    "successMessage", "La demande a été transmise au responsable de station.");
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/demandes";
    }

    /**
     * Enregistre la décision (acceptation ou refus) sur une demande (F13).
     *
     * @param form               données de décision
     * @param bindingResult      résultat de validation
     * @param pageable           pagination courante en cas de retour sur la liste
     * @param model              modèle Thymeleaf
     * @param redirectAttributes attributs flash
     * @return redirection PRG ou retour à la liste avec erreurs
     */
    @PostMapping("/demandes/decision")
    public String deciderDemande(
            @Valid @ModelAttribute("decisionDemandeForm") DecisionDemandeForm form,
            BindingResult bindingResult,
            @PageableDefault(size = 10) Pageable pageable,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            chargerModeleListeDemandes(pageable, model);
            model.addAttribute("errorMessage", "Veuillez vérifier les informations de décision.");
            return "demandes/liste";
        }

        boolean accepter = Boolean.TRUE.equals(form.getAccepter());

        try {
            demandeService.deciderDemande(form.getDemandeId(), accepter, form.getMotifDecision());
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    accepter ? "La demande a été acceptée." : "La demande a été refusée."
            );
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/demandes";
    }

    /**
     * Annule une demande EN_ATTENTE créée par le courtier connecté (F16).
     *
     * @param id                 identifiant de la demande
     * @param redirectAttributes attributs flash
     * @return redirection PRG vers {@code /demandes}
     */
    @PostMapping("/demandes/{id}/annuler")
    public String annulerDemande(
            @PathVariable("id") Long id,
            RedirectAttributes redirectAttributes
    ) {
        try {
            demandeService.annulerDemande(id);
            redirectAttributes.addFlashAttribute("successMessage", "La demande a été annulée.");
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/demandes";
    }

    /**
     * Reprend une demande transmise par le délégué connecté tant qu'elle n'est pas décidée (F19).
     *
     * @param id                 identifiant de la demande
     * @param redirectAttributes attributs flash
     * @return redirection PRG vers {@code /demandes}
     */
    @PostMapping("/demandes/{id}/reprendre")
    public String reprendreDemande(
            @PathVariable("id") Long id,
            RedirectAttributes redirectAttributes
    ) {
        try {
            demandeService.reprendreDemande(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "La demande a été reprise et replacée en attente.");
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/demandes";
    }

    private void verifierRoleCourtier() {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        if (utilisateur.getRole() != Role.COURTIER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Accès refusé : cette opération est réservée au courtier."
            );
        }
    }

    private void chargerDonneesFormulaireDemande(Model model) {
        List<FileAttenteVueDTO> files = entreeFileService.consulterFilesDuSecteur();
        model.addAttribute("files", files);
        model.addAttribute("typesDemande", TypeDemande.values());
    }

    private void chargerModeleListeDemandes(Pageable pageable, Model model) {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        Role role = utilisateur.getRole();
        model.addAttribute("roleUtilisateur", role != null ? role.name() : "");
        model.addAttribute("utilisateurConnecteId", utilisateur.getId());

        if (!model.containsAttribute("transmissionDemandeForm")) {
            model.addAttribute("transmissionDemandeForm", new TransmissionDemandeForm());
        }
        if (!model.containsAttribute("decisionDemandeForm")) {
            model.addAttribute("decisionDemandeForm", new DecisionDemandeForm());
        }

        try {
            Page<DemandeSuiviDTO> demandes = demandeService.consulterDemandes(pageable);
            model.addAttribute("demandes", demandes);
        } catch (RegleMetierException ex) {
            model.addAttribute("demandes", Page.empty(pageable));
            model.addAttribute("errorMessage", ex.getMessage());
        }
    }
}
