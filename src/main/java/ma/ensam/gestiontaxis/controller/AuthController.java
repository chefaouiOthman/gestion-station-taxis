package ma.ensam.gestiontaxis.controller;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.service.CurrentUserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final CurrentUserService currentUserService;

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/";
        }
        return "login";
    }

    @GetMapping("/")
    public String accueil(Model model) {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        model.addAttribute("utilisateur", utilisateur);
        model.addAttribute("roleUtilisateur", utilisateur.getRole().name());
        return "accueil";
    }
}