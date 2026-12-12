"""Aceptación de la ficha de norma (#15, RF-02/RF-04) en un navegador real.

Requiere la aplicación levantada con el catálogo sembrado por Flyway y los usuarios de
demostración (AUTH_DEMO_ENABLED=true). Variables de entorno:
  ISOGUIA_QA_BASE      URL del frontend (por defecto http://localhost:5173)
  ISOGUIA_QA_PASSWORD  contraseña de demostración (AUTH_DEMO_PASSWORD); obligatoria
  CHROMIUM_PATH        ejecutable de Chromium (opcional; por defecto el de Playwright)
Uso: python tests/e2e/carlos_ficha_ui.py docs/testing/evidence/s3-carlos
"""
import json, os, sys, datetime
from pathlib import Path
from playwright.sync_api import sync_playwright

BASE = os.environ.get('ISOGUIA_QA_BASE', 'http://localhost:5173').rstrip('/')
OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)
password = os.environ['ISOGUIA_QA_PASSWORD']
checks, js_errors, http_errors = [], [], []

def check(name, ok, detail=''):
    checks.append({'check': name, 'ok': bool(ok), 'detail': detail})
    print(('OK  ' if ok else 'FAIL') + ' ' + name + (f' — {detail}' if detail else ''))

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH') or None, headless=True)
    ctx = browser.new_context(viewport={'width': 1366, 'height': 900}, locale='es-EC', timezone_id='America/Guayaquil')
    page = ctx.new_page()
    page.on('pageerror', lambda e: js_errors.append(str(e)))
    page.on('response', lambda r: http_errors.append(f'{r.status} {r.request.method} {r.url.replace(BASE, "")}') if r.status >= 400 else None)

    page.goto(f'{BASE}/login')
    page.get_by_placeholder('nombre@empresa.com').fill('consultor@demo.local')
    page.get_by_placeholder('Tu contraseña').fill(password)
    page.get_by_role('button', name='Ingresar').click()
    page.wait_for_url(lambda url: '/login' not in url, timeout=15000)

    # Ficha 29110-5-1-2 abierta desde la biblioteca
    page.goto(f'{BASE}/biblioteca')
    page.get_by_role('region', name='Catálogo').get_by_role('link', name='29110-5-1-2').first.click()
    h1 = page.get_by_role('heading', level=1)
    h1.wait_for(timeout=15000)
    check('Abre la ficha desde la biblioteca', h1.inner_text() == 'Guía del Perfil Básico', page.url)
    for titulo in ['Propósito', 'Audiencia y perfiles', 'Introducción', 'Contenido principal', 'Fuente citada']:
        texto = page.get_by_role('region', name=titulo).inner_text().replace(titulo, '', 1).strip()
        check(f'Sección «{titulo}» con texto', len(texto) > 20 and 'Sin información' not in texto, f'{len(texto)} caracteres')
    acceso = page.get_by_role('region', name='Acceso oficial')
    enlace = acceso.get_by_role('link', name='Abrir sitio oficial')
    check('Botón oficial apunta a ISO en pestaña nueva y seguro',
          enlace.get_attribute('href') == 'https://www.iso.org/standard/51153.html'
          and enlace.get_attribute('target') == '_blank' and 'noopener' in (enlace.get_attribute('rel') or ''),
          enlace.get_attribute('href'))
    check('Tipo de acceso visible', 'Acceso por verificar' in acceso.inner_text())
    check('Verificación en hora de Ecuador', '09/12/2026 13:24' in acceso.inner_text())
    relacionadas = page.get_by_role('region', name='Normas relacionadas').inner_text()
    check('Relaciones en ambos sentidos (salientes e inversas)', all(t in relacionadas for t in ['Es guía de', 'Amplía', 'Ampliada por', 'Complementada por']),
          relacionadas.replace('\n', ' | ')[:300])
    page.evaluate('window.scrollTo(0, 0)'); page.wait_for_timeout(400)
    page.screenshot(path=str(OUT / 'ficha-desktop.png'), full_page=True)

    # Navegación por una relación
    page.get_by_role('region', name='Normas relacionadas').get_by_role('link', name='29110-4-1', exact=False).first.click()
    page.wait_for_function("document.querySelector('h1') && document.querySelector('h1').innerText !== 'Guía del Perfil Básico'", timeout=15000)
    check('Navega a la norma relacionada', '/biblioteca/' in page.url and page.get_by_role('heading', level=1).inner_text() != 'Guía del Perfil Básico',
          page.get_by_role('heading', level=1).inner_text())

    # Ruta por código y 404
    page.goto(f'{BASE}/biblioteca/29110-5-1-2')
    page.get_by_role('heading', level=1).wait_for(timeout=15000)
    check('Acepta el código en la URL', page.get_by_role('heading', level=1).inner_text() == 'Guía del Perfil Básico')
    page.goto(f'{BASE}/biblioteca/999999')
    page.get_by_role('heading', name='Página no encontrada (404)').wait_for(timeout=15000)
    check('Norma inexistente muestra 404', True)

    # Las 14 partes abren su ficha con botón oficial
    ids = page.evaluate("fetch('/api/v1/standards?size=100').then(r => r.json()).then(d => d.content.map(s => [s.id, s.code]))")
    sin_boton = []
    for sid, code in ids:
        page.goto(f'{BASE}/biblioteca/{sid}')
        page.get_by_role('heading', level=1).wait_for(timeout=15000)
        if page.get_by_role('link', name='Abrir sitio oficial').count() != 1:
            sin_boton.append(code)
    check(f'Las {len(ids)} partes muestran ficha y botón oficial', len(ids) == 14 and not sin_boton, ', '.join(sin_boton) or 'todas')

    # Vista móvil
    movil = browser.new_context(viewport={'width': 390, 'height': 844}, locale='es-EC', timezone_id='America/Guayaquil',
                                is_mobile=True)
    mp = movil.new_page()
    mp.goto(f'{BASE}/login')
    mp.get_by_placeholder('nombre@empresa.com').fill('consultor@demo.local')
    mp.get_by_placeholder('Tu contraseña').fill(password)
    mp.get_by_role('button', name='Ingresar').click()
    mp.wait_for_url(lambda url: '/login' not in url, timeout=15000)
    mp.goto(f'{BASE}/biblioteca/29110-5-1-2')
    mp.get_by_role('heading', level=1).wait_for(timeout=15000)
    ancho = mp.evaluate('document.documentElement.scrollWidth')
    check('Móvil sin desbordamiento horizontal', ancho <= 390, f'scrollWidth={ancho}')
    mp.evaluate('window.scrollTo(0, 0)'); mp.wait_for_timeout(400)
    mp.screenshot(path=str(OUT / 'ficha-mobile.png'), full_page=True)

    check('Sin errores de JavaScript', not js_errors, '; '.join(js_errors)[:300])
    # Esperados: 401 al intentar restaurar la sesión antes de iniciarla y 404 de la norma inexistente.
    esperados = ('401 POST /api/v1/auth/refresh', '404 GET /api/v1/standards/999999')
    inesperados = [e for e in http_errors if not e.startswith(esperados)]
    check('Solo errores HTTP esperados', not inesperados, '; '.join(http_errors)[:300])
    browser.close()

resultado = {
    'fecha': datetime.datetime.now(datetime.timezone.utc).isoformat(timespec='seconds'),
    'entorno': 'Backend JAR + PostgreSQL 16 (Flyway V1–V4 y R__) + frontend Vite + Chromium sin interfaz; usuario consultor de demostración',
    'aprobadas': sum(c['ok'] for c in checks), 'total': len(checks), 'comprobaciones': checks,
}
(OUT / 'ficha-ui.json').write_text(json.dumps(resultado, ensure_ascii=False, indent=2) + '\n')
print(f"{resultado['aprobadas']}/{resultado['total']} aprobadas")
sys.exit(0 if resultado['aprobadas'] == resultado['total'] else 1)
