package ec.edu.espe.isoguia.organizations;

import java.util.List;

/** OrganizationPage del contrato: PageMeta + content. */
public record OrganizationPage(
        List<OrganizationDto> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
