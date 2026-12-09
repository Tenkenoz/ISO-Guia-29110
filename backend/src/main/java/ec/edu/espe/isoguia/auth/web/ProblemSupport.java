package ec.edu.espe.isoguia.auth.web;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public final class ProblemSupport {

    public static final String BASE_TYPE = "https://isoguia.local/errors/";

    private ProblemSupport() {
    }

    public static ProblemDetail of(HttpStatus status, String type, String title, String detail, String instance) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(BASE_TYPE + type));
        problem.setTitle(title);
        problem.setInstance(URI.create(instance == null ? "/" : instance));
        return problem;
    }

    public static ProblemDetail withErrors(HttpStatus status, String type, String title, String detail,
                                           String instance, List<Map<String, Object>> errors) {
        ProblemDetail problem = of(status, type, title, detail, instance);
        if (errors != null && !errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        return problem;
    }
}
