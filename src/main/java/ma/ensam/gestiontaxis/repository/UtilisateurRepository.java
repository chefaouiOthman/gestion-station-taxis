package ma.ensam.gestiontaxis.repository;

import ma.ensam.gestiontaxis.entity.Utilisateur;
import ma.ensam.gestiontaxis.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    // Méthodes d'Othman (Modules 4 & 5 + Socle)

    Optional<Utilisateur> findByIdAndActifTrue(Long utilisateurId);

    Optional<Utilisateur> findByLoginAndActifTrue(String login);

    List<Utilisateur> findAllBySecteur_IdAndRoleAndActifTrue(Long secteurId, Role role);

    // Mes méthodes (Module 1 : Gestion des comptes)

    Optional<Utilisateur> findByLogin(String login);

    boolean existsByLogin(String login);

    boolean existsByLoginAndIdNot(String login, Long id);

    boolean existsBySecteurIdAndActifTrue(Long secteurId);

    boolean existsBySecteurIdAndRoleAndActifTrue(Long secteurId, Role role);

    boolean existsBySecteurIdAndRoleAndActifTrueAndIdNot(Long secteurId, Role role, Long id);

    @Query("select u from Utilisateur u left join fetch u.secteur order by u.role, u.nom")
    List<Utilisateur> findAllAvecSecteur();
}