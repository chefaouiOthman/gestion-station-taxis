package ma.ensam.gestiontaxis.service;

import ma.ensam.gestiontaxis.dto.FileAttenteVueDTO;
import ma.ensam.gestiontaxis.entity.AffectationChauffeur;
import ma.ensam.gestiontaxis.entity.EntreeFile;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Taxi;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.AffectationChauffeurRepository;
import ma.ensam.gestiontaxis.repository.EntreeFileRepository;
import ma.ensam.gestiontaxis.repository.FileAttenteRepository;
import ma.ensam.gestiontaxis.repository.TaxiRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service métier pour la gestion des arrivées et de la consultation FIFO des files d'attente (F9, F10).
 */
@Service
public class EntreeFileService {

    private final EntreeFileRepository entreeFileRepository;
    private final TaxiRepository taxiRepository;
    private final FileAttenteRepository fileAttenteRepository;
    private final AffectationChauffeurRepository affectationChauffeurRepository;
    private final CurrentUserService currentUserService;
    private final HistoriqueService historiqueService;

    public EntreeFileService(
            EntreeFileRepository entreeFileRepository,
            TaxiRepository taxiRepository,
            FileAttenteRepository fileAttenteRepository,
            AffectationChauffeurRepository affectationChauffeurRepository,
            CurrentUserService currentUserService,
            HistoriqueService historiqueService
    ) {
        this.entreeFileRepository = entreeFileRepository;
        this.taxiRepository = taxiRepository;
        this.fileAttenteRepository = fileAttenteRepository;
        this.affectationChauffeurRepository = affectationChauffeurRepository;
        this.currentUserService = currentUserService;
        this.historiqueService = historiqueService;
    }

    /**
     * Enregistre l'arrivée d'un taxi dans une file d'attente de son secteur (F9).
     *
     * @param taxiId        identifiant du taxi
     * @param fileAttenteId identifiant de la file d'attente cible
     * @return l'entrée de file créée
     */
    @Transactional
    public EntreeFile enregistrerArrivee(Long taxiId, Long fileAttenteId) {
        if (taxiId == null || fileAttenteId == null) {
            throw new RegleMetierException("Le taxi et la file d'attente sont obligatoires.");
        }

        Utilisateur courtier = currentUserService.getUtilisateurConnecte();
        if (courtier.getRole() != Role.COURTIER) {
            throw new RegleMetierException("Seul un courtier peut enregistrer l'arrivée d'un taxi.");
        }

        Secteur secteurCourtier = courtier.getSecteur();
        if (secteurCourtier == null || secteurCourtier.getId() == null) {
            throw new RegleMetierException("Le courtier connecté n'est rattaché à aucun secteur.");
        }

        Taxi taxi = taxiRepository.findByIdAndActifTrue(taxiId)
                .orElseThrow(() -> new RegleMetierException("Taxi introuvable ou inactif."));

        FileAttente fileAttente = fileAttenteRepository
                .findByIdAndSecteur_IdAndActifTrue(fileAttenteId, secteurCourtier.getId())
                .orElseThrow(() -> new RegleMetierException(
                        "File d'attente introuvable, inactive ou hors de votre secteur."));

        if (entreeFileRepository.existsByTaxi_IdAndEtat(taxiId, EtatEntree.EN_ATTENTE)) {
            throw new RegleMetierException("Ce taxi est déjà en attente dans une file.");
        }

        AffectationChauffeur affectation = affectationChauffeurRepository
                .findByTaxi_IdAndDateFinIsNull(taxiId)
                .orElseThrow(() -> new RegleMetierException(
                        "Ce taxi n'a aucune affectation de chauffeur en cours."));

        if (affectation.getChauffeur() == null || !affectation.getChauffeur().isActif()) {
            throw new RegleMetierException("Le chauffeur actuellement affecté à ce taxi est inactif.");
        }

        Integer maxOrdre = entreeFileRepository.findMaxOrdreByFileAttenteId(
                fileAttenteId, EtatEntree.EN_ATTENTE);
        int nouvelOrdre = (maxOrdre != null ? maxOrdre : 0) + 1;

        EntreeFile entree = new EntreeFile();
        entree.setFileAttente(fileAttente);
        entree.setTaxi(taxi);
        entree.setOrdre(nouvelOrdre);
        entree.setDateArrivee(LocalDateTime.now());
        entree.setEtat(EtatEntree.EN_ATTENTE);
        entree.setMotifSortie(null);
        entree.setDateSortie(null);

        EntreeFile entreeEnregistree;
        try {
            entreeEnregistree = entreeFileRepository.saveAndFlush(entree);
        } catch (DataIntegrityViolationException ex) {
            throw new RegleMetierException(
                    "Conflit d'enregistrement : le taxi est déjà en file ou le numéro d'ordre vient d'être attribué.",
                    ex);
        }

        historiqueService.enregistrerOperation(
                TypeOperation.ARRIVEE,
                courtier,
                fileAttente.getSecteur(),
                entreeEnregistree,
                null,
                taxi,
                null,
                "File " + fileAttente.getDestination() + " (ordre " + nouvelOrdre + ")",
                null
        );

        return entreeEnregistree;
    }

    /**
     * Consulte les files actives du secteur de l'utilisateur connecté dans l'ordre FIFO (F10).
     * Réservé au courtier et au délégué.
     *
     * @return liste des vues de files du secteur
     */
    @Transactional(readOnly = true)
    public List<FileAttenteVueDTO> consulterFilesDuSecteur() {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        if (utilisateur.getRole() != Role.COURTIER && utilisateur.getRole() != Role.DELEGUE) {
            throw new RegleMetierException(
                    "Accès refusé : seuls un courtier ou un délégué peuvent consulter les files de leur secteur.");
        }

        Secteur secteur = utilisateur.getSecteur();
        if (secteur == null || secteur.getId() == null) {
            throw new RegleMetierException("Aucun secteur n'est associé à votre compte.");
        }

        List<FileAttente> files = fileAttenteRepository
                .findBySecteur_IdAndActifTrueOrderByDestinationAsc(secteur.getId());
        return construireVuesFiles(files);
    }

    /**
     * Consulte toutes les files actives de la station dans l'ordre FIFO (F10).
     * Réservé au responsable de station.
     *
     * @return liste des vues de toutes les files actives
     */
    @Transactional(readOnly = true)
    public List<FileAttenteVueDTO> consulterToutesLesFiles() {
        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        if (utilisateur.getRole() != Role.RESPONSABLE_STATION) {
            throw new RegleMetierException(
                    "Accès refusé : seul le responsable de station peut consulter toutes les files.");
        }

        List<FileAttente> files = fileAttenteRepository
                .findAllByActifTrueOrderBySecteur_NomAscDestinationAsc();
        return construireVuesFiles(files);
    }

    private List<FileAttenteVueDTO> construireVuesFiles(List<FileAttente> files) {
        if (files.isEmpty()) {
            return List.of();
        }

        List<Long> fileIds = files.stream()
                .map(FileAttente::getId)
                .toList();

        List<EntreeFile> entrees = entreeFileRepository
                .findByFileAttente_IdInAndEtatOrderByFileAttente_IdAscOrdreAsc(
                        fileIds, EtatEntree.EN_ATTENTE);

        Map<Long, List<EntreeFile>> entreesParFile = entrees.stream()
                .collect(Collectors.groupingBy(entree -> entree.getFileAttente().getId()));

        return files.stream()
                .map(file -> new FileAttenteVueDTO(
                        file,
                        entreesParFile.getOrDefault(file.getId(), List.of())))
                .toList();
    }
}
