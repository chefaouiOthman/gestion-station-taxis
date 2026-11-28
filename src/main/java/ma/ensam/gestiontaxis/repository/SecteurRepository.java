package ma.ensam.gestiontaxis.repository;
import ma.ensam.gestiontaxis.entity.Secteur;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SecteurRepository extends JpaRepository<Secteur, Long> {
    List<Secteur> findAllByOrderByNom();
    List<Secteur> findByActifTrueOrderByNom();
    boolean existsByStationIdAndNom(Long stationId, String nom);
    boolean existsByStationIdAndNomAndIdNot(Long stationId, String nom, Long id);
}