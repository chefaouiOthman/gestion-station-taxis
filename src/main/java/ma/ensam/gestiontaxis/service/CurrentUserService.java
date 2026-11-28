package ma.ensam.gestiontaxis.service;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.repository.UtilisateurRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UtilisateurRepository utilisateurRepository;

    @Transactional(readOnly = true)
    public Utilisateur getUtilisateurConnecte() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Utilisateur non authentifié.");
        }

        String login = authentication.getName();
        if (login == null || login.isBlank()) {
            throw new AccessDeniedException("Identifiant de connexion invalide.");
        }

        return utilisateurRepository.findByLoginAndActifTrue(login)
                .orElseThrow(() -> new AccessDeniedException("Compte utilisateur introuvable ou inactif."));
    }
}