package ec.edu.espe.isoguia.assessments;

import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.organizations.Organization;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "evaluacion")
public class Assessment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizacion_id", nullable = false)
    private Organization organization;
    @Column(name = "norma_id", nullable = false)
    private Long standardId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluador_id", nullable = false)
    private Usuario evaluator;
    @Column(name = "iniciada_en", nullable = false)
    private Instant startedAt;
    @Column(name = "creado_en", nullable = false)
    private Instant createdAt;
    @Column(name = "actualizado_en", nullable = false)
    private Instant updatedAt;
    // Solo lectura en JPA: la finalización escribe el resultado congelado con SQL (AssessmentService).
    @Column(name = "cerrada_en", insertable = false, updatable = false)
    private Instant finalizedAt;

    protected Assessment() {}
    public Assessment(Organization organization, Long standardId, Usuario evaluator) {
        this.organization=organization; this.standardId=standardId; this.evaluator=evaluator;
    }
    @PrePersist void onCreate() {
        Instant now=Instant.now(); startedAt=now; createdAt=now; updatedAt=now;
    }
    public Long getId() { return id; }
    public Long getStandardId() { return standardId; }
    public Long getEvaluatorId() { return evaluator.getId(); }
    public boolean isFinalized() { return finalizedAt != null; }
}
