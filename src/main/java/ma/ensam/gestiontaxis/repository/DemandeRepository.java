package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.Demande;
import ma.ensam.gestiontaxis.enums.StatutDemande;
import ma.ensam.gestiontaxis.enums.TypeDemande;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

/**
 * Repository Spring Data JPA pour l'entité {@link Demande}.
 * <p>
 * Fournit les lectures nécessaires au circuit des demandes : détection de demandes
 * bloquantes, consultation paginée par acteur et décision du responsable.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG14–RG18 : circuit des cinq types de demandes entre courtier, délégué et responsable.</li>
 *   <li>RG19 : au plus une demande EN_ATTENTE ou TRANSMISE par entrée (également protégée
 *       par la colonne calculée {@code entree_en_attente} et son index unique SQL).</li>
 *   <li>RG20 : revalider les conditions lors de la décision.</li>
 *   <li>RG21 : le responsable voit toutes les demandes EN_ATTENTE et TRANSMISE en lecture
 *       seule ; il ne décide que les TRANSMISE.</li>
 * </ul>
 * <p>
 * <strong>Pagination :</strong> les méthodes retournant {@code Page} utilisent {@code Pageable}
 * pour limiter les résultats. Ne pas charger des collections {@code @OneToMany} dans un
 * JOIN FETCH sur une requête paginée (risque de comptage incorrect).
 */
public interface DemandeRepository extends JpaRepository<Demande, Long> {

    /**
     * Vérifie si une demande bloquante existe pour une entrée de file.
     * <p>
     * À appeler avec la collection {@code [EN_ATTENTE, TRANSMISE]} pour détecter la
     * demande bloquant tout départ (RG19).
     *
     * @param entreeFileId identifiant de l'entrée de file
     * @param statuts      collection de statuts bloquants (EN_ATTENTE et TRANSMISE)
     * @return {@code true} si au moins une demande dans l'un de ces statuts existe
     */
    boolean existsByEntreeFile_IdAndStatutIn(Long entreeFileId, Collection<StatutDemande> statuts);

    /**
     * Vérifie si une demande d'un type et statut précis existe pour une entrée de file.
     * <p>
     * Utilisé notamment pour vérifier qu'une demande {@code EXCEPTION_FIFO} au statut
     * {@code ACCEPTEE} est bien présente avant d'autoriser un départ hors ordre (RG10).
     *
     * @param entreeFileId identifiant de l'entrée de file
     * @param type         type de demande recherché
     * @param statut       statut attendu
     * @return {@code true} si la demande correspondante existe
     */
    boolean existsByEntreeFile_IdAndTypeAndStatut(Long entreeFileId, TypeDemande type, StatutDemande statut);

    /**
     * Retourne les demandes créées par un utilisateur donné, triées par date décroissante.
     * <p>
     * Utilisé pour qu'un courtier consulte ses propres demandes (F15).
     * L'EntityGraph charge les associations to-one utiles à l'affichage :
     * le demandeur, le décideur, le transmetteur, l'entrée de file, le taxi associé à l'entrée
     * et le taxi remplaçant.
     *
     * @param demandeurId identifiant de l'utilisateur demandeur
     * @param pageable    paramètres de pagination et de tri
     * @return page de demandes
     */
    @EntityGraph(attributePaths = {
            "demandeur", "decideur", "transmisePar",
            "entreeFile", "entreeFile.fileAttente", "entreeFile.taxi",
            "taxiRemplacant", "fileCible"
    })
    Page<Demande> findByDemandeur_IdOrderByDateCreationDesc(Long demandeurId, Pageable pageable);

    /**
     * Retourne les demandes liées à un secteur, triées par date décroissante.
     * <p>
     * Le chemin {@code entreeFile.fileAttente.secteur.id} permet de filtrer les demandes
     * du périmètre d'un délégué. Utilisé pour F13, F15, F19 dans le secteur (RG14–RG18).
     * L'EntityGraph charge les associations to-one nécessaires à l'affichage.
     *
     * @param secteurId identifiant du secteur
     * @param pageable  paramètres de pagination et de tri
     * @return page de demandes
     */
    @EntityGraph(attributePaths = {
            "demandeur", "decideur", "transmisePar",
            "entreeFile", "entreeFile.fileAttente", "entreeFile.taxi",
            "taxiRemplacant", "fileCible"
    })
    Page<Demande> findByEntreeFile_FileAttente_Secteur_IdOrderByDateCreationDesc(Long secteurId, Pageable pageable);

    /**
     * Retourne les demandes dont le statut appartient à une collection, triées par date croissante.
     * <p>
     * Utilisé par le responsable de station pour voir toutes les demandes EN_ATTENTE et TRANSMISE,
     * et décider uniquement celles au statut TRANSMISE (RG21). Le tri croissant respecte
     * l'antériorité des demandes.
     * L'EntityGraph charge les associations to-one utiles à l'affichage.
     *
     * @param statuts  collection de statuts à inclure (ex. EN_ATTENTE + TRANSMISE)
     * @param pageable paramètres de pagination et de tri
     * @return page de demandes
     */
    @EntityGraph(attributePaths = {
            "demandeur", "decideur", "transmisePar",
            "entreeFile", "entreeFile.fileAttente", "entreeFile.taxi",
            "taxiRemplacant", "fileCible"
    })
    Page<Demande> findByStatutInOrderByDateCreationAsc(Collection<StatutDemande> statuts, Pageable pageable);
}
