package ma.ensam.gestiontaxis.service;

import ma.ensam.gestiontaxis.dto.DemandeSuiviDTO;
import ma.ensam.gestiontaxis.entity.AffectationChauffeur;
import ma.ensam.gestiontaxis.entity.Demande;
import ma.ensam.gestiontaxis.entity.EntreeFile;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.entity.Secteur;
import ma.ensam.gestiontaxis.entity.Taxi;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.MotifSortie;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.enums.StatutDemande;
import ma.ensam.gestiontaxis.enums.TypeDemande;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.AffectationChauffeurRepository;
import ma.ensam.gestiontaxis.repository.DemandeRepository;
import ma.ensam.gestiontaxis.repository.EntreeFileRepository;
import ma.ensam.gestiontaxis.repository.FileAttenteRepository;
import ma.ensam.gestiontaxis.repository.TaxiRepository;
import ma.ensam.gestiontaxis.repository.UtilisateurRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service métier pour le cycle de vie complet des demandes (F12, F13, F14, F15, F16, F19).
 */
@Service
public class DemandeService {

    private static final List<StatutDemande> STATUTS_EN_COURS =
            List.of(StatutDemande.EN_ATTENTE, StatutDemande.TRANSMISE);

    private final DemandeRepository demandeRepository;
    private final EntreeFileRepository entreeFileRepository;
    private final TaxiRepository taxiRepository;
    private final FileAttenteRepository fileAttenteRepository;
    private final AffectationChauffeurRepository affectationChauffeurRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CurrentUserService currentUserService;
    private final HistoriqueService historiqueService;

    public DemandeService(
            DemandeRepository demandeRepository,
            EntreeFileRepository entreeFileRepository,
            TaxiRepository taxiRepository,
            FileAttenteRepository fileAttenteRepository,
            AffectationChauffeurRepository affectationChauffeurRepository,
            UtilisateurRepository utilisateurRepository,
            CurrentUserService currentUserService,
            HistoriqueService historiqueService
    ) {
        this.demandeRepository = demandeRepository;
        this.entreeFileRepository = entreeFileRepository;
        this.taxiRepository = taxiRepository;
        this.fileAttenteRepository = fileAttenteRepository;
        this.affectationChauffeurRepository = affectationChauffeurRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.currentUserService = currentUserService;
        this.historiqueService = historiqueService;
    }

