package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.FileAttente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link FileAttente}.
 * <p>
 * Fournit les lectures nécessaires à la gestion des files dans un secteur ou sur toute la station.
 * Les méthodes sectorielles servent aux utilisateurs limités à leur secteur (courtier, délégué) ;
 * la méthode globale sert à la vue du responsable.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG1–RG2 : une destination n'existe qu'une fois par secteur (contrainte SQL) ; on n'accède
 *       qu'aux files actives pour les opérations métier.</li>
 *   <li>RG7 : une arrivée exige une file active dans le secteur de l'utilisateur.</li>
 *   <li>RG13 (changement de destination avec remplacement) : la file cible doit appartenir au même secteur que
 *       la file d'origine, et être active.</li>
 * </ul>
 */
public interface FileAttenteRepository extends JpaRepository<FileAttente, Long> {

    /**
     * Retourne une file active par son identifiant.
     * Utilisé pour valider qu'une file existe et est active avant toute opération.
     *
     * @param fileId identifiant de la file
     * @return la file active, ou {@code Optional.empty()}
     */
    Optional<FileAttente> findByIdAndActifTrue(Long fileId);

    /**
     * Retourne une file active appartenant à un secteur précis.
     * <p>
     * Utilisé pour vérifier qu'une file cible (changement de destination) appartient bien
     * au même secteur que la file d'origine (règle métier commune confirmée par l'équipe).
     *
     * @param fileId    identifiant de la file
     * @param secteurId identifiant du secteur attendu
     * @return la file active dans ce secteur, ou {@code Optional.empty()}
     */
    Optional<FileAttente> findByIdAndSecteur_IdAndActifTrue(Long fileId, Long secteurId);

    /**
     * Retourne toutes les files actives d'un secteur, triées alphabétiquement par destination.
     * <p>
     * Utilisé pour afficher les files disponibles dans le secteur d'un courtier ou d'un délégué.
     * L'EntityGraph charge {@code secteur} pour éviter les requêtes N+1 si l'information du secteur
     * est affichée.
     *
     * @param secteurId identifiant du secteur
     * @return liste triée par destination
     */
    @EntityGraph(attributePaths = {"secteur"})
    List<FileAttente> findBySecteur_IdAndActifTrueOrderByDestinationAsc(Long secteurId);

    /**
     * Retourne toutes les files actives de toute la station, triées par secteur puis par destination.
     * <p>
     * Utilisé par la vue globale du responsable de station pour afficher l'état de toute la station.
     * L'EntityGraph charge {@code secteur} pour éviter les requêtes N+1.
     *
     * @return liste triée par nom de secteur puis par destination
     */
    @EntityGraph(attributePaths = {"secteur"})
    List<FileAttente> findAllByActifTrueOrderBySecteur_NomAscDestinationAsc();
}
