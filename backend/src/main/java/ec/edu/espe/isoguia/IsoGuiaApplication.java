package ec.edu.espe.isoguia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * La autenticación es JWT con usuarios propios. Se excluye el usuario en memoria
 * que Spring Boot generaría con una contraseña aleatoria en cada arranque (#52):
 * no se usa, confunde la operación y no debe aparecer en los registros.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class IsoGuiaApplication {

	public static void main(String[] args) {
		SpringApplication.run(IsoGuiaApplication.class, args);
	}

}
