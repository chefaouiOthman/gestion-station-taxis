package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.Depart;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link Depart}.
 * <p>
 * La relation {@code Depart.entreeFile} est une {@code @OneToOne} dont la clé étrangère
 * {@code depart.entree_file_id} est obligatoire et unique. Ces méthodes permettent de
 * vérifier l'existence d'un départ et de le récupérer à partir de l'identifiant d'entrée.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG8 : un départ est unique par entrée de file (unicité garantie également par l'index SQL).</li>
 *   <li>RG10 : vérifier si une entrée a déjà un départ enregistré avant d'en créer un nouveau.</li>
 * </ul>
 */
public interface DepartRepository extends JpaRepository<Depart, Long> {

    /**
     * Vérifie si un départ existe déjà pour une entrée de file donnée.
     * Utilisé pour s'assurer qu'un second départ ne peut pas être créé pour la même entrée.
     *
     * @param entreeFileId identifiant de l'entrée de file
     * @return {@code true} si un départ existe pour cette entrée
     */
    boolean existsByEntreeFile_Id(Long entreeFileId);

    /**
     * Retourne le départ associé à une entrée de file.
     * <p>
     * L'EntityGraph charge {@code chauffeur} pour éviter une requête supplémentaire
     * lors de l'affichage du détail d'un départ.
     *
     * @param entreeFileId identifiant de l'entrée de file
     * @return le départ, ou {@code Optional.empty()} si l'entrée n'a pas encore quitté la file
     */
    @EntityGraph(attributePaths = {"chauffeur"})
    Optional<Depart> findByEntreeFile_Id(Long entreeFileId);
}
