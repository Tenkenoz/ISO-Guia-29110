package ec.edu.espe.isoguia.reporting;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Genera un libro XLSX real; todo texto se escribe como celda de tipo String. */
public final class XlsxReportWriter {
    private XlsxReportWriter() {}

    public static byte[] write(ReportingService.ReportData data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle header = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            header.setFont(bold);

            ReportingService.AssessmentContext a = data.assessment();
            ReportingDtos.MetricsResponse metrics = data.metrics();

            Sheet summary = workbook.createSheet("Resumen");
            int row = 0;
            row = stringRow(summary, row, header, "Campo", "Valor");
            row = stringRow(summary, row, null, "Advertencia", "Documento académico. No es certificación oficial.");
            row = stringRow(summary, row, null, "Aviso DEMO", "Checklist sintético/no normativo. Gestión estructurada de acciones y evidencias pendiente.");
            row = stringRow(summary, row, null, "Organización", a.organizationName());
            row = stringRow(summary, row, null, "Norma", a.standardCode() + " — " + a.standardTitle());
            row = stringRow(summary, row, null, "Evaluador", a.evaluatorName());
            row = stringRow(summary, row, null, "Inicio (hora de Ecuador)", FechasEcuador.fechaHora(a.startedAt()));
            row = stringRow(summary, row, null, "Finalización", a.finalizedAt() == null ? "No finalizada" : FechasEcuador.fechaHora(a.finalizedAt()));
            row = stringRow(summary, row, null, "Porcentaje", display(metrics.percentage()));
            row = stringRow(summary, row, null, "Estado", metrics.state().name());
            ReportingDtos.Counts c = metrics.counts();
            row = stringRow(summary, row, null, "Total ítems", value(c.totalItems()));
            row = stringRow(summary, row, null, "Respondidos", value(c.answeredItems()));
            row = stringRow(summary, row, null, "Aplicables", value(c.applicableItems()));
            row = stringRow(summary, row, null, "Evaluados aplicables", value(c.evaluatedApplicableItems()));
            row = stringRow(summary, row, null, "C", value(c.c()));
            row = stringRow(summary, row, null, "P", value(c.p()));
            row = stringRow(summary, row, null, "NC", value(c.nc()));
            row = stringRow(summary, row, null, "NA", value(c.na()));

            Sheet sections = workbook.createSheet("Secciones");
            row = 0;
            row = stringRow(sections, row, header, "Código", "Nombre", "Porcentaje", "Estado", "C", "P", "NC", "NA",
                    "Aplicables", "Evaluados aplicables");
            for (ReportingDtos.SectionMetric section : metrics.bySection()) {
                row = stringRow(sections, row, null, section.sectionCode(), section.sectionName(),
                        display(section.percentage()), section.state().name(), value(section.c()), value(section.p()),
                        value(section.nc()), value(section.na()), value(section.applicableItems()),
                        value(section.evaluatedApplicableItems()));
            }

            Sheet items = workbook.createSheet("Ítems");
            row = 0;
            row = stringRow(items, row, header, "Apartado", "Ítem", "Enunciado", "Respuesta", "Observación",
                    "Responsable", "Fecha", "Acción de mejora", "Brecha", "Evidencias", "Hallazgo",
                    "Prioridad", "Estado acción", "Responsable acción", "Fecha objetivo");
            for (ReportingService.ReportItem item : data.items()) {
                String evidence = item.evidences().stream()
                        .map(e -> e.type() + ": " + e.description()).reduce((left, right) -> left + " | " + right)
                        .orElse("");
                row = stringRow(items, row, null, item.sectionCode(), item.itemCode(), item.statement(),
                        item.value() == null ? "SIN RESPONDER" : item.value(), blank(item.observation()),
                        blank(item.responsibleName()), item.answeredAt() == null ? "—" : FechasEcuador.fechaHora(item.answeredAt()),
                        blank(item.improvementAction() == null ? item.actionText() : item.improvementAction().description()),
                        ("P".equals(item.value()) || "NC".equals(item.value())) ? "Sí" : "No",
                        evidence, item.improvementAction() == null ? "" : item.improvementAction().finding(),
                        item.improvementAction() == null ? "" : item.improvementAction().priority(),
                        item.improvementAction() == null ? "" : item.improvementAction().status(),
                        item.improvementAction() == null ? "" : item.improvementAction().responsible(),
                        item.improvementAction() == null ? "" : blank(item.improvementAction().dueDate()));
            }

            Sheet evidences = workbook.createSheet("Evidencias");
            row = 0;
            row = stringRow(evidences, row, header, "Ítem", "Tipo", "Descripción", "Archivo original", "Enlace",
                    "MIME", "Tamaño bytes", "Observación", "Responsable", "Fecha");
            for (ReportingService.ReportItem item : data.items()) {
                for (ReportingService.EvidenceSummary evidence : item.evidences()) {
                    row = stringRow(evidences, row, null, item.itemCode(), evidence.type(),
                            evidence.description(), blank(evidence.originalFilename()), blank(evidence.link()),
                            blank(evidence.mimeType()), evidence.sizeBytes() == null ? "—" : evidence.sizeBytes().toString(),
                            blank(evidence.observation()), blank(evidence.responsibleName()),
                            evidence.createdAt() == null ? "—" : FechasEcuador.fechaHora(evidence.createdAt()));
                }
            }
            for (int i = 0; i < 4; i++) workbook.getSheetAt(i).setColumnWidth(0, 28 * 256);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el XLSX", e);
        }
    }

    private static int stringRow(Sheet sheet, int rowIndex, CellStyle style, String... values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(values[i] == null ? "" : values[i]);
            if (style != null) cell.setCellStyle(style);
        }
        return rowIndex + 1;
    }

    private static String display(Double percentage) {
        return percentage == null ? "Sin ítems aplicables" : String.format(Locale.ROOT, "%.1f %%", percentage);
    }

    private static String value(int number) { return Integer.toString(number); }
    private static String blank(String value) { return value == null || value.isBlank() ? "—" : value; }
}
