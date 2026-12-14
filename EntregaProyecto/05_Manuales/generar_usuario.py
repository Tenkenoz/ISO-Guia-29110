"""Generate the user guide PDF from manual-usuario.md using ReportLab."""

from pathlib import Path
import re
from xml.sax.saxutils import escape

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    BaseDocTemplate,
    Frame,
    PageTemplate,
    Paragraph,
    Spacer,
    PageBreak,
    KeepTogether,
    Image as PdfImage,
)


ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(__file__).with_name("Manual_de_usuario_fuente.md")
OUTPUT = Path(__file__).with_name("Manual_de_usuario.pdf")


def inline_markup(text: str) -> str:
    text = text.translate(str.maketrans({"—": "-", "–": "-", "‑": "-", "−": "-"}))
    value = escape(text)
    value = re.sub(r"`([^`]+)`", r'<font name="Courier">\1</font>', value)
    value = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", value)
    value = re.sub(r"\*([^*]+)\*", r"<i>\1</i>", value)
    return value


styles = getSampleStyleSheet()
styles.add(ParagraphStyle(
    name="ManualTitle", parent=styles["Title"], fontName="Helvetica-Bold",
    fontSize=25, leading=31, textColor=colors.HexColor("#17243b"),
    alignment=TA_LEFT, spaceAfter=8 * mm,
))
styles.add(ParagraphStyle(
    name="ManualH1", parent=styles["Heading1"], fontName="Helvetica-Bold",
    fontSize=17, leading=21, textColor=colors.HexColor("#17243b"),
    spaceBefore=8 * mm, spaceAfter=4 * mm, keepWithNext=True,
))
styles.add(ParagraphStyle(
    name="ManualH2", parent=styles["Heading2"], fontName="Helvetica-Bold",
    fontSize=12, leading=16, textColor=colors.HexColor("#9f1d2d"),
    spaceBefore=5 * mm, spaceAfter=2 * mm, keepWithNext=True,
))
styles.add(ParagraphStyle(
    name="ManualBody", parent=styles["BodyText"], fontName="Helvetica",
    fontSize=9.5, leading=14, textColor=colors.HexColor("#263348"),
    alignment=TA_LEFT, spaceAfter=3 * mm,
))
styles.add(ParagraphStyle(
    name="ManualBullet", parent=styles["ManualBody"], leftIndent=5 * mm,
    firstLineIndent=-3 * mm, spaceAfter=2 * mm,
))
styles.add(ParagraphStyle(
    name="ManualCallout", parent=styles["ManualBody"],
    backColor=colors.HexColor("#fff5e5"), borderColor=colors.HexColor("#d98b00"),
    borderWidth=0.7, borderPadding=7, spaceBefore=2 * mm, spaceAfter=5 * mm,
))
styles.add(ParagraphStyle(
    name="ManualMeta", parent=styles["ManualBody"], textColor=colors.HexColor("#57647a"),
    fontSize=9, leading=13, spaceAfter=1.5 * mm,
))


def decorate(canvas, doc):
    canvas.saveState()
    width, height = A4
    canvas.setStrokeColor(colors.HexColor("#d9dee8"))
    canvas.line(20 * mm, height - 15 * mm, width - 20 * mm, height - 15 * mm)
    canvas.setFont("Helvetica", 8)
    canvas.setFillColor(colors.HexColor("#657087"))
    canvas.drawString(20 * mm, height - 12 * mm, "ISO-Guía 29110 · Manual de usuario · Versión 0.3")
    canvas.line(20 * mm, 15 * mm, width - 20 * mm, 15 * mm)
    canvas.drawString(20 * mm, 10 * mm, "Respuestas sintéticas · Lista académica · No certificación")
    canvas.drawRightString(width - 20 * mm, 10 * mm, f"Página {doc.page}")
    canvas.restoreState()


doc = BaseDocTemplate(
    str(OUTPUT), pagesize=A4, leftMargin=22 * mm, rightMargin=22 * mm,
    topMargin=23 * mm, bottomMargin=21 * mm,
    title="Manual de usuario — ISO-Guía 29110",
    author="Sebastián Lasso; actualización de integración Erick Obando",
)
frame = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id="body")
doc.addPageTemplates([PageTemplate(id="manual", frames=[frame], onPage=decorate)])

story = []
lines = SOURCE.read_text(encoding="utf-8").splitlines()
is_first = True
list_open = False


def close_list():
    global list_open
    list_open = False


for raw in lines:
    line = raw.strip()
    if not line:
        close_list()
        continue
    if line.startswith("# "):
        story.append(Spacer(1, 14 * mm if is_first else 0))
        story.append(Paragraph(inline_markup(line[2:]), styles["ManualTitle"] if is_first else styles["ManualH1"]))
        is_first = False
    elif line.startswith("## "):
        close_list()
        if line.startswith("## 4. ") or line.startswith("## 8. "):
            story.append(PageBreak())
        story.append(Paragraph(inline_markup(line[3:]), styles["ManualH1"]))
    elif re.fullmatch(r"!\[([^\]]+)\]\(([^)]+)\)", line):
        close_list()
        match = re.fullmatch(r"!\[([^\]]+)\]\(([^)]+)\)", line)
        assert match is not None
        caption, relative = match.groups()
        image = PdfImage(str(SOURCE.parent / relative))
        scale = min(1, doc.width / image.drawWidth, (145 * mm) / image.drawHeight)
        image.drawWidth *= scale
        image.drawHeight *= scale
        story.append(KeepTogether([image, Spacer(1, 2 * mm), Paragraph(inline_markup(caption), styles["ManualMeta"])]))
    elif line.startswith("> "):
        close_list()
        story.append(Paragraph(inline_markup(line[2:]), styles["ManualCallout"]))
    elif re.match(r"\d+\. ", line):
        list_open = True
        text = re.sub(r"^\d+\. ", "", line)
        story.append(Paragraph("• " + inline_markup(text), styles["ManualBullet"]))
    elif line.startswith("- "):
        list_open = True
        story.append(Paragraph("• " + inline_markup(line[2:]), styles["ManualBullet"]))
    elif line.startswith("**"):
        close_list()
        story.append(Paragraph(inline_markup(line), styles["ManualMeta"]))
    else:
        close_list()
        story.append(Paragraph(inline_markup(line), styles["ManualBody"]))

doc.build(story)
print(OUTPUT)
