"""Generador alternativo simplificado desde el JSON de10 diapositivas; no acredita ensayo."""
import json
from pathlib import Path
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
spec = json.loads((HERE / 'presentacion-candidata.json').read_text(encoding='utf-8'))
prs = Presentation()
prs.slide_width, prs.slide_height = Inches(13.333), Inches(7.5)
for number, data in enumerate(spec['slides'], 1):
    slide = prs.slides.add_slide(prs.slide_layouts[1])
    slide.background.fill.solid()
    slide.background.fill.fore_color.rgb = RGBColor.from_string('F7F8FA')
    title = slide.shapes.title
    title.text = data['title']
    title.text_frame.paragraphs[0].font.size = Pt(34)
    title.text_frame.paragraphs[0].font.color.rgb = RGBColor.from_string('A51C30')
    body = slide.placeholders[1]
    body.left, body.top = Inches(.65), Inches(1.7)
    body.width = Inches(7.2 if data.get('images') else 12)
    body.height = Inches(4.7)
    body.text_frame.clear()
    for i, value in enumerate(data['bullets']):
        value = value.get('text', '') if isinstance(value, dict) else value
        p = body.text_frame.paragraphs[0] if i == 0 else body.text_frame.add_paragraph()
        p.text = value
        p.font.size = Pt(24 if not data.get('images') else 22)
        p.space_after = Pt(20)
    for data_image in data.get('images', []):
        image = ROOT / data_image['path']
        with Image.open(image) as im:
            width, height = im.size
        scale = min(4.1 / width, 4.5 / height)
        slide.shapes.add_picture(str(image), Inches(8.5), Inches(1.7), width=Inches(width * scale), height=Inches(height * scale))
    footer = slide.shapes.add_textbox(Inches(.65), Inches(6.95), Inches(12), Inches(.3))
    footer.text_frame.paragraphs[0].text = f"ISO-Guía 29110 · Autoevaluación académica · 13/12/2026                              {number}/{len(spec['slides'])}"
    footer.text_frame.paragraphs[0].font.size = Pt(11)
    slide.notes_slide.notes_text_frame.text = data['notes']
output = HERE / 'presentacion-candidata.pptx'
prs.save(output)
print(json.dumps({'slides': len(prs.slides), 'path': str(output)}, ensure_ascii=False))
