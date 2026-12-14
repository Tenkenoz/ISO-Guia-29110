"""Regresión editorial: portadas limpias y evidencia histórica íntegra."""
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]
DELIVERY = ROOT / 'EntregaProyecto'

class DeliveryEditorialTest(unittest.TestCase):
    def test_no_replacement_artifacts(self):
        for path in DELIVERY.rglob('*'):
            if path.suffix not in ('.md', '.json'):
                continue
            text = path.read_text()
            for phrase in ('versión documentada', 'Los contribuciones', 'Rama el repositorio', 'contribuciones candidato'):
                self.assertNotIn(phrase, text, str(path))

    def test_evidence_metadata_matches_original(self):
        evidence = DELIVERY / '04_Evidencias_Perfil_Basico/pruebas_y_evidencias'
        for name in ('s3-checklists', 's3-final'):
            for source in (ROOT / 'docs/testing/evidence' / name).glob('*.json'):
                self.assertEqual(json.loads(source.read_text()), json.loads((evidence / name / source.name).read_text()), source.name)

    def test_distinct_change_history_preserved(self):
        text = (DELIVERY / '03_Informe_tecnico/Informe_tecnico_fuente.md').read_text()
        self.assertIn('El PR #66 se fusionó', text)
        self.assertIn('El PR #67 usaba', text)
        self.assertIn('80f0e2e', text)
        self.assertIn('9441b38', text)

    def test_cover_sources_have_no_publication_banner(self):
        for rel in ('03_Informe_tecnico/Informe_tecnico_fuente.md', '05_Manuales/Manual_tecnico_fuente.md', '05_Manuales/Manual_de_usuario_fuente.md', '05_Manuales/Manual_de_administrador_fuente.md'):
            cover = (DELIVERY / rel).read_text().split('## ', 1)[0]
            self.assertIsNone(re.search(r'\bPR\s*#?\s*\d+|en revisión|\b(?:b00a7b6|9441b38)\b', cover), rel)

if __name__ == '__main__':
    unittest.main()
