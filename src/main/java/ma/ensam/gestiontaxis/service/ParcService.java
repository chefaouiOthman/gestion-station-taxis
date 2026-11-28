package ma.ensam.gestiontaxis.service;

import lombok.RequiredArgsConstructor;
import ma.ensam.gestiontaxis.entity.AffectationChauffeur;
import ma.ensam.gestiontaxis.entity.Chauffeur;
import ma.ensam.gestiontaxis.entity.Taxi;
import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.Role;
import ma.ensam.gestiontaxis.exception.RegleMetierException;
import ma.ensam.gestiontaxis.repository.AffectationChauffeurRepository;
import ma.ensam.gestiontaxis.repository.ChauffeurRepository;
import ma.ensam.gestiontaxis.repository.TaxiRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ParcService {

    private final TaxiRepository taxiRepository;
    private final ChauffeurRepository chauffeurRepository;
    private final AffectationChauffeurRepository affectationChauffeurRepository;
    private final CurrentUserService currentUserService;

    private void verifierResponsableStation() {
        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        if (courant.getRole() != Role.RESPONSABLE_STATION) {
            throw new AccessDeniedException("Activation/désactivation réservée au responsable de la station.");
        }
    }

    private void verifierCourtierOuDelegue() {
        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        if (courant.getRole() != Role.COURTIER && courant.getRole() != Role.DELEGUE) {
            throw new AccessDeniedException("Création réservée au courtier ou au délégué.");
        }
    }

    private void verifierCourtier() {
        Utilisateur courant = currentUserService.getUtilisateurConnecte();
        if (courant.getRole() != Role.COURTIER) {
            throw new AccessDeniedException("Gestion des affectations réservée au courtier.");
        }
    }

    // ==================== TAXIS ====================

    @Transactional(readOnly = true)
    public List<Taxi> listerTousLesTaxis() {
        currentUserService.getUtilisateurConnecte();
        List<Taxi> taxis = taxiRepository.findAll();
        taxis.sort(Comparator.comparing(Taxi::getImmatriculation, String.CASE_INSENSITIVE_ORDER));
        return taxis;
    }

    public void creerTaxi(String immatriculation, Integer capacite) {
        verifierCourtierOuDelegue();

        String immatNettoyee = validerEtNormaliserImmatriculation(immatriculation);
        int cap = validerCapacite(capacite);

        boolean doublon = taxiRepository.findAll().stream()
                .anyMatch(t -> t.getImmatriculation().equalsIgnoreCase(immatNettoyee));
        if (doublon) {
            throw new RegleMetierException("Un taxi avec cette immatriculation existe déjà.");
        }

        Taxi taxi = new Taxi();
        taxi.setImmatriculation(immatNettoyee);
        taxi.setCapacite(cap);
        taxi.setActif(true);
        taxiRepository.save(taxi);
    }

    public void modifierTaxi(Long id, String immatriculation, Integer capacite) {
        currentUserService.getUtilisateurConnecte();

        Taxi taxi = taxiRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Taxi introuvable."));

        String immatNettoyee = validerEtNormaliserImmatriculation(immatriculation);
        int cap = validerCapacite(capacite);

        boolean doublon = taxiRepository.findAll().stream()
                .anyMatch(t -> !t.getId().equals(id) && t.getImmatriculation().equalsIgnoreCase(immatNettoyee));
        if (doublon) {
            throw new RegleMetierException("Un autre taxi porte déjà cette immatriculation.");
        }

        taxi.setImmatriculation(immatNettoyee);
        taxi.setCapacite(cap);
        taxiRepository.save(taxi);
    }

    public void basculerEtatTaxi(Long id) {
        verifierResponsableStation();

        Taxi taxi = taxiRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Taxi introuvable."));

        if (taxi.isActif()) {
            boolean enAttente = taxi.getEntreesFile().stream()
                    .anyMatch(e -> e.getEtat() == EtatEntree.EN_ATTENTE);
            if (enAttente) {
                throw new RegleMetierException("Impossible de désactiver ce taxi : il est actuellement en file d'attente.");
            }
            boolean aChauffeurActif = taxi.getAffectationsChauffeur().stream()
                    .anyMatch(a -> a.getDateFin() == null);
            if (aChauffeurActif) {
                throw new RegleMetierException("Impossible de désactiver ce taxi : clôturez d'abord son affectation chauffeur en cours.");
            }
        }

        taxi.setActif(!taxi.isActif());
        taxiRepository.save(taxi);
    }

    private String validerEtNormaliserImmatriculation(String immatriculation) {
        if (immatriculation == null || immatriculation.isBlank()) {
            throw new RegleMetierException("L'immatriculation est obligatoire.");
        }
        String clean = immatriculation.trim().toUpperCase();
        if (clean.length() > 20) {
            throw new RegleMetierException("L'immatriculation ne doit pas dépasser 20 caractères.");
        }
        return clean;
    }

    private int validerCapacite(Integer capacite) {
        if (capacite == null || capacite < 1 || capacite > 20) {
            throw new RegleMetierException("La capacité doit être comprise entre 1 et 20 places.");
        }
        return capacite;
    }

    // ==================== CHAUFFEURS ====================

    @Transactional(readOnly = true)
    public List<Chauffeur> listerTousLesChauffeurs() {
        currentUserService.getUtilisateurConnecte();
        List<Chauffeur> chauffeurs = chauffeurRepository.findAll();
        chauffeurs.sort(Comparator
                .comparing(Chauffeur::getNom, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Chauffeur::getPrenom, String.CASE_INSENSITIVE_ORDER));
        return chauffeurs;
    }

    @Transactional(readOnly = true)
    public List<Chauffeur> listerChauffeursActifsDisponibles() {
        currentUserService.getUtilisateurConnecte();
        return chauffeurRepository.findAll().stream()
                .filter(Chauffeur::isActif)
                .filter(c -> c.getAffectationsChauffeur().stream().noneMatch(a -> a.getDateFin() == null))
                .sorted(Comparator
                        .comparing(Chauffeur::getNom, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Chauffeur::getPrenom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public void creerChauffeur(String nom, String prenom, String carteProfessionnelle) {
        verifierCourtierOuDelegue();

        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du chauffeur est obligatoire.");
        }
        if (prenom == null || prenom.isBlank()) {
            throw new RegleMetierException("Le prénom du chauffeur est obligatoire.");
        }
        String carteNettoyee = validerEtNormaliserCarte(carteProfessionnelle);

        boolean doublon = chauffeurRepository.findAll().stream()
                .anyMatch(c -> c.getCarteProfessionnelle().equalsIgnoreCase(carteNettoyee));
        if (doublon) {
            throw new RegleMetierException("Un chauffeur avec ce numéro de carte professionnelle existe déjà.");
        }

        Chauffeur chauffeur = new Chauffeur();
        chauffeur.setNom(nom.trim());
        chauffeur.setPrenom(prenom.trim());
        chauffeur.setCarteProfessionnelle(carteNettoyee);
        chauffeur.setActif(true);
        chauffeurRepository.save(chauffeur);
    }

    public void modifierChauffeur(Long id, String nom, String prenom, String carteProfessionnelle) {
        currentUserService.getUtilisateurConnecte();

        Chauffeur chauffeur = chauffeurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Chauffeur introuvable."));

        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du chauffeur est obligatoire.");
        }
        if (prenom == null || prenom.isBlank()) {
            throw new RegleMetierException("Le prénom du chauffeur est obligatoire.");
        }
        String carteNettoyee = validerEtNormaliserCarte(carteProfessionnelle);

        boolean doublon = chauffeurRepository.findAll().stream()
                .anyMatch(c -> !c.getId().equals(id) && c.getCarteProfessionnelle().equalsIgnoreCase(carteNettoyee));
        if (doublon) {
            throw new RegleMetierException("Un autre chauffeur possède déjà cette carte professionnelle.");
        }

        chauffeur.setNom(nom.trim());
        chauffeur.setPrenom(prenom.trim());
        chauffeur.setCarteProfessionnelle(carteNettoyee);
        chauffeurRepository.save(chauffeur);
    }

    public void basculerEtatChauffeur(Long id) {
        verifierResponsableStation();

        Chauffeur chauffeur = chauffeurRepository.findById(id)
                .orElseThrow(() -> new RegleMetierException("Chauffeur introuvable."));

        if (chauffeur.isActif()) {
            boolean estAffecte = chauffeur.getAffectationsChauffeur().stream()
                    .anyMatch(a -> a.getDateFin() == null);
            if (estAffecte) {
                throw new RegleMetierException("Impossible de désactiver ce chauffeur : clôturez d'abord son affectation en cours.");
            }
        }

        chauffeur.setActif(!chauffeur.isActif());
        chauffeurRepository.save(chauffeur);
    }

    private String validerEtNormaliserCarte(String carte) {
        if (carte == null || carte.isBlank()) {
            throw new RegleMetierException("Le numéro de carte professionnelle est obligatoire.");
        }
        String clean = carte.trim().toUpperCase();
        if (clean.length() > 30) {
            throw new RegleMetierException("Le numéro de carte professionnelle ne doit pas dépasser 30 caractères.");
        }
        return clean;
    }

    // ==================== AFFECTATIONS CHAUFFEUR <-> TAXI ====================

    @Transactional(readOnly = true)
    public Map<Long, AffectationChauffeur> getAffectationsActivesParTaxiId() {
        currentUserService.getUtilisateurConnecte();
        Map<Long, AffectationChauffeur> map = new HashMap<>();
        for (AffectationChauffeur aff : affectationChauffeurRepository.findAll()) {
            if (aff.getDateFin() == null) {
                map.put(aff.getTaxi().getId(), aff);
            }
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Map<Long, AffectationChauffeur> getAffectationsActivesParChauffeurId() {
        currentUserService.getUtilisateurConnecte();
        Map<Long, AffectationChauffeur> map = new HashMap<>();
        for (AffectationChauffeur aff : affectationChauffeurRepository.findAll()) {
            if (aff.getDateFin() == null) {
                map.put(aff.getChauffeur().getId(), aff);
            }
        }
        return map;
    }

    @Transactional(readOnly = true)
    public List<AffectationChauffeur> listerHistoriqueAffectations() {
        currentUserService.getUtilisateurConnecte();
        List<AffectationChauffeur> liste = affectationChauffeurRepository.findAll();
        liste.sort(Comparator.comparing(AffectationChauffeur::getDateDebut).reversed());
        return liste;
    }

    public void affecterChauffeur(Long taxiId, Long chauffeurId) {
        verifierCourtier();

        if (taxiId == null || chauffeurId == null) {
            throw new RegleMetierException("Veuillez sélectionner un taxi et un chauffeur.");
        }

        Taxi taxi = taxiRepository.findById(taxiId)
                .orElseThrow(() -> new RegleMetierException("Taxi introuvable."));
        if (!taxi.isActif()) {
            throw new RegleMetierException("Impossible d'affecter un chauffeur à un taxi désactivé.");
        }

        Chauffeur chauffeur = chauffeurRepository.findById(chauffeurId)
                .orElseThrow(() -> new RegleMetierException("Chauffeur introuvable."));
        if (!chauffeur.isActif()) {
            throw new RegleMetierException("Impossible d'affecter un chauffeur désactivé.");
        }

        boolean taxiDejaAffecte = taxi.getAffectationsChauffeur().stream()
                .anyMatch(a -> a.getDateFin() == null);
        if (taxiDejaAffecte) {
            throw new RegleMetierException("Ce taxi a déjà un chauffeur affecté. Clôturez d'abord l'affectation en cours.");
        }

        boolean chauffeurDejaAffecte = chauffeur.getAffectationsChauffeur().stream()
                .anyMatch(a -> a.getDateFin() == null);
        if (chauffeurDejaAffecte) {
            throw new RegleMetierException("Ce chauffeur est déjà affecté à un autre taxi.");
        }

        AffectationChauffeur affectation = new AffectationChauffeur();
        affectation.setTaxi(taxi);
        affectation.setChauffeur(chauffeur);
        affectation.setDateDebut(LocalDateTime.now());
        affectation.setDateFin(null);

        affectationChauffeurRepository.save(affectation);
    }

    public void cloturerAffectation(Long affectationId) {
        verifierCourtier();

        AffectationChauffeur affectation = affectationChauffeurRepository.findById(affectationId)
                .orElseThrow(() -> new RegleMetierException("Affectation introuvable."));

        if (affectation.getDateFin() != null) {
            throw new RegleMetierException("Cette affectation est déjà clôturée.");
        }

        boolean taxiEnAttente = affectation.getTaxi().getEntreesFile().stream()
                .anyMatch(e -> e.getEtat() == EtatEntree.EN_ATTENTE);
        if (taxiEnAttente) {
            throw new RegleMetierException("Impossible de clôturer l'affectation : le taxi est actuellement en file d'attente.");
        }

        affectation.setDateFin(LocalDateTime.now());
        affectationChauffeurRepository.save(affectation);
    }
}