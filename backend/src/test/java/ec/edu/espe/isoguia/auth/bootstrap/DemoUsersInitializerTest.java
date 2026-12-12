package ec.edu.espe.isoguia.auth.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:isoguia-demo;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.auth.demo.enabled=true",
        "app.auth.demo.password=Demo-Clave-123"
})
class DemoUsersInitializerTest {

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void creaUsuariosDemoSoloConBanderaYContrasenaProvista() {
        assertEquals(3, usuarios.count());
        usuarios.buscarPorCorreoNormalizado("admin@demo.local").ifPresent(usuario -> {
            assertEquals(Rol.ADMINISTRADOR, usuario.getRol());
            assertTrue(usuario.isActivo());
            assertTrue(passwordEncoder.matches("Demo-Clave-123", usuario.getContrasenaHash()));
        });
        assertTrue(usuarios.buscarPorCorreoNormalizado("evaluador@demo.local").isPresent());
        assertTrue(usuarios.buscarPorCorreoNormalizado("consultor@demo.local").isPresent());
    }
}
