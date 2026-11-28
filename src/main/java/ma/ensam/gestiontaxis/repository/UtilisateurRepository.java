package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link Utilisateur}.
 * <p>
 * Fournit les lectures nécessaires à la vérification d'activation d'un utilisateur
 * et à la recherche des délégués actifs d'un secteur.
 * <p>
 * Règles métier soutenues :
 * <ul>
 *   <li>RG14–RG18 : seul le délégué du secteur décide normalement ; le responsable décide
 *       après transmission ; le courtier ne décide jamais.</li>
 *   <li>RG23 : désactivation logique plutôt que suppression physique.</li>
 *   <li>Au plus un délégué actif par secteur, vérifiée par le service à partir du résultat
 *       de {@link #findAllBySecteur_IdAndRoleAndActifTrue} (liste pouvant contenir 0, 1
 *       ou plus d'éléments).</li>
 * </ul>
 * <p>
 * <strong>Important :</strong> {@code actif} désigne l'activation du compte utilisateur,
 * jamais la présence physique. Ne pas détourner ce champ pour indiquer une absence.
 */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /**
     * Retourne un utilisateur uniquement s'il existe et que son compte est actif.
     * Utilisé pour valider qu'un acteur peut effectuer une action.
     *
     * @param utilisateurId identifiant de l'utilisateur
     * @return l'utilisateur actif, ou {@code Optional.empty()}
     */
    Optional<Utilisateur> findByIdAndActifTrue(Long utilisateurId);

    /**
     * Retourne un utilisateur actif à partir de son login d'authentification.
     * Utilisé par {@code CurrentUserService} pour recharger l'utilisateur connecté.
     *
     * @param login login de l'utilisateur
     * @return l'utilisateur actif, ou {@code Optional.empty()}
     */
    Optional<Utilisateur> findByLoginAndActifTrue(String login);

    /**
     * Retourne tous les utilisateurs actifs d'un secteur ayant un rôle précis.
     * <p>
     * La méthode retourne intentionnellement une {@code List} et non un {@code Optional} :
     * le service doit distinguer trois cas :
     * <ul>
     *   <li>liste vide : aucun délégué actif dans ce secteur ;</li>
     *   <li>un seul élément : situation normale ;</li>
     *   <li>plusieurs éléments : anomalie de données à traiter par le service.</li>
     * </ul>
     *
     * @param secteurId identifiant du secteur
     * @param role      rôle recherché (DELEGUE en pratique)
     * @return liste des utilisateurs actifs correspondants (jamais {@code null})
     */
    List<Utilisateur> findAllBySecteur_IdAndRoleAndActifTrue(Long secteurId, Role role);
}
