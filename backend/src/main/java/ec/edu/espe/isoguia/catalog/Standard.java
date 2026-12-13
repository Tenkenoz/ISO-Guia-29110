package ec.edu.espe.isoguia.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Parte de una norma con los datos de su ficha (tabla {@code norma}). La tabla usa columnas
 * en español; el contrato HTTP expone nombres camelCase en inglés mediante DTOs.
 */
@Entity
@Table(name = "norma")
public class Standard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familia_id", nullable = false)
    private Family family;

    @Column(name = "codigo", nullable = false, length = 20)
    private String code;

    @Column(name = "titulo", nullable = false, length = 200)
    private String title;

    @Column(name = "edicion", nullable = false, length = 40)
    private String edition;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private DocumentType documentType;

    @Column(name = "audiencia", nullable = false, columnDefinition = "TEXT")
    private String audience;

    @Column(name = "proposito", nullable = false, columnDefinition = "TEXT")
    private String purpose;

    @Column(name = "introduccion", nullable = false, columnDefinition = "TEXT")
    private String introduction;

    @Column(name = "contenido_resumen", columnDefinition = "TEXT")
    private String contentSummary;

    @Column(name = "enlace_oficial", nullable = false, length = 500)
    private String officialUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_acceso", nullable = false, length = 20)
    private AccessType accessType;

    @Column(name = "fuente_cita", nullable = false, columnDefinition = "TEXT")
    private String sourceCitation;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_fuente", nullable = false, length = 20)
    private SourceStatus sourceStatus;

    @Column(name = "fuente_verificada_en")
    private Instant sourceVerifiedAt;

    @Column(name = "activo", nullable = false)
    private boolean active;

    protected Standard() {
    }

    public Long getId() {
        return id;
    }

    public Family getFamily() {
        return family;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getEdition() {
        return edition;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public String getAudience() {
        return audience;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getIntroduction() {
        return introduction;
    }

    public String getContentSummary() {
        return contentSummary;
    }

    public String getOfficialUrl() {
        return officialUrl;
    }

    public AccessType getAccessType() {
        return accessType;
    }

    public String getSourceCitation() {
        return sourceCitation;
    }

    public SourceStatus getSourceStatus() {
        return sourceStatus;
    }

    public Instant getSourceVerifiedAt() {
        return sourceVerifiedAt;
    }

    public boolean isActive() {
        return active;
    }
}
