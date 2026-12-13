package ec.edu.espe.isoguia.reporting;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/** Genera un PDF real, con texto envuelto y paginación explícita. */
public final class PdfReportWriter {
    private static final float MARGIN = 48f;
    private static final float TOP = 790f;
    private static final float BOTTOM = 48f;
    private static final PDFont REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDFont BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private PdfReportWriter() {}

    public static byte[] write(ReportingService.ReportData data) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Canvas canvas = new Canvas(document);
            canvas.line("ISO-Guía — Reporte de evaluación", BOLD, 18, 24);
            canvas.line("Documento académico de apoyo. No es una certificación oficial y no sustituye una auditoría.",
                    REGULAR, 9, 13);
            canvas.line("AVISO DEMO: el contenido checklist puede ser sintético y no normativo. La gestión de acciones y evidencias está pendiente; "
                    + "solo se muestran datos persistidos disponibles.", BOLD, 9, 13);
            canvas.space(8);

            ReportingService.AssessmentContext a = data.assessment();
            ReportingDtos.MetricsResponse m = data.metrics();
            canvas.line("Organización: " + a.organizationName(), BOLD, 12, 18);
            canvas.line("Norma: " + a.standardCode() + " — " + a.standardTitle(), REGULAR, 10, 15);
            canvas.line("Evaluador: " + a.evaluatorName(), REGULAR, 10, 15);
            canvas.line("Fecha de inicio (hora de Ecuador): " + FechasEcuador.fechaHora(a.startedAt()), REGULAR, 10, 15);
            canvas.line("Fecha de finalización: " + (a.finalizedAt() == null ? "No finalizada" : FechasEcuador.fechaHora(a.finalizedAt())),
                    REGULAR, 10, 15);
            canvas.line("Resultado: " + display(m.percentage()) + " · Estado: " + m.state(), BOLD, 12, 18);

            ReportingDtos.Counts c = m.counts();
            canvas.line("Conteos — Total: " + c.totalItems() + ", respondidos: " + c.answeredItems()
                    + ", aplicables: " + c.applicableItems() + ", evaluados aplicables: " + c.evaluatedApplicableItems()
                    + ", C: " + c.c() + ", P: " + c.p() + ", NC: " + c.nc() + ", NA: " + c.na(), REGULAR, 10, 15);
            canvas.space(8);

            canvas.line("Métricas por apartado", BOLD, 13, 19);
            for (ReportingDtos.SectionMetric section : m.bySection()) {
                canvas.line(section.sectionCode() + " — " + section.sectionName() + ": "
                        + display(section.percentage()) + " (" + section.state() + ") · C " + section.c()
                        + ", P " + section.p() + ", NC " + section.nc() + ", NA " + section.na()
                        + ", aplicables " + section.applicableItems(), REGULAR, 10, 15);
            }
            canvas.space(8);

            canvas.line("Brechas y acciones persistidas", BOLD, 13, 19);
            if (m.gaps().isEmpty()) {
                canvas.line("Sin brechas P/NC registradas.", REGULAR, 10, 15);
            } else {
                for (ReportingDtos.Gap gap : m.gaps()) {
                    canvas.line("[" + gap.value() + "] " + gap.sectionCode() + " / " + gap.itemCode()
                            + " — " + gap.statement(), BOLD, 10, 15);
                    canvas.line("Observación: " + blank(gap.observation()), REGULAR, 9, 13);
                    if (gap.improvementAction() == null) {
                        canvas.line("Acción de mejora: " + blank(gap.actionText()) + " · gestión estructurada pendiente.", REGULAR, 9, 13);
                    } else {
                        canvas.line("Acción: " + blank(gap.improvementAction().description()) + " · "
                                + blank(gap.improvementAction().status()) + " · responsable: "
                                + blank(gap.improvementAction().responsible()), REGULAR, 9, 13);
                    }
                }
            }
            canvas.space(8);

