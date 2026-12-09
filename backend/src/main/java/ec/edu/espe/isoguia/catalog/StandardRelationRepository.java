package ec.edu.espe.isoguia.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StandardRelationRepository extends JpaRepository<StandardRelation, StandardRelationId> {

    /**
     * Relaciones salientes y entrantes de una norma en las que ambos extremos están activos;
     * una norma desactivada no aparece como relacionada en el catálogo público.
     */
    @Query("""
            select r from StandardRelation r
            join fetch r.source s
            join fetch r.target t
            where (s.id = :standardId or t.id = :standardId)
              and s.active = true and t.active = true
            """)
    List<StandardRelation> findActiveByStandard(@Param("standardId") Long standardId);
}