    /**
     * Crée une nouvelle demande parmi les cinq types autorisés (F12).
     * Réservé au courtier du secteur de l'entrée.
     *
     * @param entreeFileId     identifiant de l'entrée de file concernée
     * @param type             type de demande
     * @param taxiRemplacantId identifiant du taxi remplaçant (obligatoire uniquement pour REMPLACEMENT_VEHICULE)
     * @param fileCibleId      identifiant de la file cible (obligatoire uniquement pour CHANGEMENT_DESTINATION)
     * @return la demande créée
     */
    @Transactional
    public Demande creerDemande(
            Long entreeFileId,
            TypeDemande type,
            Long taxiRemplacantId,
            Long fileCibleId
    ) {
        if (entreeFileId == null || type == null) {
            throw new RegleMetierException("L'entrée de file et le type de demande sont obligatoires.");
        }

        Utilisateur courtier = currentUserService.getUtilisateurConnecte();
        if (courtier.getRole() != Role.COURTIER) {
            throw new RegleMetierException("Seul un courtier peut créer une demande.");
        }

        Secteur secteurCourtier = exigerSecteur(courtier);
        EntreeFile entreeFile = chargerEntreeEnAttenteDuSecteur(entreeFileId, secteurCourtier.getId());

        if (demandeRepository.existsByEntreeFile_IdAndStatutIn(entreeFileId, STATUTS_EN_COURS)) {
            throw new RegleMetierException(
                    "Une demande en attente ou transmise existe déjà pour cette entrée.");
        }

        Taxi taxiRemplacant = null;
        FileAttente fileCible = null;

        switch (type) {
            case REMPLACEMENT_VEHICULE -> {
                if (taxiRemplacantId == null || fileCibleId != null) {
                    throw new RegleMetierException(
                            "Un remplacement de véhicule exige un taxi remplaçant et aucune file cible.");
                }
                taxiRemplacant = validerTaxiRemplacantCreation(entreeFile, taxiRemplacantId);
            }
            case CHANGEMENT_DESTINATION -> {
                if (fileCibleId == null || taxiRemplacantId != null) {
                    throw new RegleMetierException(
                            "Un changement de destination exige une file cible et aucun taxi remplaçant.");
                }
                fileCible = validerFileCible(entreeFile, fileCibleId, secteurCourtier.getId());
            }
            case EXCEPTION_FIFO, PANNE, PAUSE -> {
                if (taxiRemplacantId != null || fileCibleId != null) {
                    throw new RegleMetierException(
                            "Ce type de demande ne doit comporter ni taxi remplaçant ni file cible.");
                }
            }
        }

        Demande demande = new Demande();
        demande.setEntreeFile(entreeFile);
        demande.setDemandeur(courtier);
        demande.setType(type);
        demande.setStatut(StatutDemande.EN_ATTENTE);
        demande.setDateCreation(LocalDateTime.now());
        demande.setDateDecision(null);
        demande.setDecideur(null);
        demande.setTransmisePar(null);
        demande.setMotifTransmission(null);
        demande.setMotifDecision(null);
        demande.setTaxiRemplacant(taxiRemplacant);
        demande.setFileCible(fileCible);

        Demande demandeEnregistree;
        try {
            demandeEnregistree = demandeRepository.saveAndFlush(demande);
        } catch (DataIntegrityViolationException ex) {
            throw new RegleMetierException(
                    "Conflit d'enregistrement : une demande active existe déjà pour cette entrée.", ex);
        }

        historiqueService.enregistrerOperation(
                TypeOperation.DEMANDE_CREEE,
                courtier,
                secteurCourtier,
                entreeFile,
                demandeEnregistree,
                entreeFile.getTaxi(),
                null,
                type.name(),
                null
        );

        return demandeEnregistree;
    }

    /**
     * Transmet une demande EN_ATTENTE au responsable de station avec un motif obligatoire (F14).
     * Autorisé au délégué du secteur ou au courtier du secteur (délégué indisponible).
     *
     * @param demandeId         identifiant de la demande
     * @param motifTransmission motif obligatoire de la transmission
     */
    @Transactional
    public void transmettreDemande(Long demandeId, String motifTransmission) {
        if (demandeId == null) {
            throw new RegleMetierException("L'identifiant de la demande est obligatoire.");
        }
        if (motifTransmission == null || motifTransmission.isBlank()) {
            throw new RegleMetierException("Le motif de transmission est obligatoire.");
        }

        Utilisateur acteur = currentUserService.getUtilisateurConnecte();
        if (acteur.getRole() != Role.DELEGUE && acteur.getRole() != Role.COURTIER) {
            throw new RegleMetierException(
                    "Seul un délégué ou un courtier peut transmettre une demande.");
        }

        Demande demande = chargerDemande(demandeId);
        if (demande.getStatut() != StatutDemande.EN_ATTENTE) {
            throw new RegleMetierException(
                    "Seule une demande en attente peut être transmise au responsable.");
        }

        Secteur secteurDemande = extraireSecteurDemande(demande);
        Secteur secteurActeur = exigerSecteur(acteur);
        if (!secteurActeur.getId().equals(secteurDemande.getId())) {
            throw new RegleMetierException(
                    "Accès refusé : cette demande n'appartient pas à votre secteur.");
        }

        if (acteur.getRole() == Role.DELEGUE) {
            verifierDelegueUniqueActif(secteurDemande.getId(), acteur);
        }

        String motifNettoye = motifTransmission.trim();
        demande.setStatut(StatutDemande.TRANSMISE);
        demande.setTransmisePar(acteur);
        demande.setMotifTransmission(motifNettoye);
        demande.setDecideur(null);
        demande.setDateDecision(null);

        demandeRepository.save(demande);

        historiqueService.enregistrerOperation(
                TypeOperation.DEMANDE_TRANSMISE,
                acteur,
                secteurDemande,
                demande.getEntreeFile(),
                demande,
                demande.getEntreeFile().getTaxi(),
                StatutDemande.EN_ATTENTE.name(),
                StatutDemande.TRANSMISE.name(),
                motifNettoye
        );
    }

