package ec.edu.espe.isoguia.organizations;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationService {

    private static final int NAME_MAX_LENGTH = 200;
    private static final int TEAM_SIZE_MIN = 1;
    private static final int TEAM_SIZE_MAX = 10000;

    private final OrganizationRepository organizations;

    public OrganizationService(OrganizationRepository organizations) {
        this.organizations = organizations;
    }

    @Transactional(readOnly = true)
    public OrganizationPage listar(String q, int page, int size, boolean includeInactive,
                                   AuthenticatedUser usuario) {
        validarPaginacion(page, size);
        if (includeInactive && !esAdministrador(usuario)) {
            throw new OrganizationForbiddenException();
        }
        String busqueda = normalizarBusqueda(q);
        Page<Organization> resultado = organizations.buscar(
                busqueda,
                includeInactive,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id")));
        List<OrganizationDto> contenido = resultado.getContent().stream()
                .map(OrganizationDto::desde)
                .toList();
        return new OrganizationPage(contenido, resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OrganizationDto obtener(Long id, AuthenticatedUser usuario) {
        Organization organization = organizations.findById(id)
                .orElseThrow(OrganizationNotFoundException::new);
        if (!organization.isActive() && !esAdministrador(usuario)) {
            // No revelar la existencia de una organización inactiva a roles no administradores.
            throw new OrganizationNotFoundException();
        }
        return OrganizationDto.desde(organization);
    }

    @Transactional
    public OrganizationDto crear(OrganizationCreateRequest request) {
        String nombre = validarNombre(request.name());
        int teamSize = validarTeamSize(request.teamSize());
        TargetProfile perfil = validarPerfil(request.targetProfile());
        Organization organization = new Organization(nombre, teamSize, perfil);
        organizations.saveAndFlush(organization);
        return OrganizationDto.desde(organization);
    }

    @Transactional
    public OrganizationDto actualizar(Long id, OrganizationUpdateRequest request, AuthenticatedUser usuario) {
        String nombre = validarNombre(request.name());
        int teamSize = validarTeamSize(request.teamSize());
        TargetProfile perfil = validarPerfil(request.targetProfile());

        Organization organization = organizations.findById(id)
                .orElseThrow(OrganizationNotFoundException::new);
        if (!organization.isActive() && !esAdministrador(usuario)) {
            // PUT no debe revelar ni modificar recursos que GET oculta al evaluador.
            throw new OrganizationNotFoundException();
        }
        if (request.version() != null && request.version() != organization.getVersion()) {
            throw new OrganizationConflictException();
        }
        organization.setName(nombre);
        organization.setTeamSize(teamSize);
        organization.setTargetProfile(perfil);
        // El flush fuerza a @Version a detectar una actualización concurrente real.
        organizations.saveAndFlush(organization);
        return OrganizationDto.desde(organization);
    }

    @Transactional
    public void desactivar(Long id) {
        Organization organization = organizations.findById(id)
                .orElseThrow(OrganizationNotFoundException::new);
        if (organization.isActive()) {
            // Baja lógica: nunca se elimina físicamente para conservar el historial de evaluaciones.
            organization.setActive(false);
            organizations.saveAndFlush(organization);
        }
    }

    private void validarPaginacion(int page, int size) {
        List<Map<String, Object>> errores = new ArrayList<>();
        if (page < 0) {
            errores.add(error("page", "La página debe ser mayor o igual a 0."));
        }
        if (size < 1 || size > 100) {
            errores.add(error("size", "El tamaño de página debe estar entre 1 y 100."));
        }
        if (!errores.isEmpty()) {
            throw new OrganizationValidationException("Los parámetros de paginación no son válidos.", errores);
        }
    }

    private String validarNombre(String valor) {
        List<Map<String, Object>> errores = new ArrayList<>();
        String nombre = valor == null ? "" : valor.strip();
        if (nombre.isBlank()) {
            errores.add(error("name", "El nombre es obligatorio."));
        } else if (nombre.length() > NAME_MAX_LENGTH) {
            errores.add(error("name", "El nombre no puede superar los 200 caracteres."));
        }
        if (!errores.isEmpty()) {
            throw new OrganizationValidationException("Los datos enviados no son válidos.", errores);
        }
        return nombre;
    }

    private int validarTeamSize(BigDecimal valor) {
        if (valor == null) {
            throw new OrganizationValidationException("Los datos enviados no son válidos.",
                    List.of(error("teamSize", "El tamaño del equipo es obligatorio.")));
        }
        if (valor.stripTrailingZeros().scale() > 0) {
            throw new OrganizationValidationException("Los datos enviados no son válidos.",
                    List.of(error("teamSize", "El tamaño del equipo debe ser un número entero.")));
        }
        if (valor.compareTo(BigDecimal.valueOf(TEAM_SIZE_MIN)) < 0
                || valor.compareTo(BigDecimal.valueOf(TEAM_SIZE_MAX)) > 0) {
            throw new OrganizationValidationException("Los datos enviados no son válidos.",
                    List.of(error("teamSize", "El tamaño del equipo debe estar entre 1 y 10000.")));
        }
        return valor.intValueExact();
    }

    private TargetProfile validarPerfil(TargetProfile valor) {
        if (valor == null) {
            throw new OrganizationValidationException("Los datos enviados no son válidos.",
                    List.of(error("targetProfile", "El perfil objetivo es obligatorio.")));
        }
        return valor;
    }

    private String normalizarBusqueda(String q) {
        if (q == null) {
            return null;
        }
        String busqueda = q.strip();
        if (busqueda.isEmpty()) {
            return null;
        }
        if (busqueda.length() > 120) {
            throw new OrganizationValidationException("Los parámetros de búsqueda no son válidos.",
                    List.of(error("q", "La búsqueda no puede superar los 120 caracteres.")));
        }
        return busqueda;
    }

    private Map<String, Object> error(String field, String message) {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("field", field);
        detalle.put("message", message);
        return detalle;
    }

    private boolean esAdministrador(AuthenticatedUser usuario) {
        return usuario != null && usuario.getRol() == Rol.ADMINISTRADOR;
    }
}
