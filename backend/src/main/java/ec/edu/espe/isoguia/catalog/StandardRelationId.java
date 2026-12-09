package ec.edu.espe.isoguia.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/** Clave compuesta de {@code relacion_norma}: una sola relación por par origen-destino. */
@Embeddable
public class StandardRelationId implements Serializable {

    @Column(name = "norma_origen_id", nullable = false)
    private Long sourceId;

    @Column(name = "norma_destino_id", nullable = false)
    private Long targetId;

    protected StandardRelationId() {
    }

    public StandardRelationId(Long sourceId, Long targetId) {
        this.sourceId = sourceId;
        this.targetId = targetId;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public Long getTargetId() {
        return targetId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StandardRelationId that)) {
            return false;
        }
        return Objects.equals(sourceId, that.sourceId) && Objects.equals(targetId, that.targetId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceId, targetId);
    }
}
