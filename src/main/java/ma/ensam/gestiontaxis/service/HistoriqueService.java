package ma.ensam.gestiontaxis.service;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.*;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import ma.ensam.gestiontaxis.repository.HistoriqueRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class HistoriqueService {

    private final HistoriqueRepository repo;

    @Transactional(propagation = Propagation.REQUIRED)
    public void enregistrerOperation(TypeOperation typeOperation,
                                     Utilisateur utilisateur,
                                     Secteur secteur,
                                     EntreeFile entreeFile,
                                     Demande demande,
                                     Taxi taxi,
                                     String ancienneValeur,
                                     String nouvelleValeur,
                                     String motif) {
        Objects.requireNonNull(typeOperation, "Le type d'opération est obligatoire.");
        Objects.requireNonNull(utilisateur, "L'utilisateur auteur est obligatoire.");

        Historique h = new Historique();
        h.setDateHeure(LocalDateTime.now().withNano(0));
        h.setTypeOperation(typeOperation);
        h.setUtilisateur(utilisateur);
        h.setSecteur(secteur);
        h.setEntreeFile(entreeFile);
        h.setDemande(demande);
        h.setTaxi(taxi);
        h.setAncienneValeur(couper(ancienneValeur));
        h.setNouvelleValeur(couper(nouvelleValeur));
        h.setMotif(couper(motif));
        repo.save(h);
    }

    /**
     * Alias compatible avec les appels internes des modules 1, 2 et 3.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void enregistrer(TypeOperation type, Utilisateur auteur, Secteur secteur,
                            EntreeFile entree, Demande demande, Taxi taxi,
                            String ancienneValeur, String nouvelleValeur, String motif) {
        enregistrerOperation(type, auteur, secteur, entree, demande, taxi, ancienneValeur, nouvelleValeur, motif);
    }

    @Transactional(readOnly = true)
    public Page<Historique> consulter(Utilisateur u, Long secteurChoisi, TypeOperation type,
                                      LocalDate du, LocalDate au, int page) {
        if (u.getRole() == Role.COURTIER) {
            throw new AccessDeniedException("Accès à l'historique non autorisé pour un courtier.");
        }

        Long secteurId;
        if (u.getRole() == Role.DELEGUE) {
            if (u.getSecteur() == null) {
                throw new AccessDeniedException("Aucun secteur rattaché à ce délégué.");
            }
            secteurId = u.getSecteur().getId();
        } else {
            secteurId = secteurChoisi;
        }

        List<TypeOperation> types = (type == null) ? List.of(TypeOperation.values()) : List.of(type);
        LocalDateTime debut = (du == null ? LocalDate.of(2000, 1, 1) : du).atStartOfDay();
        LocalDateTime fin = (au == null ? LocalDate.now() : au).plusDays(1).atStartOfDay();
        var pageable = PageRequest.of(Math.max(page, 0), 15);

        return (secteurId == null)
                ? repo.rechercher(types, debut, fin, pageable)
                : repo.rechercherParSecteur(secteurId, types, debut, fin, pageable);
    }

    private String couper(String s) {
        return (s != null && s.length() > 255) ? s.substring(0, 255) : s;
    }
}