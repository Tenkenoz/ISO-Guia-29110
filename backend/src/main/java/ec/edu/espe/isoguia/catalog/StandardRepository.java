package ec.edu.espe.isoguia.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StandardRepository extends JpaRepository<Standard, Long> {

    /** Norma visible en el catálogo público, con su familia ya cargada. */
    @EntityGraph(attributePaths = "family")
    Optional<Standard> findByIdAndActiveTrue(Long id);
}
