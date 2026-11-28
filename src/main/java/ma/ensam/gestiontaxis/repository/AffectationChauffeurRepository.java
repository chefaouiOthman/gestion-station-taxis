package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.AffectationChauffeur;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link AffectationChauffeur}.
 * <p>
 * Une affectation avec {@code dateFin = null} désigne l'affectation en cours.
 * Ces méthodes permettent de retrouver le chauffeur actuellement affecté à un taxi
 * pour l'affichage (file d'attente, départ) et de charger en groupe les affectations
 * courantes afin d'éviter les requêtes N+1.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG6 : historique des affectations taxi/chauffeur ; au plus une affectation en cours
 *       par taxi (vérifiée également par le service).</li>
 *   <li>RG7 : une arrivée exige une affectation chauffeur en cours pour le taxi.</li>
 *   <li>RG8 : le chauffeur réellement parti est enregistré dans {@code Depart}, pas dans
 *       {@code EntreeFile} ; l'affectation courante est lue via ce repository.</li>
 * </ul>
 */
public interface AffectationChauffeurRepository extends JpaRepository<AffectationChauffeur, Long> {

    /**
     * Retourne l'affectation en cours pour un taxi donné.
     * <p>
     * L'affectation en cours est celle dont {@code dateFin} est {@code null}.
     * L'EntityGraph charge {@code taxi} et {@code chauffeur} pour éviter les requêtes N+1
     * lors de l'affichage du chauffeur d'un taxi en file.
     *
     * @param taxiId identifiant du taxi
     * @return l'affectation courante, ou {@code Optional.empty()} si le taxi n'est pas affecté
     */
    @EntityGraph(attributePaths = {"taxi", "chauffeur"})
    Optional<AffectationChauffeur> findByTaxi_IdAndDateFinIsNull(Long taxiId);

    /**
     * Retourne les affectations en cours pour une collection de taxis.
     * <p>
     * Utilisé pour charger en une seule requête les affectations courantes de tous les taxis
     * affichés dans une file, évitant ainsi les requêtes N+1.
     * L'EntityGraph charge {@code taxi} et {@code chauffeur} pour l'affichage.
     *
     * @param taxiIds collection des identifiants de taxis
     * @return liste des affectations en cours pour ces taxis
     */
    @EntityGraph(attributePaths = {"taxi", "chauffeur"})
    List<AffectationChauffeur> findByTaxi_IdInAndDateFinIsNull(Collection<Long> taxiIds);
}
