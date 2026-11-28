package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.service.GestionFileAttenteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/gestion-files")
@RequiredArgsConstructor
public class GestionFileAttenteController {

    private final GestionFileAttenteService gestionFileAttenteService;

    @GetMapping
    public String listerFiles(Model model) {
        List<FileAttente> files = gestionFileAttenteService.listerToutesLesFiles();
        model.addAttribute("files", files);
        model.addAttribute("secteursActifs", gestionFileAttenteService.listerSecteursActifs());
        model.addAttribute("nbTaxisEnAttente", gestionFileAttenteService.compterTaxisEnAttenteParFile(files));
        return "gestion-files/liste";
    }

    @PostMapping
    public String creerFile(@RequestParam Long secteurId,
                            @RequestParam String destination,
                            RedirectAttributes redirectAttributes) {
        gestionFileAttenteService.creerFile(secteurId, destination);
        redirectAttributes.addFlashAttribute("successMessage", "File d'attente créée avec succès.");
        return "redirect:/gestion-files";
    }

    @PostMapping("/{id}/modifier")
    public String modifierFile(@PathVariable Long id,
                               @RequestParam String destination,
                               RedirectAttributes redirectAttributes) {
        gestionFileAttenteService.modifierFile(id, destination);
        redirectAttributes.addFlashAttribute("successMessage", "Destination de la file mise à jour.");
        return "redirect:/gestion-files";
    }

    @PostMapping("/{id}/etat")
    public String basculerEtatFile(@PathVariable Long id,
                                   RedirectAttributes redirectAttributes) {
        gestionFileAttenteService.basculerEtatFile(id);
        redirectAttributes.addFlashAttribute("successMessage", "Statut de la file d'attente mis à jour.");
        return "redirect:/gestion-files";
    }
}