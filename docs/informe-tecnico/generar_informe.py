"""Regenera MD → TEX/PDF con Pandoc, LuaLaTeX, Pillow y Times New Roman.

Ejecutar desde cualquier directorio. Las fuentes deben estar instaladas con
licencia; no se distribuyen ni se sustituyen silenciosamente. Intermedios en
TMPDIR (por defecto, caché del usuario), no en el repositorio.
"""
import math
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
STEM = 'informe-integracion-candidato'


def model_diagram():
    """Vista parcial explícita del núcleo E-R, contrastada con V1/V7/V10."""
    image = Image.new('RGB', (1600, 1560), 'white')
    draw = ImageDraw.Draw(image)
    font_path = subprocess.check_output(
        ['fc-match', '-f', '%{file}', 'Times New Roman'], text=True).strip()
    font = ImageFont.truetype(font_path, 30)
    small = ImageFont.truetype(font_path, 26)
    title = ImageFont.truetype(font_path, 36)

    def box(cx, cy, text, width=400):
        draw.rounded_rectangle((cx-width/2, cy-36, cx+width/2, cy+36),
                               radius=8, fill='#f3f5f7', outline='#263b4d', width=3)
        draw.text((cx, cy), text, font=font, anchor='mm', fill='#152b3c')

    def arrow(points, label, label_xy):
        draw.line(points, fill='#263b4d', width=3)
        x, y = points[-1]
        a = math.atan2(y-points[-2][1], x-points[-2][0])
        draw.polygon([(x, y), (x-16*math.cos(a-0.4), y-16*math.sin(a-0.4)),
                      (x-16*math.cos(a+0.4), y-16*math.sin(a+0.4))], fill='#263b4d')
        bounds = draw.textbbox(label_xy, label, font=small, anchor='mm')
        draw.rectangle((bounds[0]-5, bounds[1]-3, bounds[2]+5, bounds[3]+3), fill='white')
        draw.text(label_xy, label, font=small, anchor='mm', fill='#152b3c')

    draw.text((60, 30), 'A. Catálogo: un padre puede tener 0..N hijos', font=title, fill='#152b3c')
    for y, name in [(120, 'familia'), (245, 'norma'), (370, 'apartado'), (495, 'item_verificacion')]:
        box(350, y, name)
    for y in (120, 245, 370):
        arrow([(350, y+36), (350, y+89)], '0..N', (415, y+62))
    box(1160, 245, 'relacion_norma')
    arrow([(550, 227), (960, 227)], '0..N (origen)', (750, 205))
    arrow([(550, 263), (960, 263)], '0..N (destino)', (750, 292))
    draw.text((800, 390), 'La misma norma participa en ambos roles.', font=small, fill='#152b3c')

    draw.line((60, 570, 1540, 570), fill='#b5c0c8', width=2)
    draw.text((60, 600), 'B. Evaluación: cada hijo referencia a un padre por cada flecha', font=title, fill='#152b3c')
    for x, name in [(280, 'organizacion'), (800, 'usuario'), (1320, 'norma')]:
        box(x, 690, name)
    box(800, 825, 'evaluacion')
    arrow([(280, 726), (280, 770), (700, 770), (700, 789)], '0..N', (480, 770))
    arrow([(800, 726), (800, 789)], '0..N', (860, 756))
    arrow([(1320, 726), (1320, 770), (900, 770), (900, 789)], '0..N', (1120, 770))
    box(800, 960, 'respuesta')
    box(280, 960, 'item_verificacion')
    arrow([(800, 861), (800, 924)], '0..N', (860, 894))
    arrow([(480, 960), (600, 960)], '0..N', (540, 930))
    box(450, 1110, 'evidencia')
    box(1150, 1110, 'accion_mejora')
    arrow([(700, 996), (700, 1040), (450, 1040), (450, 1074)], '0..N', (575, 1040))
    arrow([(900, 996), (900, 1040), (1150, 1040), (1150, 1074)], '0..1', (1025, 1040))

    draw.line((60, 1180, 1540, 1180), fill='#b5c0c8', width=2)
    draw.text((60, 1210), 'C. Cierre V10: membresía, no copia del texto del catálogo', font=title, fill='#152b3c')
    box(350, 1310, 'evaluacion')
    box(1250, 1310, 'item_verificacion')
    box(800, 1460, 'evaluacion_item_congelado', width=520)
    arrow([(350, 1346), (350, 1390), (650, 1390), (650, 1424)], '0..N', (500, 1390))
    arrow([(1250, 1346), (1250, 1390), (950, 1390), (950, 1424)], '0..N', (1100, 1390))
    image.save(HERE / 'modelo-er-v10.png')


def main():
    family = subprocess.check_output(
        ['fc-match', '-f', '%{family}', 'Times New Roman'], text=True)
    if 'Times New Roman' not in family:
        raise SystemExit('Instale Times New Roman con licencia: no se admite fuente sustituta.')
    model_diagram()
    subprocess.run([
        'pandoc', f'{STEM}.md', '--standalone', '--pdf-engine=lualatex',
        '-V', 'mainfont=Times New Roman', '-V', 'fontsize=12pt',
        '-V', 'papersize=a4', '-V', 'geometry:margin=2.54cm',
        '-V', 'linestretch=1.5', '-V', 'indent=true',
        '-H', 'formato-informe.tex', '-o', f'{STEM}.tex',
    ], cwd=HERE, check=True)
    # Pandoc 2.x añade lmodern aun cuando mainfont está fijada con fontspec.
    tex = HERE / f'{STEM}.tex'
    tex.write_text(tex.read_text().replace('\\usepackage{lmodern}\n', ''), encoding='utf-8')
    scratch = Path(os.environ.get('TMPDIR', Path.home() / '.cache/isoguia'))
    scratch.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='informe-', dir=scratch) as out:
        for _ in range(2):
            subprocess.run(['lualatex', '-interaction=nonstopmode', '-halt-on-error',
                            f'-output-directory={out}', f'{STEM}.tex'], cwd=HERE, check=True)
        log = (Path(out) / f'{STEM}.log').read_text()
        if 'Overfull \\hbox' in log or 'Missing character:' in log:
            raise SystemExit('Revisar desbordamiento o glifos faltantes antes de publicar.')
        shutil.copyfile(Path(out) / f'{STEM}.pdf', HERE / f'{STEM}.pdf')
    print(f'Generado: {HERE / (STEM + ".pdf")}')


if __name__ == '__main__':
    main()