    /**
     * Décide une demande en l'acceptant ou en la refusant (F13).
     * Le délégué décide les demandes EN_ATTENTE de son secteur ; le responsable décide les demandes TRANSMISE.
     *
     * @param demandeId     identifiant de la demande
     * @param accepter      {@code true} pour accepter, {@code false} pour refuser
     * @param motifDecision motif facultatif de décision
     */
    @Transactional
    public void deciderDemande(Long demandeId, boolean accepter, String motifDecision) {
        if (demandeId == null) {
            throw new RegleMetierException("L'identifiant de la demande est obligatoire.");
        }

        Utilisateur decideur = currentUserService.getUtilisateurConnecte();
        Demande demande = chargerDemande(demandeId);
        Secteur secteurDemande = extraireSecteurDemande(demande);
        StatutDemande ancienStatut = demande.getStatut();

        verifierAutorisationDecision(decideur, secteurDemande.getId(), ancienStatut);

        EntreeFile entreeFile = demande.getEntreeFile();
        if (entreeFile.getEtat() != EtatEntree.EN_ATTENTE) {
            throw new RegleMetierException(
                    "Décision impossible : l'entrée de file d'origine n'est plus en attente.");
        }

        LocalDateTime maintenant = LocalDateTime.now();
        String motifNettoye = (motifDecision != null && !motifDecision.isBlank())
                ? motifDecision.trim() : null;

        demande.setDecideur(decideur);
        demande.setDateDecision(maintenant);
        demande.setMotifDecision(motifNettoye);

        if (!accepter) {
            demande.setStatut(StatutDemande.REFUSEE);
            demandeRepository.save(demande);

            historiqueService.enregistrerOperation(
                    TypeOperation.DEMANDE_REFUSEE,
                    decideur,
                    secteurDemande,
                    entreeFile,
                    demande,
                    entreeFile.getTaxi(),
                    ancienStatut.name(),
                    StatutDemande.REFUSEE.name(),
                    motifNettoye
            );
            return;
        }

        demande.setStatut(StatutDemande.ACCEPTEE);
        appliquerAcceptation(demande, entreeFile, secteurDemande, maintenant);
        demandeRepository.save(demande);

        historiqueService.enregistrerOperation(
                TypeOperation.DEMANDE_ACCEPTEE,
                decideur,
                secteurDemande,
                entreeFile,
                demande,
                entreeFile.getTaxi(),
                ancienStatut.name(),
                StatutDemande.ACCEPTEE.name(),
                motifNettoye
        );
    }

    /**
     * Annule une demande encore EN_ATTENTE créée par le courtier connecté (F16).
     *
     * @param demandeId identifiant de la demande
     */
    @Transactional
    public void annulerDemande(Long demandeId) {
        if (demandeId == null) {
            throw new RegleMetierException("L'identifiant de la demande est obligatoire.");
        }

        Utilisateur courtier = currentUserService.getUtilisateurConnecte();
        if (courtier.getRole() != Role.COURTIER) {
            throw new RegleMetierException("Seul un courtier peut annuler sa demande.");
        }

        Secteur secteurCourtier = exigerSecteur(courtier);
        Demande demande = chargerDemande(demandeId);
        Secteur secteurDemande = extraireSecteurDemande(demande);

        if (!secteurCourtier.getId().equals(secteurDemande.getId())) {
            throw new RegleMetierException(
                    "Accès refusé : cette demande n'appartient pas à votre secteur.");
        }

        if (demande.getDemandeur() == null || !demande.getDemandeur().getId().equals(courtier.getId())) {
            throw new RegleMetierException("Vous ne pouvez annuler que vos propres demandes.");
        }

        if (demande.getStatut() != StatutDemande.EN_ATTENTE) {
            throw new RegleMetierException(
                    "Seule une demande encore en attente chez le délégué peut être annulée.");
        }

        demande.setStatut(StatutDemande.ANNULEE);
        demandeRepository.save(demande);

        historiqueService.enregistrerOperation(
                TypeOperation.DEMANDE_ANNULEE,
                courtier,
                secteurDemande,
                demande.getEntreeFile(),
                demande,
                demande.getEntreeFile().getTaxi(),
                StatutDemande.EN_ATTENTE.name(),
                StatutDemande.ANNULEE.name(),
                null
        );
    }

