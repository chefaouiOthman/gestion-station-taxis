package ma.ensam.gestiontaxis.controller;

import jakarta.validation.Valid;
import ma.ensam.gestiontaxis.dto.ArriveeForm;
import ma.ensam.gestiontaxis.dto.DepartForm;
import ma.ensam.gestiontaxis.dto.FileAttenteVueDTO;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import ma.ensam.gestiontaxis.service.DepartService;
import ma.ensam.gestiontaxis.service.EntreeFileService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller MVC pour l'enregistrement des arrivées (F9) et des départs (F11).
 */
@Controller
public class EntreeFileController {

    private final EntreeFileService entreeFileService;
    private final DepartService departService;
    private final CurrentUserService currentUserService;

    public EntreeFileController(
            EntreeFileService entreeFileService,
            DepartService departService,
            CurrentUserService currentUserService
    ) {
        this.entreeFileService = entreeFileService;
        this.departService = departService;
        this.currentUserService = currentUserService;
    }

    /**
     * Affiche le formulaire d'enregistrement d'une arrivée (F9).
     *
     * @param fileAttenteId      identifiant optionnel de file pré-sélectionnée
     * @param model              modèle Thymeleaf
     * @param redirectAttributes attributs flash en cas d'erreur d'accès au secteur
     * @return vue {@code entrees/arrivee-form} ou redirection vers {@code /files-attente}
     */
    @GetMapping("/arrivees/nouvelle")
    public String afficherFormulaireArrivee(
            @RequestParam(name = "fileAttenteId", required = false) Long fileAttenteId,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (!model.containsAttribute("arriveeForm")) {
            ArriveeForm form = new ArriveeForm();
            form.setFileAttenteId(fileAttenteId);
            model.addAttribute("arriveeForm", form);
        }

        try {
            chargerFilesDuSecteur(model);
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/files-attente";
        }

        return "entrees/arrivee-form";
    }

    /**
     * Traite la soumission du formulaire d'arrivée (F9).
     *
     * @param form               données saisies
     * @param bindingResult      résultat de la validation Jakarta Bean Validation
     * @param model              modèle Thymeleaf en cas d'erreur de validation
     * @param redirectAttributes attributs flash après redirection
     * @return redirection PRG ou retour au formulaire
     */
    @PostMapping("/arrivees")
    public String enregistrerArrivee(
            @Valid @ModelAttribute("arriveeForm") ArriveeForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (bindingResult.hasErrors()) {
            try {
                chargerFilesDuSecteur(model);
            } catch (RegleMetierException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return "redirect:/files-attente";
            }
            return "entrees/arrivee-form";
        }

        try {
            entreeFileService.enregistrerArrivee(form.getTaxiId(), form.getFileAttenteId());
            redirectAttributes.addFlashAttribute(
                    "successMessage", "L'arrivée du taxi dans la file a été enregistrée.");
            return "redirect:/files-attente";
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (form.getFileAttenteId() != null) {
                redirectAttributes.addAttribute("fileAttenteId", form.getFileAttenteId());
            }
            return "redirect:/arrivees/nouvelle";
        }
    }

    /**
     * Affiche le formulaire d'enregistrement d'un départ (F11).
     *
     * @param entreeFileId       identifiant optionnel de l'entrée pré-sélectionnée
     * @param model              modèle Thymeleaf
     * @param redirectAttributes attributs flash en cas d'erreur
     * @return vue {@code entrees/depart-form} ou redirection vers {@code /files-attente}
     */
    @GetMapping("/departs/nouveau")
    public String afficherFormulaireDepart(
            @RequestParam(name = "entreeFileId", required = false) Long entreeFileId,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (!model.containsAttribute("departForm")) {
            DepartForm form = new DepartForm();
            form.setEntreeFileId(entreeFileId);
            form.setAutoriserDepartNonPlein(Boolean.FALSE);
            model.addAttribute("departForm", form);
        }

        try {
            chargerFilesDuSecteur(model);
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/files-attente";
        }

        return "entrees/depart-form";
    }

    /**
     * Traite la soumission du formulaire de départ (F11).
     *
     * @param form               données saisies
     * @param bindingResult      résultat de la validation Jakarta Bean Validation
     * @param model              modèle Thymeleaf en cas d'erreur de validation
     * @param redirectAttributes attributs flash après redirection
     * @return redirection PRG ou retour au formulaire
     */
    @PostMapping("/departs")
    public String enregistrerDepart(
            @Valid @ModelAttribute("departForm") DepartForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        verifierRoleCourtier();

        if (bindingResult.hasErrors()) {
            try {
                chargerFilesDuSecteur(model);
            } catch (RegleMetierException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
                return "redirect:/files-attente";
            }
            return "entrees/depart-form";
        }

        boolean autoriserNonPlein = Boolean.TRUE.equals(form.getAutoriserDepartNonPlein());

        try {
            departService.enregistrerDepart(
                    form.getEntreeFileId(),
                    form.getPlacesOccupees(),
                    autoriserNonPlein
            );
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Le départ du taxi a été enregistré.");
            return "redirect:/files-attente";
        } catch (RegleMetierException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (form.getEntreeFileId() != null) {
                redirectAttributes.addAttribute("entreeFileId", form.getEntreeFileId());
            }
            return "redirect:/departs/nouveau";
        }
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

    private void chargerFilesDuSecteur(Model model) {
        List<FileAttenteVueDTO> files = entreeFileService.consulterFilesDuSecteur();
        model.addAttribute("files", files);
    }
}
