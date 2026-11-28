package ma.ensam.gestiontaxis.service;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Station;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.SecteurRepository;
import ma.ensam.gestiontaxis.repository.StationRepository;
import ma.ensam.gestiontaxis.repository.UtilisateurRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminService {

    private final StationRepository stationRepository;
    private final SecteurRepository secteurRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    private Utilisateur verifierResponsableStation() {
        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        if (courant.getRole() != Role.RESPONSABLE_STATION) {
            throw new AccessDeniedException("Accès réservé au responsable de la station.");
        }
        return courant;
    }

    // ==================== STATION ====================

    @Transactional(readOnly = true)
    public Station getStationPrincipale() {
        verifierResponsableStation();
        return stationRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucune station configurée en base de données."));
    }

    public void modifierStation(Long id, String nom) {
        verifierResponsableStation();
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom de la station est obligatoire.");
        }
        Station station = stationRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Station introuvable."));
        station.setNom(nom.trim());
        stationRepository.save(station);
    }

    // ==================== SECTEURS ====================

    @Transactional(readOnly = true)
    public List<Secteur> listerSecteurs() {
        verifierResponsableStation();
        return secteurRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Secteur> listerSecteursActifs() {
        verifierResponsableStation();
        return secteurRepository.findAll().stream()
                .filter(Secteur::isActif)
                .toList();
    }

    public void creerSecteur(String nom) {
        verifierResponsableStation();
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du secteur est obligatoire.");
        }
        String nomNettoye = nom.trim();
        Station station = getStationPrincipale();

        boolean existe = secteurRepository.findAll().stream()
                .anyMatch(s -> s.getNom().equalsIgnoreCase(nomNettoye));
        if (existe) {
            throw new RegleMetierException("Un secteur avec ce nom existe déjà.");
        }

        Secteur secteur = new Secteur();
        secteur.setNom(nomNettoye);
        secteur.setActif(true);
        secteur.setStation(station);
        secteurRepository.save(secteur);
    }

    public void modifierSecteur(Long id, String nom) {
        verifierResponsableStation();
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du secteur est obligatoire.");
        }
        String nomNettoye = nom.trim();
        Secteur secteur = secteurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Secteur introuvable."));

        boolean doublon = secteurRepository.findAll().stream()
                .anyMatch(s -> !s.getId().equals(id) && s.getNom().equalsIgnoreCase(nomNettoye));
        if (doublon) {
            throw new RegleMetierException("Un autre secteur porte déjà ce nom.");
        }

        secteur.setNom(nomNettoye);
        secteurRepository.save(secteur);
    }

    public void basculerEtatSecteur(Long id) {
        verifierResponsableStation();
        Secteur secteur = secteurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Secteur introuvable."));
        secteur.setActif(!secteur.isActif());
        secteurRepository.save(secteur);
    }

    // ==================== UTILISATEURS ====================

    @Transactional(readOnly = true)
    public List<Utilisateur> listerUtilisateurs() {
        verifierResponsableStation();
        return utilisateurRepository.findAll();
    }

    public void creerUtilisateur(String nom, String login, String motDePasse, Role role, Long secteurId) {
        verifierResponsableStation();

        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom de l'utilisateur est obligatoire.");
        }
        if (login == null || login.isBlank()) {
            throw new RegleMetierException("Le login est obligatoire.");
        }
        if (motDePasse == null || motDePasse.isBlank()) {
            throw new RegleMetierException("Le mot de passe initial est obligatoire.");
        }
        if (role == null) {
            throw new RegleMetierException("Le rôle est obligatoire.");
        }

        String loginNettoye = login.trim();
        boolean loginExiste = utilisateurRepository.findAll().stream()
                .anyMatch(u -> u.getLogin().equalsIgnoreCase(loginNettoye));
        if (loginExiste) {
            throw new RegleMetierException("Ce login est déjà utilisé par un autre compte.");
        }

        Secteur secteur = resoudreSecteurPourRole(role, secteurId);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(nom.trim());
        utilisateur.setLogin(loginNettoye);
        utilisateur.setMotDePasse(passwordEncoder.encode(motDePasse));
        utilisateur.setRole(role);
        utilisateur.setSecteur(secteur);
        utilisateur.setActif(true);

        utilisateurRepository.save(utilisateur);
    }

    public void modifierUtilisateur(Long id, String nom, String login, String nouveauMotDePasse, Role role, Long secteurId) {
        verifierResponsableStation();

        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Utilisateur introuvable."));

        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom de l'utilisateur est obligatoire.");
        }
        if (login == null || login.isBlank()) {
            throw new RegleMetierException("Le login est obligatoire.");
        }
        if (role == null) {
            throw new RegleMetierException("Le rôle est obligatoire.");
        }

        String loginNettoye = login.trim();
        boolean doublonLogin = utilisateurRepository.findAll().stream()
                .anyMatch(u -> !u.getId().equals(id) && u.getLogin().equalsIgnoreCase(loginNettoye));
        if (doublonLogin) {
            throw new RegleMetierException("Ce login est déjà utilisé par un autre compte.");
        }

        Secteur secteur = resoudreSecteurPourRole(role, secteurId);

        utilisateur.setNom(nom.trim());
        utilisateur.setLogin(loginNettoye);
        utilisateur.setRole(role);
        utilisateur.setSecteur(secteur);

        if (nouveauMotDePasse != null && !nouveauMotDePasse.isBlank()) {
            utilisateur.setMotDePasse(passwordEncoder.encode(nouveauMotDePasse));
        }

        utilisateurRepository.save(utilisateur);
    }

    public void basculerEtatUtilisateur(Long id) {
        Utilisateur courant = verifierResponsableStation();
        if (courant.getId().equals(id)) {
            throw new RegleMetierException("Vous ne pouvez pas désactiver votre propre compte.");
        }
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Utilisateur introuvable."));
        utilisateur.setActif(!utilisateur.isActif());
        utilisateurRepository.save(utilisateur);
    }

    private Secteur resoudreSecteurPourRole(Role role, Long secteurId) {
        if (role == Role.COURTIER || role == Role.DELEGUE) {
            if (secteurId == null) {
                throw new RegleMetierException("Un secteur est obligatoire pour un courtier ou un délégué.");
            }
            Secteur secteur = secteurRepository.findById(secteurId)
                    .orElseThrow(() -> new RegleMetierException("Secteur sélectionné introuvable."));
            if (!secteur.isActif()) {
                throw new RegleMetierException("Impossible d'affecter un utilisateur à un secteur désactivé.");
            }
            return secteur;
        }
        if (secteurId != null) {
            return secteurRepository.findById(secteurId).orElse(null);
        }
        return null;
    }
}