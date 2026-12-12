package ec.edu.espe.isoguia.assessments;

import ec.edu.espe.isoguia.auth.model.Usuario;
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
@Table(name = "respuesta")
public class AssessmentAnswer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluacion_id", nullable = false)
    private Assessment assessment;
    @Column(name = "item_id", nullable = false)
    private Long itemId;
    @Column(name = "valor", nullable = false, length = 2)
    private String value;
    @Column(name = "observacion")
    private String observation;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id")
    private Usuario responsible;
    @Column(name = "fecha_respuesta", nullable = false)
    private Instant answeredAt;

    protected AssessmentAnswer() {}
    public AssessmentAnswer(Assessment assessment, Long itemId, String value, String observation, Usuario responsible) {
        this.assessment=assessment; this.itemId=itemId; this.value=value; this.observation=observation; this.responsible=responsible;
    }
    public void update(String value, String observation, Usuario responsible) {
        this.value=value; this.observation=observation; this.responsible=responsible; this.answeredAt=Instant.now();
    }
    @PrePersist void onCreate() { if(answeredAt==null) answeredAt=Instant.now(); }
}
