package ma.ensam.gestiontaxis.service;

import ma.ensam.gestiontaxis.entity.AffectationChauffeur;
import ma.ensam.gestiontaxis.entity.Chauffeur;
import ma.ensam.gestiontaxis.entity.Depart;
import ma.ensam.gestiontaxis.entity.EntreeFile;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Taxi;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.StatutDemande;
import ma.ensam.gestiontaxis.enums.TypeDemande;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.AffectationChauffeurRepository;
import ma.ensam.gestiontaxis.repository.DemandeRepository;
import ma.ensam.gestiontaxis.repository.DepartRepository;
import ma.ensam.gestiontaxis.repository.EntreeFileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service métier pour l'enregistrement des départs de taxis (F11).
 */
@Service
public class DepartService {

    private static final List<StatutDemande> STATUTS_BLOQUANTS =
            List.of(StatutDemande.EN_ATTENTE, StatutDemande.TRANSMISE);

    private final DepartRepository departRepository;
    private final EntreeFileRepository entreeFileRepository;
    private final DemandeRepository demandeRepository;
    private final AffectationChauffeurRepository affectationChauffeurRepository;
    private final CurrentUserService currentUserService;
    private final HistoriqueService historiqueService;

    public DepartService(
            DepartRepository departRepository,
            EntreeFileRepository entreeFileRepository,
            DemandeRepository demandeRepository,
            AffectationChauffeurRepository affectationChauffeurRepository,
            CurrentUserService currentUserService,
            HistoriqueService historiqueService
    ) {
        this.departRepository = departRepository;
        this.entreeFileRepository = entreeFileRepository;
        this.demandeRepository = demandeRepository;
        this.affectationChauffeurRepository = affectationChauffeurRepository;
        this.currentUserService = currentUserService;
        this.historiqueService = historiqueService;
    }

    /**
     * Enregistre le départ d'un taxi actuellement en attente dans une file (F11).
     *
     * @param entreeFileId            identifiant de l'entrée de file
     * @param placesOccupees          nombre de places occupées au départ (>= 0 et <= capacité)
     * @param autoriserDepartNonPlein autorisation explicite du courtier si le véhicule n'est pas plein
     * @return le départ enregistré
     */
    @Transactional
    public Depart enregistrerDepart(
            Long entreeFileId,
            Integer placesOccupees,
            boolean autoriserDepartNonPlein
    ) {
        if (entreeFileId == null) {
            throw new RegleMetierException("L'entrée de file est obligatoire.");
        }

        Utilisateur courtier = currentUserService.getUtilisateurConnecte();
        if (courtier.getRole() != Role.COURTIER) {
            throw new RegleMetierException("Seul un courtier peut enregistrer un départ.");
        }

        Secteur secteurCourtier = courtier.getSecteur();
        if (secteurCourtier == null || secteurCourtier.getId() == null) {
            throw new RegleMetierException("Le courtier connecté n'est rattaché à aucun secteur.");
        }

        EntreeFile entreeFile = entreeFileRepository.findById(entreeFileId)
                .orElseThrow(() -> new RegleMetierException("Entrée de file introuvable."));

        if (entreeFile.getEtat() != EtatEntree.EN_ATTENTE) {
            throw new RegleMetierException("Ce véhicule n'est plus en attente dans la file.");
        }

        FileAttente fileAttente = entreeFile.getFileAttente();
        if (fileAttente == null || fileAttente.getSecteur() == null
                || !secteurCourtier.getId().equals(fileAttente.getSecteur().getId())) {
            throw new RegleMetierException("Accès refusé : cette entrée n'appartient pas à votre secteur.");
        }

        if (departRepository.existsByEntreeFile_Id(entreeFileId)) {
            throw new RegleMetierException("Un départ est déjà enregistré pour cette entrée.");
        }

        if (demandeRepository.existsByEntreeFile_IdAndStatutIn(entreeFileId, STATUTS_BLOQUANTS)) {
            throw new RegleMetierException(
                    "Départ impossible : une demande en attente ou transmise bloque cette entrée.");
        }

        Taxi taxi = entreeFile.getTaxi();
        if (taxi == null) {
            throw new RegleMetierException("Aucun taxi associé à cette entrée de file.");
        }

        if (placesOccupees == null || placesOccupees < 0) {
            throw new RegleMetierException("Le nombre de places occupées doit être supérieur ou égal à zéro.");
        }

        int capacite = taxi.getCapacite();
        if (placesOccupees > capacite) {
            throw new RegleMetierException(
                    "Le nombre de places occupées (" + placesOccupees
                            + ") dépasse la capacité du taxi (" + capacite + ").");
        }

        boolean complet = (placesOccupees == capacite);
        if (!complet && !autoriserDepartNonPlein) {
            throw new RegleMetierException(
                    "Un départ non plein nécessite l'autorisation explicite du courtier.");
        }

        EntreeFile premiereEntree = entreeFileRepository
                .findFirstByFileAttente_IdAndEtatOrderByOrdreAsc(fileAttente.getId(), EtatEntree.EN_ATTENTE)
                .orElseThrow(() -> new RegleMetierException("Aucune entrée en attente trouvée dans cette file."));

        boolean horsOrdre = !premiereEntree.getId().equals(entreeFile.getId());
        if (horsOrdre && !demandeRepository.existsByEntreeFile_IdAndTypeAndStatut(
                entreeFileId, TypeDemande.EXCEPTION_FIFO, StatutDemande.ACCEPTEE)) {
            throw new RegleMetierException(
                    "Départ hors ordre refusé : aucune demande d'exception FIFO acceptée pour cette entrée.");
        }

        AffectationChauffeur affectation = affectationChauffeurRepository
                .findByTaxi_IdAndDateFinIsNull(taxi.getId())
                .orElseThrow(() -> new RegleMetierException(
                        "Ce taxi n'a aucune affectation de chauffeur en cours."));

        Chauffeur chauffeur = affectation.getChauffeur();
        if (chauffeur == null || !chauffeur.isActif()) {
            throw new RegleMetierException("Le chauffeur actuellement affecté à ce taxi est inactif.");
        }

        LocalDateTime maintenant = LocalDateTime.now();

        Depart depart = new Depart();
        depart.setEntreeFile(entreeFile);
        depart.setChauffeur(chauffeur);
        depart.setDateHeure(maintenant);
        depart.setPlacesOccupees(placesOccupees);
        depart.setComplet(complet);
        depart.setHorsOrdre(horsOrdre);

        Depart departEnregistre;
        try {
            departEnregistre = departRepository.saveAndFlush(depart);
        } catch (DataIntegrityViolationException ex) {
            throw new RegleMetierException(
                    "Conflit d'enregistrement : un départ existe déjà pour cette entrée.", ex);
        }

        entreeFile.setEtat(EtatEntree.PARTIE);
        entreeFile.setDateSortie(maintenant);
        entreeFile.setMotifSortie(null);
        entreeFileRepository.save(entreeFile);

        String motifHistorique = !complet ? "Départ non plein autorisé par le courtier" : null;
        String nouvelleValeur = "Départ " + placesOccupees + "/" + capacite + " places"
                + (horsOrdre ? " (hors ordre)" : "");

        historiqueService.enregistrerOperation(
                TypeOperation.DEPART,
                courtier,
                fileAttente.getSecteur(),
                entreeFile,
                null,
                taxi,
                EtatEntree.EN_ATTENTE.name(),
                nouvelleValeur,
                motifHistorique
        );

        return departEnregistre;
    }
}
