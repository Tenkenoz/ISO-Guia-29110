package ec.edu.espe.isoguia.catalog;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultas públicas del catálogo de normas. */
@Service
@Transactional(readOnly = true)
public class StandardService {

    private final StandardRepository standards;
    private final StandardRelationRepository relations;

    public StandardService(StandardRepository standards, StandardRelationRepository relations) {
        this.standards = standards;
        this.relations = relations;
    }

    /**
     * Ficha de una norma activa (RF-02, RF-04). Las relacionadas incluyen primero las salientes
     * y luego las entrantes, cada grupo ordenado por código.
     */
    public StandardDetail obtenerFicha(Long standardId) {
        Standard standard = standards.findByIdAndActiveTrue(standardId)
                .orElseThrow(StandardNotFoundException::new);
        return StandardDetail.desde(standard, relacionadas(standard.getId()));
    }

    private List<RelatedStandard> relacionadas(Long standardId) {
        Comparator<StandardRelation> orden = Comparator
                .comparing((StandardRelation r) -> !r.getSource().getId().equals(standardId))
                .thenComparing(r -> otroExtremo(r, standardId).getCode());
        return relations.findActiveByStandard(standardId).stream()
                .sorted(orden)
                .map(r -> aRelacionada(r, standardId))
                .toList();
    }

    private static RelatedStandard aRelacionada(StandardRelation relation, Long standardId) {
        boolean saliente = relation.getSource().getId().equals(standardId);
        Standard otra = otroExtremo(relation, standardId);
        String tipo = saliente ? relation.getType().name() : relation.getType().inverse();
        return new RelatedStandard(otra.getId(), otra.getCode(), otra.getTitle(), tipo, relation.getDescription());
    }

    private static Standard otroExtremo(StandardRelation relation, Long standardId) {
        return relation.getSource().getId().equals(standardId) ? relation.getTarget() : relation.getSource();
    }
}