    /**
     * Reprend une demande TRANSMISE par le délégué lui-même tant qu'elle n'est pas décidée (F19).
     *
     * @param demandeId identifiant de la demande
     */
    @Transactional
    public void reprendreDemande(Long demandeId) {
        if (demandeId == null) {
            throw new RegleMetierException("L'identifiant de la demande est obligatoire.");
        }

        Utilisateur delegue = currentUserService.getUtilisateurConnecte();
        if (delegue.getRole() != Role.DELEGUE) {
            throw new RegleMetierException("Seul un délégué peut reprendre une demande transmise.");
        }

        Secteur secteurDelegue = exigerSecteur(delegue);
        Demande demande = chargerDemande(demandeId);
        Secteur secteurDemande = extraireSecteurDemande(demande);

        if (!secteurDelegue.getId().equals(secteurDemande.getId())) {
            throw new RegleMetierException(
                    "Accès refusé : cette demande n'appartient pas à votre secteur.");
        }

        verifierDelegueUniqueActif(secteurDemande.getId(), delegue);

        if (demande.getStatut() != StatutDemande.TRANSMISE) {
            throw new RegleMetierException("Seule une demande transmise non décidée peut être reprise.");
        }

        if (demande.getTransmisePar() == null || !demande.getTransmisePar().getId().equals(delegue.getId())) {
            throw new RegleMetierException(
                    "Vous ne pouvez reprendre qu'une demande que vous avez vous-même transmise.");
        }

        demande.setStatut(StatutDemande.EN_ATTENTE);
        demande.setTransmisePar(null);
        demande.setMotifTransmission(null);
        demande.setDecideur(null);
        demande.setDateDecision(null);

        demandeRepository.save(demande);

        historiqueService.enregistrerOperation(
                TypeOperation.DEMANDE_REPRISE,
                delegue,
                secteurDemande,
                demande.getEntreeFile(),
                demande,
                demande.getEntreeFile().getTaxi(),
                StatutDemande.TRANSMISE.name(),
                StatutDemande.EN_ATTENTE.name(),
                null
        );
    }

    /**
     * Consulte les demandes paginées selon le périmètre de l'utilisateur connecté, avec durée d'attente (F15).
     *
     * @param pageable paramètres de pagination
     * @return page de DTO de suivi des demandes
     */
    @Transactional(readOnly = true)
    public Page<DemandeSuiviDTO> consulterDemandes(Pageable pageable) {
        if (pageable == null) {
            throw new RegleMetierException("Les paramètres de pagination sont obligatoires.");
        }

        Utilisateur utilisateur = currentUserService.getUtilisateurConnecte();
        Page<Demande> pageDemandes = switch (utilisateur.getRole()) {
            case COURTIER -> demandeRepository
                    .findByDemandeur_IdOrderByDateCreationDesc(utilisateur.getId(), pageable);
            case DELEGUE -> {
                Secteur secteur = exigerSecteur(utilisateur);
                yield demandeRepository.findByEntreeFile_FileAttente_Secteur_IdOrderByDateCreationDesc(
                        secteur.getId(), pageable);
            }
            case RESPONSABLE_STATION -> demandeRepository
                    .findByStatutInOrderByDateCreationAsc(STATUTS_EN_COURS, pageable);
        };

        LocalDateTime maintenant = LocalDateTime.now();
        return pageDemandes.map(demande ->
                new DemandeSuiviDTO(demande, calculerDureeAttente(demande, maintenant)));
    }

