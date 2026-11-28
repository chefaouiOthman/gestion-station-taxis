package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.service.AdminService;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final CurrentUserService currentUserService;

    // ==================== STATION ====================

    @GetMapping("/station")
    public String afficherStation(Model model) {
        model.addAttribute("station", adminService.getStationPrincipale());
        return "admin/station";
    }

    @PostMapping("/station/{id}")
    public String modifierStation(@PathVariable Long id,
                                  @RequestParam String nom,
                                  RedirectAttributes redirectAttributes) {
        adminService.modifierStation(id, nom);
        redirectAttributes.addFlashAttribute("successMessage", "Nom de la station mis à jour avec succès.");
        return "redirect:/admin/station";
    }

    // ==================== SECTEURS ====================

    @GetMapping("/secteurs")
    public String listerSecteurs(Model model) {
        model.addAttribute("station", adminService.getStationPrincipale());
        model.addAttribute("secteurs", adminService.listerSecteurs());
        return "admin/secteurs";
    }

    @PostMapping("/secteurs")
    public String creerSecteur(@RequestParam String nom,
                               RedirectAttributes redirectAttributes) {
        adminService.creerSecteur(nom);
        redirectAttributes.addFlashAttribute("successMessage", "Secteur créé avec succès.");
        return "redirect:/admin/secteurs";
    }

    @PostMapping("/secteurs/{id}/modifier")
    public String modifierSecteur(@PathVariable Long id,
                                  @RequestParam String nom,
                                  RedirectAttributes redirectAttributes) {
        adminService.modifierSecteur(id, nom);
        redirectAttributes.addFlashAttribute("successMessage", "Secteur modifié avec succès.");
        return "redirect:/admin/secteurs";
    }

    @PostMapping("/secteurs/{id}/etat")
    public String basculerEtatSecteur(@PathVariable Long id,
                                      RedirectAttributes redirectAttributes) {
        adminService.basculerEtatSecteur(id);
        redirectAttributes.addFlashAttribute("successMessage", "Statut du secteur mis à jour.");
        return "redirect:/admin/secteurs";
    }

    // ==================== UTILISATEURS ====================

    @GetMapping("/utilisateurs")
    public String listerUtilisateurs(Model model) {
        model.addAttribute("utilisateurs", adminService.listerUtilisateurs());
        model.addAttribute("secteursActifs", adminService.listerSecteursActifs());
        model.addAttribute("roles", Role.values());
        model.addAttribute("utilisateurConnecteId", currentUserService.getUtilisateurConnecte().getId());
        return "admin/utilisateurs";
    }

    @PostMapping("/utilisateurs")
    public String creerUtilisateur(@RequestParam String nom,
                                   @RequestParam String login,
                                   @RequestParam String motDePasse,
                                   @RequestParam Role role,
                                   @RequestParam(required = false) Long secteurId,
                                   RedirectAttributes redirectAttributes) {
        adminService.creerUtilisateur(nom, login, motDePasse, role, secteurId);
        redirectAttributes.addFlashAttribute("successMessage", "Compte utilisateur créé avec succès.");
        return "redirect:/admin/utilisateurs";
    }

    @PostMapping("/utilisateurs/{id}/modifier")
    public String modifierUtilisateur(@PathVariable Long id,
                                      @RequestParam String nom,
                                      @RequestParam String login,
                                      @RequestParam(required = false) String nouveauMotDePasse,
                                      @RequestParam Role role,
                                      @RequestParam(required = false) Long secteurId,
                                      RedirectAttributes redirectAttributes) {
        adminService.modifierUtilisateur(id, nom, login, nouveauMotDePasse, role, secteurId);
        redirectAttributes.addFlashAttribute("successMessage", "Utilisateur mis à jour avec succès.");
        return "redirect:/admin/utilisateurs";
    }

    @PostMapping("/utilisateurs/{id}/etat")
    public String basculerEtatUtilisateur(@PathVariable Long id,
                                          RedirectAttributes redirectAttributes) {
        adminService.basculerEtatUtilisateur(id);
        redirectAttributes.addFlashAttribute("successMessage", "Statut du compte mis à jour.");
        return "redirect:/admin/utilisateurs";
    }
}