package ma.ensam.gestiontaxis.service;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.FileAttenteRepository;
import ma.ensam.gestiontaxis.repository.SecteurRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class GestionFileAttenteService {

    private final FileAttenteRepository fileAttenteRepository;
    private final SecteurRepository secteurRepository;
    private final CurrentUserService currentUserService;

    private void verifierResponsableStation() {
        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        if (courant.getRole() != Role.RESPONSABLE_STATION) {
            throw new AccessDeniedException("Accès réservé au responsable de la station.");
        }
    }

    @Transactional(readOnly = true)
    public List<FileAttente> listerToutesLesFiles() {
        verifierResponsableStation();
        List<FileAttente> files = fileAttenteRepository.findAll();
        files.sort(Comparator
                .comparing((FileAttente f) -> f.getSecteur().getNom(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(FileAttente::getDestination, String.CASE_INSENSITIVE_ORDER));
        return files;
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> compterTaxisEnAttenteParFile(List<FileAttente> files) {
        verifierResponsableStation();
        Map<Long, Long> compteurs = new HashMap<>();
        for (FileAttente file : files) {
            long enAttente = file.getEntreesFile().stream()
                    .filter(e -> e.getEtat() == EtatEntree.EN_ATTENTE)
                    .count();
            compteurs.put(file.getId(), enAttente);
        }
        return compteurs;
    }

    @Transactional(readOnly = true)
    public List<Secteur> listerSecteursActifs() {
        verifierResponsableStation();
        return secteurRepository.findAll().stream()
                .filter(Secteur::isActif)
                .sorted(Comparator.comparing(Secteur::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public void creerFile(Long secteurId, String destination) {
        verifierResponsableStation();

        if (secteurId == null) {
            throw new RegleMetierException("Le secteur est obligatoire.");
        }
        if (destination == null || destination.isBlank()) {
            throw new RegleMetierException("La destination est obligatoire.");
        }

        Secteur secteur = secteurRepository.findById(secteurId)
                .orElseThrow(() -> new RegleMetierException("Secteur introuvable."));
        if (!secteur.isActif()) {
            throw new RegleMetierException("Impossible de créer une file dans un secteur désactivé.");
        }

        String destNettoyee = destination.trim();
        boolean doublon = fileAttenteRepository.findAll().stream()
                .anyMatch(f -> f.getSecteur().getId().equals(secteurId)
                        && f.getDestination().equalsIgnoreCase(destNettoyee));
        if (doublon) {
            throw new RegleMetierException("Une file vers cette destination existe déjà dans ce secteur.");
        }

        FileAttente file = new FileAttente();
        file.setSecteur(secteur);
        file.setDestination(destNettoyee);
        file.setActif(true);
        fileAttenteRepository.save(file);
    }

    public void modifierFile(Long id, String destination) {
        verifierResponsableStation();

        if (destination == null || destination.isBlank()) {
            throw new RegleMetierException("La destination est obligatoire.");
        }

        FileAttente file = fileAttenteRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("File d'attente introuvable."));

        String destNettoyee = destination.trim();
        Long secteurId = file.getSecteur().getId();

        boolean doublon = fileAttenteRepository.findAll().stream()
                .anyMatch(f -> !f.getId().equals(id)
                        && f.getSecteur().getId().equals(secteurId)
                        && f.getDestination().equalsIgnoreCase(destNettoyee));
        if (doublon) {
            throw new RegleMetierException("Une autre file vers cette destination existe déjà dans ce secteur.");
        }

        file.setDestination(destNettoyee);
        fileAttenteRepository.save(file);
    }

    public void basculerEtatFile(Long id) {
        verifierResponsableStation();

        FileAttente file = fileAttenteRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("File d'attente introuvable."));

        if (file.isActif()) {
            boolean aDesTaxisEnAttente = file.getEntreesFile().stream()
                    .anyMatch(e -> e.getEtat() == EtatEntree.EN_ATTENTE);
            if (aDesTaxisEnAttente) {
                throw new RegleMetierException("Impossible de désactiver cette file : des taxis sont actuellement en attente.");
            }
        } else {
            if (!file.getSecteur().isActif()) {
                throw new RegleMetierException("Impossible d'activer une file rattachée à un secteur désactivé.");
            }
        }

        file.setActif(!file.isActif());
        fileAttenteRepository.save(file);
    }
}