package ec.edu.espe.isoguia.catalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catálogo público de normas; SecurityConfig permite GET sin autenticación. */
@RestController
@RequestMapping("/api/v1/standards")
public class StandardController {

    private final StandardService standards;

    public StandardController(StandardService standards) {
        this.standards = standards;
    }

    @GetMapping("/{standardId}")
    public StandardDetail obtener(@PathVariable Long standardId) {
        return standards.obtenerFicha(standardId);
    }
}
