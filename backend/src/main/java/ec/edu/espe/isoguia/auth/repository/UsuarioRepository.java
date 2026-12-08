package ec.edu.espe.isoguia.auth.repository;

import ec.edu.espe.isoguia.auth.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Query("select u from Usuario u where lower(u.correo) = lower(:correo)")
    Optional<Usuario> buscarPorCorreoNormalizado(@Param("correo") String correo);

    @Query("select count(u) > 0 from Usuario u where lower(u.correo) = lower(:correo)")
    boolean existePorCorreoNormalizado(@Param("correo") String correo);
}
