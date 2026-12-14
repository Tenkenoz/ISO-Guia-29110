"""Genera el PDF del manual de administrador desde el Markdown fuente."""

from pathlib import Path
import re
from xml.sax.saxutils import escape

from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    BaseDocTemplate,
    Frame,
    KeepTogether,
    PageBreak,
    PageTemplate,
    Paragraph,
    Spacer,
    Table,
    TableStyle,
)

AQUI = Path(__file__).resolve().parent
SOURCE = AQUI / "Manual_de_administrador_fuente.md"
OUTPUT = AQUI / "Manual_de_administrador.pdf"

AZUL = colors.HexColor("#17243b")
ROJO = colors.HexColor("#9f1d2d")
GRIS = colors.HexColor("#57647a")
LINEA = colors.HexColor("#d9dee8")
FONDO_TABLA = colors.HexColor("#f2f4f7")


def inline_markup(text: str) -> str:
    text = text.translate(str.maketrans({"—": "-", "–": "-", "‑": "-", "−": "-"}))
    value = escape(text)
    value = re.sub(r"`([^`]+)`", r'<font name="Courier">\1</font>', value)
    value = re.sub(r"\*\*([^*]+)\*\*", r"<b>\1</b>", value)
    value = re.sub(r"\*([^*]+)\*", r"<i>\1</i>", value)
    return value


styles = getSampleStyleSheet()
styles.add(ParagraphStyle(
    name="Titulo", parent=styles["Title"], fontName="Helvetica-Bold",
    fontSize=24, leading=30, textColor=AZUL, alignment=TA_LEFT, spaceAfter=6 * mm,
))
styles.add(ParagraphStyle(
    name="H1", parent=styles["Heading1"], fontName="Helvetica-Bold",
    fontSize=16, leading=20, textColor=AZUL, spaceBefore=7 * mm, spaceAfter=3 * mm,
    keepWithNext=True,
))
styles.add(ParagraphStyle(
    name="H2", parent=styles["Heading2"], fontName="Helvetica-Bold",
    fontSize=12, leading=16, textColor=ROJO, spaceBefore=4 * mm, spaceAfter=2 * mm,
    keepWithNext=True,
))
styles.add(ParagraphStyle(
    name="Cuerpo", parent=styles["BodyText"], fontName="Helvetica",
    fontSize=9.5, leading=14, textColor=colors.HexColor("#263348"),
    alignment=TA_LEFT, spaceAfter=2.5 * mm,
))
styles.add(ParagraphStyle(
    name="Vineta", parent=styles["Cuerpo"], leftIndent=5 * mm,
    firstLineIndent=-3 * mm, spaceAfter=1.5 * mm,
))
styles.add(ParagraphStyle(
    name="Meta", parent=styles["Cuerpo"], textColor=GRIS, fontSize=8.5, leading=12,
))
styles.add(ParagraphStyle(
    name="Celda", parent=styles["Cuerpo"], fontSize=8, leading=10.5, spaceAfter=0,
))
styles.add(ParagraphStyle(
    name="CeldaCabecera", parent=styles["Celda"], fontName="Helvetica-Bold",
    textColor=AZUL,
))


def decorate(canvas, doc):
    canvas.saveState()
    ancho, alto = A4
    canvas.setStrokeColor(LINEA)
    canvas.line(20 * mm, alto - 15 * mm, ancho - 20 * mm, alto - 15 * mm)
    canvas.setFont("Helvetica", 8)
    canvas.setFillColor(GRIS)
    canvas.drawString(20 * mm, alto - 12 * mm,
                      "ISO-Guía 29110 · Manual del administrador · Sprint 3")
    canvas.line(20 * mm, 15 * mm, ancho - 20 * mm, 15 * mm)
    canvas.drawString(20 * mm, 10 * mm,
                      "Datos sintéticos: no acreditan conformidad ISO")
    canvas.drawRightString(ancho - 20 * mm, 10 * mm, f"Página {doc.page}")
    canvas.restoreState()


def es_tabla(linea: str) -> bool:
    return linea.startswith("|") and linea.endswith("|")


def celdas(linea: str) -> list[str]:
    return [parte.strip() for parte in linea.strip().strip("|").split("|")]


def construir_tabla(filas: list[list[str]]) -> Table:
    datos = []
    for indice, fila in enumerate(filas):
        estilo = styles["CeldaCabecera"] if indice == 0 else styles["Celda"]
        datos.append([Paragraph(inline_markup(celda), estilo) for celda in fila])
    tabla = Table(datos, hAlign="LEFT", repeatRows=1)
    tabla.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), FONDO_TABLA),
        ("GRID", (0, 0), (-1, -1), 0.4, LINEA),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 5),
        ("RIGHTPADDING", (0, 0), (-1, -1), 5),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
    ]))
    return tabla


doc = BaseDocTemplate(
    str(OUTPUT), pagesize=A4, leftMargin=22 * mm, rightMargin=22 * mm,
    topMargin=23 * mm, bottomMargin=21 * mm,
    title="Manual del administrador — ISO-Guía 29110",
    author="Jonathan Jaguaco",
)
frame = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id="body")
doc.addPageTemplates([PageTemplate(id="manual", frames=[frame], onPage=decorate)])

lineas = SOURCE.read_text(encoding="utf-8").splitlines()
story = []
primero = True
i = 0
while i < len(lineas):
    linea = lineas[i].strip()
    if not linea:
        i += 1
        continue

    if es_tabla(linea):
        bloque = []
        while i < len(lineas) and es_tabla(lineas[i].strip()):
            fila = lineas[i].strip()
            if not re.match(r"^\|[\s:\-|]+\|$", fila):
                bloque.append(celdas(fila))
            i += 1
        if bloque:
            story.append(Spacer(1, 1.5 * mm))
            story.append(construir_tabla(bloque))
            story.append(Spacer(1, 3 * mm))
        continue

    if linea.startswith("# "):
        story.append(Spacer(1, 12 * mm if primero else 0))
        story.append(Paragraph(inline_markup(linea[2:]), styles["Titulo"] if primero else styles["H1"]))
        primero = False
    elif linea.startswith("## "):
        if re.match(r"^## (4|7|10)\.", linea):
            story.append(PageBreak())
        story.append(Paragraph(inline_markup(linea[3:]), styles["H1"]))
    elif linea.startswith("### "):
        story.append(Paragraph(inline_markup(linea[4:]), styles["H2"]))
    elif re.match(r"^\d+\. ", linea):
        story.append(Paragraph("• " + inline_markup(re.sub(r"^\d+\. ", "", linea)), styles["Vineta"]))
    elif linea.startswith("- "):
        story.append(Paragraph("• " + inline_markup(linea[2:]), styles["Vineta"]))
    elif linea.startswith("|"):
        # Tabla mal formada: se conserva como texto legible.
        story.append(Paragraph(inline_markup(linea), styles["Cuerpo"]))
    else:
        story.append(Paragraph(inline_markup(linea), styles["Cuerpo"]))
    i += 1

doc.build(story)
print(OUTPUT)