            canvas.line("Detalle de ítems (incluye respuestas faltantes)", BOLD, 13, 19);
            for (ReportingService.ReportItem item : data.items()) {
                canvas.line(item.sectionCode() + " / " + item.itemCode() + " — " + item.statement(), BOLD, 10, 15);
                canvas.line("Respuesta: " + (item.value() == null ? "SIN RESPONDER" : item.value())
                        + " · Responsable: " + blank(item.responsibleName())
                        + " · Fecha: " + (item.answeredAt() == null ? "—" : FechasEcuador.fechaHora(item.answeredAt())), REGULAR, 9, 13);
                canvas.line("Observación: " + blank(item.observation()), REGULAR, 9, 13);
                if (item.improvementAction() == null) {
                    canvas.line("Acción de mejora: " + blank(item.actionText()), REGULAR, 9, 13);
                } else {
                    canvas.line("Acción de mejora: " + blank(item.improvementAction().description()) + " · Responsable: "
                            + blank(item.improvementAction().responsible()) + " · Fecha objetivo: "
                            + blank(item.improvementAction().dueDate()), REGULAR, 9, 13);
                    canvas.line("Hallazgo: " + blank(item.improvementAction().finding()) + " · Prioridad: "
                            + blank(item.improvementAction().priority()) + " · Estado: "
                            + blank(item.improvementAction().status()), REGULAR, 9, 13);
                }
                if (!item.evidences().isEmpty()) {
                    canvas.line("Evidencias:", BOLD, 9, 13);
                    for (ReportingService.EvidenceSummary evidence : item.evidences()) {
                        canvas.line("  · " + evidence.type() + " — " + blank(evidence.description())
                                + " · archivo: " + blank(evidence.originalFilename()) + " · responsable: "
                                + blank(evidence.responsibleName()) + " · fecha: "
                                + (evidence.createdAt() == null ? "—" : FechasEcuador.fechaHora(evidence.createdAt())), REGULAR, 9, 13);
                    }
                }
            }
            canvas.finish();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF", e);
        }
    }

    private static String display(Double percentage) {
        return percentage == null ? "Sin ítems aplicables"
                : String.format(Locale.ROOT, "%.1f %%", percentage);
    }

    private static String blank(String value) { return value == null || value.isBlank() ? "—" : value; }

    private static String safe(String value, PDFont font) throws IOException {
        // NFC preserves Spanish accents even when a browser sends decomposed Unicode.
        String normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFC);
        StringBuilder result = new StringBuilder();
        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint == '\n' || codePoint == '\r' || codePoint == '\t') {
                result.append(' ');
            } else if (Character.isISOControl(codePoint)) {
                result.append('?');
            } else {
                String glyph = new String(Character.toChars(codePoint));
                try {
                    // WinAnsi also supports punctuation above U+00FF, such as — and €.
                    font.getStringWidth(glyph);
                    result.append(glyph);
                } catch (IllegalArgumentException unsupported) {
                    result.append('?');
                }
            }
        }
        return result.toString();
    }

    private static List<String> wrap(String text, PDFont font, float size, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String clean = safe(text, font);
        for (String paragraph : clean.split("\\R", -1)) {
            if (paragraph.isBlank()) { lines.add(""); continue; }
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (font.getStringWidth(candidate) / 1000f * size <= maxWidth) {
                    current = new StringBuilder(candidate);
                    continue;
                }
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                    current = new StringBuilder();
                }
                // Una palabra más larga que el ancho se parte para no recortar contenido.
                String rest = word;
                while (font.getStringWidth(rest) / 1000f * size > maxWidth && rest.length() > 1) {
                    int cut = rest.length();
                    while (cut > 1 && font.getStringWidth(rest.substring(0, cut)) / 1000f * size > maxWidth) cut--;
                    lines.add(rest.substring(0, cut));
                    rest = rest.substring(cut);
                }
                current = new StringBuilder(rest);
            }
            lines.add(current.toString());
        }
        return lines;
    }

    private static final class Canvas {
        private final PDDocument document;
        private PDPage page;
        private PDPageContentStream stream;
        private float y = TOP;

        Canvas(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) stream.close();
            page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = TOP;
        }

        void line(String text, PDFont font, float size, float leading) throws IOException {
            List<String> lines = wrap(text, font, size, page.getMediaBox().getWidth() - MARGIN * 2);
            for (String part : lines) {
                if (y < BOTTOM + leading) newPage();
                stream.beginText();
                stream.setFont(font, size);
                stream.newLineAtOffset(MARGIN, y);
                stream.showText(part);
                stream.endText();
                y -= leading;
            }
        }

        void space(float points) throws IOException {
            if (y - points < BOTTOM) newPage();
            else y -= points;
        }

        void finish() throws IOException { stream.close(); }
    }
}
