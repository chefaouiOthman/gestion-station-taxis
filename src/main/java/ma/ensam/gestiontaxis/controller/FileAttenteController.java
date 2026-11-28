package ma.ensam.gestiontaxis.controller;

import ma.ensam.gestiontaxis.dto.FileAttenteVueDTO;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import ma.ensam.gestiontaxis.service.EntreeFileService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Controller MVC pour la consultation des files d'attente dans l'ordre FIFO (F10).
 */
@Controller
public class FileAttenteController {

    private final EntreeFileService entreeFileService;
    private final CurrentUserService currentUserService;

    public FileAttenteController(
            EntreeFileService entreeFileService,
            CurrentUserService currentUserService
    ) {
        this.entreeFileService = entreeFileService;
        this.currentUserService = currentUserService;
    }

    /**
     * Affiche les files accessibles à l'utilisateur authentifié selon son rôle.
     *
     * @param model modèle Thymeleaf
     * @return nom de la vue {@code files/liste}
     */
    @GetMapping("/files-attente")
    public String listerFiles(Model model) {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        Role role = utilisateur.getRole();
        model.addAttribute("roleUtilisateur", role != null ? role.name() : "");

        try {
            List<FileAttenteVueDTO> files = switch (role) {
                case COURTIER, DELEGUE -> entreeFileService.consulterFilesDuSecteur();
                case RESPONSABLE_STATION -> entreeFileService.consulterToutesLesFiles();
            };
            model.addAttribute("files", files);
        } catch (RegleMetierException ex) {
            model.addAttribute("files", List.of());
            model.addAttribute("errorMessage", ex.getMessage());
        }

        return "files/liste";
    }
}
