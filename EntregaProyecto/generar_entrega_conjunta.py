from pathlib import Path
from reportlab.pdfgen.canvas import Canvas
from reportlab.lib.pagesizes import A4
from reportlab.lib.colors import HexColor, white
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "Entrega_conjunta.pdf"
W, H = A4
INK = HexColor("#15253B")
TEAL = HexColor("#087F8C")
GOLD = HexColor("#A86B16")
MUTED = HexColor("#53667B")
PALE = HexColor("#E8F3F4")
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
pdfmetrics.registerFont(TTFont("Entrega", FONT))
pdfmetrics.registerFont(TTFont("Entrega-Bold", BOLD))


def txt(c, value, x, y, size=10, color=INK, bold=False):
    c.setFont("Entrega-Bold" if bold else "Entrega", size)
    c.setFillColor(color)
    c.drawString(x, y, value)


def wrap(c, value, x, y, width, size=10, leading=14, color=INK, bold=False):
    words = value.split()
    row = ""
    for word in words:
        candidate = (row + " " + word).strip()
        face = "Entrega-Bold" if bold else "Entrega"
        if pdfmetrics.stringWidth(candidate, face, size) > width and row:
            txt(c, row, x, y, size, color, bold)
            y -= leading
            row = word
        else:
            row = candidate
    if row:
        txt(c, row, x, y, size, color, bold)
        y -= leading
    return y


def local_link(c, rel, x, y, w, h):
    target = str(rel).replace("\\", "/")
    c.linkURL(target, (x, y, x + w, y + h), relative=1, kind="GoToR")


def web_link(c, url, x, y, w, h):
    c.linkURL(url, (x, y, x + w, y + h), relative=0, kind="URI")


def header(c, title, subtitle):
    c.setFillColor(INK)
    c.roundRect(36, H - 140, W - 72, 104, 12, fill=1, stroke=0)
    txt(c, title, 52, H - 78, 25, white, True)
    txt(c, subtitle, 52, H - 104, 12, HexColor("#B9E3E6"))
    txt(c, "ESPE · Aseguramiento de la Calidad del Software · Grupo 1", 52, H - 126, 8.5, white)


def footer(c, page):
    c.setStrokeColor(HexColor("#D6DFE9"))
    c.line(42, 48, W - 42, 48)
    txt(c, "Extraer la carpeta completa antes de abrir enlaces locales · no contiene secretos", 44, 32, 8, MUTED)
    txt(c, f"{page}", W - 58, 32, 8, MUTED)


c = Canvas(str(OUT), pagesize=A4)
c.setTitle("Entrega conjunta — ISO-Guía 29110")
c.setAuthor("Erick Obando; Carlos Caiza; Sebastián Lasso; Jonathan Jaguaco")

# Página 1: índice de los seis entregables.
header(c, "Entrega conjunta", "ISO-Guía 29110 · actividad práctica · versión de entrega")
txt(c, "Integrantes", 48, H - 178, 13, TEAL, True)
txt(c, "Erick Obando · Carlos Caiza · Sebastián Lasso · Jonathan Jaguaco", 48, H - 198, 11, INK)
txt(c, "Índice de entregables", 48, H - 242, 16, INK, True)

rows = [
    ("1", "Código fuente completo", "Repositorio Git con historial de contribuciones de los integrantes.", "01_Codigo_fuente/README.md"),
    ("2", "Sistema funcional", "URLs de frontend/backend, salud del servicio y guía reproducible local.", "02_Sistema_funcional/README.md"),
    ("3", "Informe técnico", "Introducción, requisitos, arquitectura, datos, tecnología y pruebas.", "03_Informe_tecnico/Informe_tecnico_ISO_Guia_29110.pdf"),
    ("4", "Evidencias del Perfil Básico", "Gestión, implementación, pruebas, trazabilidad y evidencias de ejecución.", "04_Evidencias_Perfil_Basico/README.md"),
    ("5", "Manuales", "Manual de usuario, manual técnico y manual de administrador.", "05_Manuales/README.md"),
    ("6", "Reporte de organización de ejemplo", "PDF, XLSX y evidencias generadas por el sistema.", "06_Reporte_organizacion_ejemplo/README.md"),
    ("7", "Presentación y demostración", "Presentación PDF/PPTX y guion para la exposición del equipo.", "07_Presentacion/Presentacion.pdf"),
]
y = H - 278
for n, title, body, target in rows:
    c.setFillColor(PALE if int(n) % 2 else HexColor("#F6F8FB"))
    c.roundRect(42, y - 48, W - 84, 58, 7, fill=1, stroke=0)
    txt(c, n, 56, y - 23, 17, TEAL, True)
    txt(c, title, 88, y - 18, 12, INK, True)
    wrap(c, body, 88, y - 35, 380, 9, 11, MUTED)
    txt(c, "Abrir", W - 100, y - 20, 9, TEAL, True)
    local_link(c, target, W - 105, y - 32, 52, 20)
    y -= 60
