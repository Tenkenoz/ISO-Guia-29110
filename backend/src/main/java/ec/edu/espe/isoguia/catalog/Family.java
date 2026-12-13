package ec.edu.espe.isoguia.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Familia de normas (tabla {@code familia}). Base compartida de solo lectura del catálogo
 * para la biblioteca y el mapa (#12) y la ficha (#15); la escritura llega con la administración.
 */
@Entity
@Table(name = "familia")
public class Family {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo", nullable = false, length = 30)
    private String code;

    @Column(name = "nombre", nullable = false, length = 120)
    private String name;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String description;

    protected Family() {
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
