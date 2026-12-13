"""Regresión de las observaciones documentales del PR #68 (sin red)."""
import re
import unittest
from typing import Any, cast
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPORT = ROOT / 'docs/informe-tecnico/informe-integracion-candidato'


class IntegrationReportTest(unittest.TestCase):
    def test_required_sections_and_schema_count(self):
        text = REPORT.with_suffix('.md').read_text()
        for heading in ('Requisitos', 'Modelo de datos', 'Justificación tecnológica'):
            self.assertRegex(text, rf'(?m)^## .*{heading}')
        migrations = list((ROOT / 'backend/src/main/resources/db/migration').glob('V*.sql'))
        tables = [table for f in migrations for table in re.findall(
            r'CREATE TABLE(?: IF NOT EXISTS)?\s+(\w+)', f.read_text(), re.I)]
        self.assertEqual(len(tables), 16)
        self.assertIn('16 tablas', text)
        self.assertIn('V10', text)
        self.assertIn('evaluacion_item_congelado', text)

    def test_disclosure_is_attributed_and_does_not_invent_confirmation(self):
        text = REPORT.with_suffix('.md').read_text().split('## Declaración de asistencia de IA')[1]
        for name in ('Erick Obando', 'Carlos Caiza', 'Jonathan Jaguaco', 'Sebastián Lasso'):
            self.assertIn(name, text)
        for tool in ('T3 Code', 'Claude Code', 'Antigravity', 'OpenCode', 'Hermes'):
            self.assertIn(tool, text)
        sebastian = next(line for line in text.splitlines() if line.startswith('- **Sebastián Lasso'))
        for expected in ('uso de Codex confirmado por Erick',
                         'no de una declaración directa de Sebastián',
                         'Siguen pendientes la confirmación directa de Sebastián',
                         'alcance detallado', 'No se conocen el modelo, los prompts ni las partes asistidas',
                         'no se atribuye asistencia de Codex a todo su código'):
            self.assertIn(expected, sebastian)
        checklist = (ROOT / 'docs/entrega/CHECKLIST-ENTREGA.md').read_text()
        self.assertIn('- [x] Uso de Codex por Sebastián registrado como confirmado por Erick', checklist)
        self.assertIn('- [ ] Confirmación directa de Sebastián y alcance detallado', checklist)
        readme = (ROOT / 'docs/entrega/README.md').read_text()
        self.assertIn('Uso de Codex por Sebastián confirmado expresamente por Erick', readme)
        self.assertIn('Siguen pendientes su confirmación directa y el alcance detallado', readme)

    def test_pdf_format_source(self):
        tex = REPORT.with_suffix('.tex').read_text()
        self.assertIn('Times New Roman', tex)
        self.assertIn('12pt', tex)
        self.assertIn(r'\setstretch{1.5}', tex)
        self.assertIn(r'\setlength{\parindent}{1.27cm}', tex)
        self.assertNotIn(r'\usepackage{lmodern}', tex)


    def test_pdf_content_and_embedded_body_font(self):
        import pymupdf

        with pymupdf.open(REPORT.with_suffix('.pdf')) as pdf:
            raw_text = '\n'.join(str(page.get_text()) for page in pdf)
            # Join words hyphenated at a PDF line break before matching prose.
            text = ' '.join(re.sub(r'(?<=\w)-\n(?=\w)', '', raw_text).split())
            for expected in ('Requisitos', 'Modelo de datos', 'Justificación',
                             'T3 Code', 'uso de Codex confirmado por Erick',
                             'no de una declaración directa de Sebastián',
                             'Siguen pendientes la confirmación directa de Sebastián',
                             'alcance detallado de la asistencia'):
                self.assertIn(expected, text)
            self.assertTrue(any(page.get_images() for page in pdf))
            spans = [span for page in pdf for block in cast(dict[str, Any], page.get_text('dict'))['blocks']
                     if 'lines' in block for line in block['lines'] for span in line['spans']]
            body = next(span for span in spans if span['text'].startswith('La declaración se consolida'))
            self.assertIn('TimesNewRoman', body['font'])
            self.assertAlmostEqual(body['size'], 12, delta=0.1)
            # 2,54 cm de margen + 1,27 cm de sangría = 108 puntos PDF.
            self.assertAlmostEqual(body['origin'][0], 108, delta=1)


if __name__ == '__main__':
    unittest.main()
