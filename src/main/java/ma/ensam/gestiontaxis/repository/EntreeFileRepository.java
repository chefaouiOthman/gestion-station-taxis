package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.EntreeFile;
import ma.ensam.gestiontaxis.entity.FileAttente;
import ma.ensam.gestiontaxis.entity.Taxi;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link EntreeFile}.
 * <p>
 * Fournit les lectures nécessaires à la gestion FIFO des files d'attente :
 * vérification de présence d'un taxi, récupération du premier de file,
 * calcul du prochain ordre et chargement de listes optimisé.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG3–RG5 : un taxi n'a qu'une entrée EN_ATTENTE ; ordre FIFO conservé.</li>
 *   <li>RG8 : le premier de file est celui dont l'ordre est le plus petit parmi EN_ATTENTE.</li>
 *   <li>RG11–RG13 : calcul du prochain ordre lors d'une arrivée ou d'un remplacement.</li>
 * </ul>
 * <p>
 * <strong>Note :</strong> {@code findByTaxi_IdAndEtat} ne doit être appelé par les services
 * qu'avec {@code EtatEntree.EN_ATTENTE}, car un taxi peut avoir plusieurs entrées
 * historiques PARTIE ou SORTIE.
 */
public interface EntreeFileRepository extends JpaRepository<EntreeFile, Long> {

    /**
     * Vérifie si un taxi possède déjà une entrée dans l'état donné.
     * Utilisé pour s'assurer qu'un taxi n'a pas déjà une entrée EN_ATTENTE avant de l'enregistrer.
     *
     * @param taxiId identifiant du taxi
     * @param etat   état à vérifier (EN_ATTENTE en pratique)
     * @return {@code true} si au moins une entrée existe pour ce taxi et cet état
     */
    boolean existsByTaxi_IdAndEtat(Long taxiId, EtatEntree etat);

    /**
     * Retourne l'entrée unique d'un taxi pour l'état donné.
     * À utiliser uniquement avec {@code EtatEntree.EN_ATTENTE}.
     *
     * @param taxiId identifiant du taxi
     * @param etat   état recherché
     * @return l'entrée correspondante, ou {@code Optional.empty()}
     */
    Optional<EntreeFile> findByTaxi_IdAndEtat(Long taxiId, EtatEntree etat);

    /**
     * Retourne toutes les entrées d'une file dans un état donné, triées par ordre croissant.
     * Utilisé pour afficher la file courante (toutes les entrées EN_ATTENTE).
     * <p>
     * L'EntityGraph charge {@code taxi} et {@code fileAttente} pour éviter les requêtes N+1
     * lors de l'affichage de la liste.
     *
     * @param fileId identifiant de la file d'attente
     * @param etat   état à filtrer (EN_ATTENTE pour l'affichage courant)
     * @return liste ordonnée par ordre ascendant
     */
    @EntityGraph(attributePaths = {"taxi", "fileAttente"})
    List<EntreeFile> findByFileAttente_IdAndEtatOrderByOrdreAsc(Long fileId, EtatEntree etat);

    /**
     * Retourne le premier (numéro d'ordre le plus petit) taxi en attente dans une file.
     * Utilisé pour vérifier si un taxi est « premier de file » avant un départ normal.
     *
     * @param fileId identifiant de la file d'attente
     * @param etat   état à filtrer (EN_ATTENTE)
     * @return l'entrée de tête, ou {@code Optional.empty()} si la file est vide
     */
    Optional<EntreeFile> findFirstByFileAttente_IdAndEtatOrderByOrdreAsc(Long fileId, EtatEntree etat);

    /**
     * Retourne le maximum actuel des ordres pour une file et un état donnés.
     * <p>
     * Retourne {@code 0} lorsque la file ne contient aucune entrée dans cet état,
     * ce qui permet au service de calculer le prochain ordre en ajoutant simplement 1.
     * Requête JPQL personnalisée avec {@code COALESCE(MAX(...), 0)}.
     *
     * @param fileId identifiant de la file d'attente
     * @param etat   état à filtrer (EN_ATTENTE pour les arrivées)
     * @return le maximum des ordres, ou 0 si aucune entrée
     */
    @Query("SELECT COALESCE(MAX(e.ordre), 0) FROM EntreeFile e WHERE e.fileAttente.id = :fileId AND e.etat = :etat")
    Integer findMaxOrdreByFileAttenteId(@Param("fileId") Long fileId, @Param("etat") EtatEntree etat);

    /**
     * Retourne toutes les entrées actives (état donné) d'une collection de files, triées par file puis par ordre.
     * <p>
     * Utilisé pour charger en une seule requête les entrées de toutes les files d'un secteur,
     * évitant ainsi N+1 lors de l'affichage de la vue secteur.
     * <p>
     * L'EntityGraph charge {@code taxi} et {@code fileAttente} pour l'affichage.
     *
     * @param fileIds collection des identifiants de files
     * @param etat    état à filtrer
     * @return liste triée par file (id croissant) puis par ordre croissant
     */
    @EntityGraph(attributePaths = {"taxi", "fileAttente"})
    List<EntreeFile> findByFileAttente_IdInAndEtatOrderByFileAttente_IdAscOrdreAsc(Collection<Long> fileIds, EtatEntree etat);
}
