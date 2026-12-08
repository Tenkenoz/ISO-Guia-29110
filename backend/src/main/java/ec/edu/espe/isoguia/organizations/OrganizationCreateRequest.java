package ec.edu.espe.isoguia.organizations;

import java.math.BigDecimal;

/** Cuerpo de POST /organizations. teamSize se recibe como BigDecimal para rechazar decimales. */
public record OrganizationCreateRequest(String name, BigDecimal teamSize, TargetProfile targetProfile) {
}
