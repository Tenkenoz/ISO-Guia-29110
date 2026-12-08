package ec.edu.espe.isoguia.organizations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Organización o proyecto evaluado. La tabla existente usa columnas en español;
 * el contrato HTTP expone nombres camelCase en inglés mediante DTOs.
 */
@Entity
@Table(name = "organizacion")
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 200)
    private String name;

    @Column(name = "num_personas", nullable = false)
    private int teamSize;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil_objetivo", nullable = false, length = 20)
    private TargetProfile targetProfile;

    @Column(name = "activo", nullable = false)
    private boolean active = true;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "creado_en", nullable = false)
    private Instant createdAt;

    @Column(name = "actualizado_en", nullable = false)
    private Instant updatedAt;

    protected Organization() {
    }

    public Organization(String name, int teamSize, TargetProfile targetProfile) {
        this.name = name;
        this.teamSize = teamSize;
        this.targetProfile = targetProfile;
        this.active = true;
    }

    @PrePersist
    void antesDeInsertar() {
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (createdAt == null) {
            createdAt = ahora;
        }
        updatedAt = ahora;
    }

    @PreUpdate
    void antesDeActualizar() {
        updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getTeamSize() {
        return teamSize;
    }

    public void setTeamSize(int teamSize) {
        this.teamSize = teamSize;
    }

    public TargetProfile getTargetProfile() {
        return targetProfile;
    }

    public void setTargetProfile(TargetProfile targetProfile) {
        this.targetProfile = targetProfile;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
