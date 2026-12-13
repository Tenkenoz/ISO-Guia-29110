"""Regresión del generador: las capturas Markdown deben quedar embebidas en PDF."""
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from PIL import Image
from pypdf import PdfReader

APP = Path(__file__).resolve().parents[2]

class UserManualPdfTest(unittest.TestCase):
    def test_embeds_screenshot_with_caption(self):
        scratch = Path.home() / '.hermes/cache/scratch'
        with tempfile.TemporaryDirectory(prefix='manual-pdf-test-', dir=scratch) as folder:
            root = Path(folder)
            shutil.copy2(APP / 'docs/manual-usuario/generar_pdf.py', root / 'generar_pdf.py')
            Image.new('RGB', (200, 100), 'navy').save(root / 'captura-prueba.png')
            (root / 'manual-usuario.md').write_text('# Manual de prueba\n\n![Figura de prueba](captura-prueba.png)\n', encoding='utf-8')
            subprocess.run([sys.executable, str(root / 'generar_pdf.py')], check=True, capture_output=True)
            reader = PdfReader(root / 'manual-usuario.pdf')
            self.assertGreaterEqual(sum(len(page.images) for page in reader.pages), 1)
            self.assertIn('Figura de prueba', '\n'.join(page.extract_text() for page in reader.pages))

if __name__ == '__main__':
    unittest.main()