    private Duration calculerDureeAttente(Demande demande, LocalDateTime maintenant) {
        if (demande.getStatut() == StatutDemande.ANNULEE) {
            return null;
        }
        if (demande.getDateCreation() == null) {
            throw new RegleMetierException("Incohérence de données : date de création manquante sur la demande.");
        }
        return switch (demande.getStatut()) {
            case EN_ATTENTE, TRANSMISE -> Duration.between(demande.getDateCreation(), maintenant);
            case ACCEPTEE, REFUSEE -> {
                if (demande.getDateDecision() == null) {
                    throw new RegleMetierException(
                            "Incohérence de données : date de décision manquante sur une demande décidée.");
                }
                yield Duration.between(demande.getDateCreation(), demande.getDateDecision());
            }
            case ANNULEE -> null;
        };
    }

    private void appliquerAcceptation(
            Demande demande,
            EntreeFile entreeFile,
            Secteur secteurDemande,
            LocalDateTime maintenant
    ) {
        switch (demande.getType()) {
            case PANNE -> {
                entreeFile.setEtat(EtatEntree.SORTIE);
                entreeFile.setMotifSortie(MotifSortie.PANNE);
                entreeFile.setDateSortie(maintenant);
                entreeFileRepository.save(entreeFile);
            }
            case PAUSE -> {
                entreeFile.setEtat(EtatEntree.SORTIE);
                entreeFile.setMotifSortie(MotifSortie.PAUSE);
                entreeFile.setDateSortie(maintenant);
                entreeFileRepository.save(entreeFile);
            }
            case EXCEPTION_FIFO -> {
                // L'entrée reste EN_ATTENTE ; l'acceptation autorisera un départ hors ordre ultérieur.
            }
            case CHANGEMENT_DESTINATION -> appliquerChangementDestination(
                    demande, entreeFile, secteurDemande.getId(), maintenant);
            case REMPLACEMENT_VEHICULE -> appliquerRemplacementVehicule(
                    demande, entreeFile, maintenant);
        }
    }

    private void appliquerChangementDestination(
            Demande demande,
            EntreeFile entreeOrigine,
            Long secteurId,
            LocalDateTime maintenant
    ) {
        FileAttente fileCibleReference = demande.getFileCible();
        if (fileCibleReference == null || fileCibleReference.getId() == null) {
            throw new RegleMetierException("La file cible est manquante sur la demande.");
        }

        FileAttente fileCible = validerFileCible(entreeOrigine, fileCibleReference.getId(), secteurId);
        Taxi taxi = entreeOrigine.getTaxi();
        verifierAffectationChauffeurActive(taxi.getId());

        // Passer l'ancienne entrée à SORTIE et flusher avant de créer la nouvelle (libère taxi_actif).
        entreeOrigine.setEtat(EtatEntree.SORTIE);
        entreeOrigine.setMotifSortie(MotifSortie.CHANGEMENT_DESTINATION);
        entreeOrigine.setDateSortie(maintenant);
        entreeFileRepository.saveAndFlush(entreeOrigine);

        Integer maxOrdre = entreeFileRepository.findMaxOrdreByFileAttenteId(
                fileCible.getId(), EtatEntree.EN_ATTENTE);
        int nouvelOrdre = (maxOrdre != null ? maxOrdre : 0) + 1;

        EntreeFile nouvelleEntree = new EntreeFile();
        nouvelleEntree.setFileAttente(fileCible);
        nouvelleEntree.setTaxi(taxi);
        nouvelleEntree.setOrdre(nouvelOrdre);
        nouvelleEntree.setDateArrivee(maintenant);
        nouvelleEntree.setEtat(EtatEntree.EN_ATTENTE);
        nouvelleEntree.setMotifSortie(null);
        nouvelleEntree.setDateSortie(null);

        try {
            entreeFileRepository.saveAndFlush(nouvelleEntree);
        } catch (DataIntegrityViolationException ex) {
            throw new RegleMetierException(
                    "Conflit d'enregistrement lors du changement de destination.", ex);
        }
    }

