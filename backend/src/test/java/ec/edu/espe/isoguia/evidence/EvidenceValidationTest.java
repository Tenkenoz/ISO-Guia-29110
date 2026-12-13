package ec.edu.espe.isoguia.evidence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class EvidenceValidationTest {
    @Test void acceptsOnlyPublicHttpsLinksWithoutCredentialsOrLocalHosts() {
        assertEquals("https://example.com/acta", EvidenceService.validateLink(" https://example.com/acta "));
        assertThrows(ResponseStatusException.class, () -> EvidenceService.validateLink("http://example.com"));
        assertThrows(ResponseStatusException.class, () -> EvidenceService.validateLink("https://user:pass@example.com"));
        assertThrows(ResponseStatusException.class, () -> EvidenceService.validateLink("https://localhost/private"));
        assertThrows(ResponseStatusException.class, () -> EvidenceService.validateLink("https://127.0.0.1/private"));
        assertThrows(ResponseStatusException.class, () -> EvidenceService.validateLink("file:///etc/passwd"));
        assertThrows(ResponseStatusException.class,
                () -> EvidenceService.validateLink("https://example.com/" + "a".repeat(1000)));
    }

    @Test void checksFileSignaturesAndRejectsExecutableOrMismatchedContent() {
        assertTrue(EvidenceService.contentMatches("application/pdf", "%PDF-1.7".getBytes()));
        assertTrue(EvidenceService.contentMatches("image/png", new byte[]{(byte)137,80,78,71,13,10,26,10}));
        assertFalse(EvidenceService.contentMatches("application/pdf", "MZ executable".getBytes()));
        assertFalse(EvidenceService.contentMatches("text/csv", new byte[]{'a',0,'b'}));
        assertTrue(EvidenceService.contentMatches("text/csv", "código,acción".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertTrue(EvidenceService.contentMatches("text/plain", "Año de revisión".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
