package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.service.ParcService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/chauffeurs")
@RequiredArgsConstructor
public class ChauffeurController {

    private final ParcService parcService;

    @GetMapping
    public String listerChauffeurs(Model model) {
        model.addAttribute("chauffeurs", parcService.listerTousLesChauffeurs());
        model.addAttribute("affectationsActives", parcService.getAffectationsActivesParChauffeurId());
        return "chauffeurs/liste";
    }

    @PostMapping
    public String creerChauffeur(@RequestParam String nom,
                                 @RequestParam String prenom,
                                 @RequestParam String carteProfessionnelle,
                                 RedirectAttributes redirectAttributes) {
        parcService.creerChauffeur(nom, prenom, carteProfessionnelle);
        redirectAttributes.addFlashAttribute("successMessage", "Chauffeur enregistré avec succès.");
        return "redirect:/chauffeurs";
    }

    @PostMapping("/{id}/modifier")
    public String modifierChauffeur(@PathVariable Long id,
                                    @RequestParam String nom,
                                    @RequestParam String prenom,
                                    @RequestParam String carteProfessionnelle,
                                    RedirectAttributes redirectAttributes) {
        parcService.modifierChauffeur(id, nom, prenom, carteProfessionnelle);
        redirectAttributes.addFlashAttribute("successMessage", "Chauffeur mis à jour avec succès.");
        return "redirect:/chauffeurs";
    }

    @PostMapping("/{id}/etat")
    public String basculerEtatChauffeur(@PathVariable Long id,
                                        RedirectAttributes redirectAttributes) {
        parcService.basculerEtatChauffeur(id);
        redirectAttributes.addFlashAttribute("successMessage", "Statut du chauffeur mis à jour.");
        return "redirect:/chauffeurs";
    }
}