    private void appliquerRemplacementVehicule(
            Demande demande,
            EntreeFile entreeOrigine,
            LocalDateTime maintenant
    ) {
        Taxi taxiRemplacantRef = demande.getTaxiRemplacant();
        if (taxiRemplacantRef == null || taxiRemplacantRef.getId() == null) {
            throw new RegleMetierException("Le taxi remplaçant est manquant sur la demande.");
        }

        Taxi taxiRemplacant = validerTaxiRemplacantDecision(entreeOrigine, taxiRemplacantRef.getId());
        Integer ordreConserve = entreeOrigine.getOrdre();
        FileAttente fileOrigine = entreeOrigine.getFileAttente();

        // Passer l'ancienne entrée à SORTIE et flusher avant de réutiliser le même numéro d'ordre.
        entreeOrigine.setEtat(EtatEntree.SORTIE);
        entreeOrigine.setMotifSortie(MotifSortie.REMPLACEMENT);
        entreeOrigine.setDateSortie(maintenant);
        entreeFileRepository.saveAndFlush(entreeOrigine);

        EntreeFile nouvelleEntree = new EntreeFile();
        nouvelleEntree.setFileAttente(fileOrigine);
        nouvelleEntree.setTaxi(taxiRemplacant);
        nouvelleEntree.setOrdre(ordreConserve);
        nouvelleEntree.setDateArrivee(maintenant);
        nouvelleEntree.setEtat(EtatEntree.EN_ATTENTE);
        nouvelleEntree.setMotifSortie(null);
        nouvelleEntree.setDateSortie(null);

        try {
            entreeFileRepository.saveAndFlush(nouvelleEntree);
        } catch (DataIntegrityViolationException ex) {
            throw new RegleMetierException(
                    "Conflit d'enregistrement lors du remplacement du véhicule.", ex);
        }
    }

    private Taxi validerTaxiRemplacantCreation(EntreeFile entreeOrigine, Long taxiRemplacantId) {
        if (entreeOrigine.getTaxi() != null && taxiRemplacantId.equals(entreeOrigine.getTaxi().getId())) {
            throw new RegleMetierException(
                    "Le taxi remplaçant doit être différent du taxi actuellement en file.");
        }

        Taxi taxiRemplacant = taxiRepository.findByIdAndActifTrue(taxiRemplacantId)
                .orElseThrow(() -> new RegleMetierException("Taxi remplaçant introuvable ou inactif."));

        if (entreeFileRepository.existsByTaxi_IdAndEtat(taxiRemplacantId, EtatEntree.EN_ATTENTE)) {
            throw new RegleMetierException("Le taxi remplaçant est déjà en attente dans une file.");
        }

        return taxiRemplacant;
    }

    private Taxi validerTaxiRemplacantDecision(EntreeFile entreeOrigine, Long taxiRemplacantId) {
        Taxi taxiRemplacant = validerTaxiRemplacantCreation(entreeOrigine, taxiRemplacantId);
        verifierAffectationChauffeurActive(taxiRemplacant.getId());
        return taxiRemplacant;
    }

    private void verifierAffectationChauffeurActive(Long taxiId) {
        AffectationChauffeur affectation = affectationChauffeurRepository
                .findByTaxi_IdAndDateFinIsNull(taxiId)
                .orElseThrow(() -> new RegleMetierException(
                        "Le taxi concerné n'a aucune affectation de chauffeur en cours."));

        if (affectation.getChauffeur() == null || !affectation.getChauffeur().isActif()) {
            throw new RegleMetierException(
                    "Le chauffeur actuellement affecté au taxi est inactif.");
        }
    }

    private FileAttente validerFileCible(EntreeFile entreeOrigine, Long fileCibleId, Long secteurId) {
        if (entreeOrigine.getFileAttente() != null && fileCibleId.equals(entreeOrigine.getFileAttente().getId())) {
            throw new RegleMetierException(
                    "La file cible doit être différente de la file d'origine.");
        }

        return fileAttenteRepository.findByIdAndSecteur_IdAndActifTrue(fileCibleId, secteurId)
                .orElseThrow(() -> new RegleMetierException(
                        "File cible introuvable, inactive ou située dans un autre secteur."));
    }

