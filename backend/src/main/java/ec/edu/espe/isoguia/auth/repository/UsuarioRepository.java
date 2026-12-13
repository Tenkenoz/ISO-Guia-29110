package ec.edu.espe.isoguia.auth.repository;

import ec.edu.espe.isoguia.auth.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Query("select u from Usuario u where lower(u.correo) = lower(:correo)")
    Optional<Usuario> buscarPorCorreoNormalizado(@Param("correo") String correo);

    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    @Query("update Usuario u set u.ultimoAcceso = :ahora where u.id = :id and u.activo = true")
    int actualizarUltimoAccesoSiActivo(@Param("id") Long id, @Param("ahora") java.time.Instant ahora);

    @Query("select count(u) > 0 from Usuario u where lower(u.correo) = lower(:correo)")
    boolean existePorCorreoNormalizado(@Param("correo") String correo);

    @Query("select count(u) > 0 from Usuario u where lower(u.correo) = lower(:correo) and u.id <> :id")
    boolean existePorCorreoNormalizadoYIdDistinto(@Param("correo") String correo, @Param("id") Long id);

    long countByRolAndActivoTrue(ec.edu.espe.isoguia.auth.model.Rol rol);
}
