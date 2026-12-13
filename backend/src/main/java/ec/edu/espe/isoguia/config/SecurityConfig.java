package ec.edu.espe.isoguia.config;

import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.JwtAuthenticationFilter;
import ec.edu.espe.isoguia.auth.security.JwtService;
import ec.edu.espe.isoguia.auth.security.OriginValidationFilter;
import ec.edu.espe.isoguia.auth.web.SecurityErrorWriter;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final Set<String> origenesPermitidos;

    public SecurityConfig(@Value("${app.cors-allowed-origins:http://localhost:5173}") String origenes) {
        this.origenesPermitidos = new LinkedHashSet<>(Arrays.stream(origenes.split(","))
                .map(String::trim)
                .filter(valor -> !valor.isEmpty())
                .toList());
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            JwtAuthenticationFilter jwtAuthenticationFilter,
                                            OriginValidationFilter originValidationFilter,
                                            SecurityErrorWriter errorWriter) throws Exception {
        return http
                // API stateless con Bearer; la cookie de refresh se protege con
                // SameSite=Strict y validación exacta de Origin en OriginValidationFilter.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handlers -> handlers
                        .authenticationEntryPoint((request, response, ex) ->
                                errorWriter.unauthorized(response, request.getRequestURI()))
                        .accessDeniedHandler((request, response, ex) ->
                                errorWriter.forbidden(response, request.getRequestURI())))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                        // Administración: solo rol ADMINISTRADOR. La protección del
                        // servidor es la autoridad; la UI no sustituye este control.
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMINISTRADOR")
                        // Catálogo público de solo lectura acordado; las rutas futuras
                        // de escritura quedan denegadas hasta que exista su módulo.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/families",
                                "/api/v1/catalog/map",
                                "/api/v1/standards",
                                "/api/v1/standards/*",
                                "/api/v1/standards/*/checklist").permitAll()
                        .requestMatchers("/api/v1/auth/logout", "/api/v1/auth/me").authenticated()
                        // Organizaciones: lectura autenticada; escritura según rol.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/organizations",
                                "/api/v1/organizations/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/organizations")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/organizations/*")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/organizations/*")
                        .hasRole("ADMINISTRADOR")
                        // Métricas y brechas: consulta para los tres roles; el servicio
                        // restringe al evaluador a sus propias evaluaciones.
                        // Historial y comparación (RF-14): misma regla de consulta.
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/assessments/*/metrics",
                                "/api/v1/assessments/*/gaps",
                                "/api/v1/assessments/history",
                                "/api/v1/assessments/compare")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR", "CONSULTOR")
                        // Exportación: el consultor no puede exportar.
                        .requestMatchers(HttpMethod.GET, "/api/v1/assessments/*/report")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR")
                        .requestMatchers("/api/v1/evidences/**")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/dashboard")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR", "CONSULTOR")
                        .requestMatchers("/api/v1/assessments", "/api/v1/assessments/**")
                        .hasAnyRole("ADMINISTRADOR", "EVALUADOR")
                        .anyRequest().denyAll())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(originValidationFilter, JwtAuthenticationFilter.class)
                .build();
    }

    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarios) {
        return new JwtAuthenticationFilter(jwtService, usuarios);
    }

    @Bean
    OriginValidationFilter originValidationFilter(SecurityErrorWriter errorWriter) {
        return new OriginValidationFilter(origenesPermitidos, errorWriter);
    }

    @Bean
    JwtService jwtService(@Value("${app.security.jwt.secret:}") String secret,
                          @Value("${app.security.jwt.issuer:iso-guia}") String issuer,
                          @Value("${app.security.jwt.access-token-ttl:PT30M}") Duration accessTtl,
                          Clock clock) {
        return new JwtService(secret, issuer, accessTtl, clock);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
