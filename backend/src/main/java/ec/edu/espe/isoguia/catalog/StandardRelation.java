package ec.edu.espe.isoguia.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Relación dirigida entre dos partes (tabla {@code relacion_norma}): «origen tipo destino».
 * Alimenta las relaciones de la ficha (#15) y del mapa (#12).
 */
@Entity
@Table(name = "relacion_norma")
public class StandardRelation {

    @EmbeddedId
    private StandardRelationId id;

    @MapsId("sourceId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "norma_origen_id", nullable = false)
    private Standard source;

    @MapsId("targetId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "norma_destino_id", nullable = false)
    private Standard target;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 40)
    private RelationType type;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String description;

    protected StandardRelation() {
    }

    public StandardRelationId getId() {
        return id;
    }

    public Standard getSource() {
        return source;
    }

    public Standard getTarget() {
        return target;
    }

    public RelationType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }
}