txt(c, "Repositorio público", 48, 92, 10, TEAL, True)
txt(c, "https://github.com/Tenkenoz/ISO-Guia-29110", 48, 76, 9, INK)
web_link(c, "https://github.com/Tenkenoz/ISO-Guia-29110", 48, 70, 300, 18)
footer(c, 1)
c.showPage()

# Página 2: accesos rápidos y qué incluye cada carpeta.
header(c, "Mapa de la entrega", "Cada carpeta corresponde a un requisito de la guía")
sections = [
    ("01 · Código fuente", "El código no se duplica: esta carpeta vive dentro del repositorio raíz. El README conserva la URL para comprobar el historial.", "01_Codigo_fuente/README.md"),
    ("02 · Sistema funcional", "Frontend publicado en Render, backend y endpoint de salud. Las credenciales de prueba se entregan de forma privada y no se versionan.", "02_Sistema_funcional/README.md"),
    ("03 · Informe técnico", "PDF de entrega y fuente editable con alcance, requisitos, arquitectura, modelo físico, pruebas, defectos, limitaciones y declaración de IA.", "03_Informe_tecnico/Informe_tecnico_ISO_Guia_29110.pdf"),
    ("04 · Perfil Básico", "Actas, enunciado, plan, riesgos, requisitos, arquitectura, checklist, matriz, informe de pruebas y evidencias de ejecución.", "04_Evidencias_Perfil_Basico/README.md"),
    ("05 · Manuales", "Manual de usuario, instalación técnica y administración, junto con sus fuentes editables.", "05_Manuales/README.md"),
    ("06 · Reporte de ejemplo", "Reporte PDF/XLSX generado por el sistema, exportaciones, resumen de verificación y capturas.", "06_Reporte_organizacion_ejemplo/README.md"),
    ("07 · Presentación y demostración", "Diapositivas PDF/PPTX y guion por integrante. Duración exigida: 10 minutos por equipo, incluida la demostración en vivo.", "07_Presentacion/Presentacion.pdf"),
]
y = H - 178
for title, body, target in sections:
    c.setFillColor(HexColor("#F6F8FB"))
    c.roundRect(44, y - 52, W - 88, 62, 8, fill=1, stroke=0)
    txt(c, title, 58, y - 18, 12, TEAL, True)
    wrap(c, body, 58, y - 36, W - 170, 9, 12, INK)
    txt(c, "Abrir", W - 98, y - 18, 9, GOLD, True)
    local_link(c, target, W - 102, y - 30, 50, 20)
    y -= 70
txt(c, "Sistema publicado", 48, 77, 10, TEAL, True)
txt(c, "https://iso-guia-29110-web.onrender.com", 48, 61, 9, INK)
web_link(c, "https://iso-guia-29110-web.onrender.com", 48, 55, 270, 18)
footer(c, 2)
c.showPage()

# Página 3: alcance honesto y reproducción.
header(c, "Notas de entrega", "Qué se puede demostrar y qué requiere validación externa")
txt(c, "Incluido", 48, H - 180, 14, TEAL, True)
y = H - 205
for item in [
    "14 partes y 78 ítems académicos cargados y probados localmente.",
    "125 pruebas backend, 140 frontend y 36 comprobaciones integradas registradas.",
    "Reportes PDF/XLSX y evidencias generadas por el propio sistema.",
    "Manuales, arquitectura, modelo de datos, matriz de trazabilidad y actas candidatas.",
]:
    txt(c, "✓", 54, y, 12, TEAL, True)
    y = wrap(c, item, 74, y, W - 120, 10, 16, INK) - 5
txt(c, "Pendiente de validación académica", 48, y - 12, 14, GOLD, True)
y -= 40
for item in [
    "Revisión normativa independiente de las 14 partes.",
    "Ejecución de RNF04 en el laboratorio y en otro equipo físico.",
    "Aceptación docente, firmas y ensayo final con la instancia desplegada.",
]:
    txt(c, "!", 54, y, 12, GOLD, True)
    y = wrap(c, item, 74, y, W - 120, 10, 16, INK) - 5
txt(c, "Reproducción local", 48, y - 12, 14, TEAL, True)
y -= 40
y = wrap(c, "Desde la raíz del repositorio: `docker compose --env-file deploy/.env -f deploy/docker-compose.yml up --build`. Para pruebas documentales: `python -m unittest discover -s tests/docs -v`.", 48, y, W - 96, 9.5, 14, MUTED)
txt(c, "Volver al índice", 48, 86, 10, TEAL, True)
local_link(c, "README.md", 48, 76, 90, 18)
footer(c, 3)
c.save()
print(OUT)