    private void verifierAutorisationDecision(
            Utilisateur decideur,
            Long secteurId,
            StatutDemande statutActuel
    ) {
        if (statutActuel != StatutDemande.EN_ATTENTE && statutActuel != StatutDemande.TRANSMISE) {
            throw new RegleMetierException("Cette demande a déjà été décidée ou annulée.");
        }

        switch (decideur.getRole()) {
            case DELEGUE -> {
                if (statutActuel != StatutDemande.EN_ATTENTE) {
                    throw new RegleMetierException(
                            "Le délégué ne peut décider qu'une demande encore en attente.");
                }
                Secteur secteurDelegue = exigerSecteur(decideur);
                if (!secteurDelegue.getId().equals(secteurId)) {
                    throw new RegleMetierException(
                            "Accès refusé : cette demande n'appartient pas à votre secteur.");
                }
                verifierDelegueUniqueActif(secteurId, decideur);
            }
            case RESPONSABLE_STATION -> {
                if (statutActuel != StatutDemande.TRANSMISE) {
                    throw new RegleMetierException(
                            "Le responsable de station ne peut décider que les demandes transmises.");
                }
            }
            case COURTIER -> throw new RegleMetierException(
                    "Un courtier n'est jamais autorisé à décider une demande.");
        }
    }

    private void verifierDelegueUniqueActif(Long secteurId, Utilisateur delegueConnecte) {
        List<Utilisateur> deleguesActifs = utilisateurRepository
                .findAllBySecteur_IdAndRoleAndActifTrue(secteurId, Role.DELEGUE);

        if (deleguesActifs.isEmpty()) {
            throw new RegleMetierException("Aucun délégué actif n'est configuré pour ce secteur.");
        }
        if (deleguesActifs.size() > 1) {
            throw new RegleMetierException(
                    "Incohérence de données : plusieurs délégués actifs sont configurés pour ce secteur.");
        }
        if (!deleguesActifs.get(0).getId().equals(delegueConnecte.getId())) {
            throw new RegleMetierException(
                    "Accès refusé : vous n'êtes pas le délégué actif de ce secteur.");
        }
    }

    private EntreeFile chargerEntreeEnAttenteDuSecteur(Long entreeFileId, Long secteurId) {
        EntreeFile entreeFile = entreeFileRepository.findById(entreeFileId)
                .orElseThrow(() -> new RegleMetierException("Entrée de file introuvable."));

        if (entreeFile.getEtat() != EtatEntree.EN_ATTENTE) {
            throw new RegleMetierException("Cette entrée de file n'est plus en attente.");
        }

        FileAttente fileAttente = entreeFile.getFileAttente();
        if (fileAttente == null || fileAttente.getSecteur() == null
                || !secteurId.equals(fileAttente.getSecteur().getId())) {
            throw new RegleMetierException(
                    "Accès refusé : cette entrée de file n'appartient pas à votre secteur.");
        }

        return entreeFile;
    }

    private Demande chargerDemande(Long demandeId) {
        return demandeRepository.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande introuvable."));
    }

    private Secteur exigerSecteur(Utilisateur utilisateur) {
        Secteur secteur = utilisateur.getSecteur();
        if (secteur == null || secteur.getId() == null) {
            throw new RegleMetierException("Aucun secteur n'est associé à votre compte.");
        }
        return secteur;
    }

    private Secteur extraireSecteurDemande(Demande demande) {
        EntreeFile entreeFile = demande.getEntreeFile();
        if (entreeFile == null || entreeFile.getFileAttente() == null
                || entreeFile.getFileAttente().getSecteur() == null) {
            throw new RegleMetierException(
                    "Incohérence de données : secteur introuvable pour cette demande.");
        }
        return entreeFile.getFileAttente().getSecteur();
    }
}
