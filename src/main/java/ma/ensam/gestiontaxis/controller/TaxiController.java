package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.service.ParcService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/taxis")
@RequiredArgsConstructor
public class TaxiController {

    private final ParcService parcService;

    @GetMapping
    public String listerTaxis(Model model) {
        model.addAttribute("taxis", parcService.listerTousLesTaxis());
        model.addAttribute("chauffeursDisponibles", parcService.listerChauffeursActifsDisponibles());
        model.addAttribute("affectationsActives", parcService.getAffectationsActivesParTaxiId());
        model.addAttribute("historiqueAffectations", parcService.listerHistoriqueAffectations());
        return "taxis/liste";
    }

    @PostMapping
    public String creerTaxi(@RequestParam String immatriculation,
                            @RequestParam Integer capacite,
                            RedirectAttributes redirectAttributes) {
        parcService.creerTaxi(immatriculation, capacite);
        redirectAttributes.addFlashAttribute("successMessage", "Taxi enregistré avec succès.");
        return "redirect:/taxis";
    }

    @PostMapping("/{id}/modifier")
    public String modifierTaxi(@PathVariable Long id,
                               @RequestParam String immatriculation,
                               @RequestParam Integer capacite,
                               RedirectAttributes redirectAttributes) {
        parcService.modifierTaxi(id, immatriculation, capacite);
        redirectAttributes.addFlashAttribute("successMessage", "Taxi mis à jour avec succès.");
        return "redirect:/taxis";
    }

    @PostMapping("/{id}/etat")
    public String basculerEtatTaxi(@PathVariable Long id,
                                   RedirectAttributes redirectAttributes) {
        parcService.basculerEtatTaxi(id);
        redirectAttributes.addFlashAttribute("successMessage", "Statut du taxi mis à jour.");
        return "redirect:/taxis";
    }

    @PostMapping("/{id}/chauffeur")
    public String affecterChauffeur(@PathVariable("id") Long taxiId,
                                    @RequestParam Long chauffeurId,
                                    RedirectAttributes redirectAttributes) {
        parcService.affecterChauffeur(taxiId, chauffeurId);
        redirectAttributes.addFlashAttribute("successMessage", "Chauffeur affecté au taxi avec succès.");
        return "redirect:/taxis";
    }

    @PostMapping("/affectations/{affectationId}/cloturer")
    public String cloturerAffectation(@PathVariable Long affectationId,
                                      RedirectAttributes redirectAttributes) {
        parcService.cloturerAffectation(affectationId);
        redirectAttributes.addFlashAttribute("successMessage", "Affectation clôturée.");
        return "redirect:/taxis";
    }
}