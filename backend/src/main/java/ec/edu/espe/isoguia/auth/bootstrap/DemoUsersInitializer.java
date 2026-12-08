package ec.edu.espe.isoguia.auth.bootstrap;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Usuarios de demostración opt-in. No existe contraseña ni secreto por defecto:
 * requieren AUTH_DEMO_ENABLED=true y AUTH_DEMO_PASSWORD con al menos 12 caracteres.
 */
@Component
@ConditionalOnProperty(name = "app.auth.demo.enabled", havingValue = "true")
public class DemoUsersInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUsersInitializer.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String password;

    public DemoUsersInitializer(UsuarioRepository usuarios,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.auth.demo.password:}") String password) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(password) || password.length() < 12) {
            throw new IllegalStateException(
                    "AUTH_DEMO_ENABLED=true exige AUTH_DEMO_PASSWORD con al menos 12 caracteres.");
        }
        List<UsuarioDemo> demo = List.of(
                new UsuarioDemo("Administrador de demostración", "admin@demo.local", Rol.ADMINISTRADOR),
                new UsuarioDemo("Evaluador de demostración", "evaluador@demo.local", Rol.EVALUADOR),
                new UsuarioDemo("Consultor de demostración", "consultor@demo.local", Rol.CONSULTOR));

        int creados = 0;
        for (UsuarioDemo candidato : demo) {
            if (!usuarios.existePorCorreoNormalizado(candidato.correo())) {
                usuarios.save(new Usuario(candidato.nombre(), candidato.correo(),
                        passwordEncoder.encode(password), candidato.rol(), true));
                creados++;
            }
        }
        log.info("Usuarios de demostración disponibles: {} creados (sin datos personales reales).", creados);
    }

    private record UsuarioDemo(String nombre, String correo, Rol rol) {
    }
}
