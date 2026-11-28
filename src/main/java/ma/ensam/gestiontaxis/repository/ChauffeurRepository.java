package ma.ensam.gestiontaxis.repository;
import ma.ensam.gestiontaxis.entity.Chauffeur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
public interface ChauffeurRepository extends JpaRepository<Chauffeur, Long> {
    boolean existsByCarteProfessionnelle(String carte);
    boolean existsByCarteProfessionnelleAndIdNot(String carte, Long id);

    @Query("""
        select c from Chauffeur c
        where (lower(c.nom) like lower(concat('%', :q, '%'))
            or lower(c.prenom) like lower(concat('%', :q, '%'))
            or lower(c.carteProfessionnelle) like lower(concat('%', :q, '%')))
          and c.actif in :actifs""")
    Page<Chauffeur> rechercher(@Param("q") String q, @Param("actifs") Collection<Boolean> actifs, Pageable pageable);

    /** Chauffeurs actifs sans affectation en cours (donc affectables à un taxi). */
    @Query("""
        select c from Chauffeur c
        where c.actif = true
          and not exists (select a.id from AffectationChauffeur a where a.chauffeur = c and a.dateFin is null)
        order by c.nom, c.prenom""")
    List<Chauffeur> findLibres();
}
