package ma.ensam.gestiontaxis.repository;
import ma.ensam.gestiontaxis.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StationRepository extends JpaRepository<Station, Long> { }
