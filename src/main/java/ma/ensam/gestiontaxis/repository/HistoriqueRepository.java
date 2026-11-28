package ma.ensam.gestiontaxis.repository;
import ma.ensam.gestiontaxis.entity.Historique;
import ma.ensam.gestiontaxis.enums.TypeOperation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
public interface HistoriqueRepository extends JpaRepository<Historique, Long> {

    @EntityGraph(attributePaths = {"utilisateur", "secteur", "taxi"})
    @Query("""
        select h from Historique h
        where h.typeOperation in :types and h.dateHeure >= :debut and h.dateHeure < :fin
        order by h.dateHeure desc, h.id desc""")
    Page<Historique> rechercher(@Param("types") Collection<TypeOperation> types,
                                @Param("debut") LocalDateTime debut,
                                @Param("fin") LocalDateTime fin, Pageable pageable);

    @EntityGraph(attributePaths = {"utilisateur", "secteur", "taxi"})
    @Query("""
        select h from Historique h
        where h.secteur.id = :secteurId
          and h.typeOperation in :types and h.dateHeure >= :debut and h.dateHeure < :fin
        order by h.dateHeure desc, h.id desc""")
    Page<Historique> rechercherParSecteur(@Param("secteurId") Long secteurId,
                                          @Param("types") Collection<TypeOperation> types,
                                          @Param("debut") LocalDateTime debut,
                                          @Param("fin") LocalDateTime fin, Pageable pageable);
}