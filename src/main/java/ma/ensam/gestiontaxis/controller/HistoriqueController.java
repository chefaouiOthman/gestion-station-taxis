package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.Historique;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import ma.ensam.gestiontaxis.repository.SecteurRepository;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import ma.ensam.gestiontaxis.service.HistoriqueService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/historique")
@RequiredArgsConstructor
public class HistoriqueController {

    private final HistoriqueService historiqueService;
    private final CurrentUserService currentUserService;
    private final SecteurRepository secteurRepository;

    @GetMapping
    public String consulterHistorique(
            @RequestParam(required = false) Long secteurId,
            @RequestParam(required = false) TypeOperation type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        Page<Historique> pageHistorique = historiqueService.consulter(courant, secteurId, type, du, au, page);

        List<Secteur> secteurs = secteurRepository.findAll().stream()
                .sorted(Comparator.comparing(Secteur::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();

        Long secteurEffectif = (courant.getRole() == Role.DELEGUE && courant.getSecteur() != null)
                ? courant.getSecteur().getId()
                : secteurId;

        model.addAttribute("utilisateur", courant);
        model.addAttribute("pageHistorique", pageHistorique);
        model.addAttribute("secteurs", secteurs);
        model.addAttribute("typesOperation", TypeOperation.values());
        model.addAttribute("secteurId", secteurEffectif);
        model.addAttribute("type", type);
        model.addAttribute("du", du);
        model.addAttribute("au", au);

        return "historique/liste";
    }
}