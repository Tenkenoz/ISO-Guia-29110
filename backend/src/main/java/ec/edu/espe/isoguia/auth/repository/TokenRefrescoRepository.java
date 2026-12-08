package ec.edu.espe.isoguia.auth.repository;

import ec.edu.espe.isoguia.auth.model.TokenRefresco;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TokenRefrescoRepository extends JpaRepository<TokenRefresco, Long> {

    Optional<TokenRefresco> findByTokenHash(String tokenHash);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update TokenRefresco t
               set t.revocadoEn = :ahora, t.reemplazadoPor = :reemplazo
             where t.tokenHash = :hash
               and t.revocadoEn is null
               and t.expiraEn > :ahora
            """)
    int revocarSiActivo(@Param("hash") String hash,
                        @Param("ahora") Instant ahora,
                        @Param("reemplazo") String reemplazo);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update TokenRefresco t
               set t.revocadoEn = :ahora
             where t.tokenHash = :hash
               and t.revocadoEn is null
            """)
    int revocar(@Param("hash") String hash, @Param("ahora") Instant ahora);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update TokenRefresco t
               set t.revocadoEn = :ahora
             where t.tokenHash = :hash
               and t.usuarioId = :usuarioId
               and t.revocadoEn is null
            """)
    int revocarDeUsuario(@Param("hash") String hash,
                         @Param("usuarioId") Long usuarioId,
                         @Param("ahora") Instant ahora);
}
