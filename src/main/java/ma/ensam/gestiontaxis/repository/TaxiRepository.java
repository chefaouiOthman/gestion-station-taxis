package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.Taxi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link Taxi}.
 * <p>
 * Fournit la vérification d'existence et d'activation d'un taxi.
 * La vérification de disponibilité (taxi « libre ») relève de
 * {@link EntreeFileRepository#existsByTaxi_IdAndEtat} et non de ce repository.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG7 : une arrivée exige un taxi actif.</li>
 *   <li>RG23 : désactivation logique plutôt que suppression physique (via le champ {@code actif}).</li>
 * </ul>
 */
public interface TaxiRepository extends JpaRepository<Taxi, Long> {

    /**
     * Retourne un taxi uniquement s'il existe et est actif.
     * <p>
     * Utilisé par le service d'arrivée pour valider qu'un taxi peut entrer dans une file.
     * Ne vérifie pas si le taxi est libre : c'est la responsabilité de
     * {@link EntreeFileRepository#existsByTaxi_IdAndEtat}.
     *
     * @param taxiId identifiant du taxi
     * @return le taxi actif, ou {@code Optional.empty()} s'il n'existe pas ou est désactivé
     */
    Optional<Taxi> findByIdAndActifTrue(Long taxiId);
}
