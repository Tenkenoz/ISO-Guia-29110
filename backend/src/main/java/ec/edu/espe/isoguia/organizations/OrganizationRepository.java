package ec.edu.espe.isoguia.organizations;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    @Query("""
            select o from Organization o
            where (:includeInactive = true or o.active = true)
              and (:q is null or lower(o.name) like lower(concat('%', :q, '%')))
            """)
    Page<Organization> buscar(@Param("q") String q,
                              @Param("includeInactive") boolean includeInactive,
                              Pageable pageable);

    Optional<Organization> findByIdAndActiveTrue(Long id);
}
