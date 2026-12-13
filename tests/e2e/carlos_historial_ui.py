"""Aceptación de historial, cierre, reapertura y comparación (#15, RF-14) en un navegador real.

Requiere la aplicación con el perfil `demo` (checklist sintético NO NORMATIVO de 29110-5-1-2),
usuarios de demostración (AUTH_DEMO_ENABLED=true) y acceso a la base para simular un cambio de
checklist, porque la administración de contenido (#23) todavía no existe. Variables de entorno:
  ISOGUIA_QA_BASE      URL del frontend (por defecto http://localhost:5173)
  ISOGUIA_QA_PASSWORD  contraseña de demostración (AUTH_DEMO_PASSWORD); obligatoria
  ISOGUIA_QA_PSQL      comando psql para la base de QA, p. ej.
                       "docker exec -i isoguia-qa psql -U isoguia -d isoguia -v ON_ERROR_STOP=1"
  CHROMIUM_PATH        ejecutable de Chromium (opcional; por defecto el de Playwright)
Uso: python tests/e2e/carlos_historial_ui.py docs/testing/evidence/s3-carlos
"""
import datetime
import json
import os
import re
import shlex
import subprocess
import sys
from pathlib import Path

import requests
from playwright.sync_api import sync_playwright

BASE = os.environ.get('ISOGUIA_QA_BASE', 'http://localhost:5173').rstrip('/')
API = f'{BASE}/api/v1'
OUT = Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)
PASSWORD = os.environ['ISOGUIA_QA_PASSWORD']
PSQL = shlex.split(os.environ['ISOGUIA_QA_PSQL'])
FECHA_EC = re.compile(r'\d{2}/\d{2}/\d{4} \d{2}:\d{2}')
checks, js_errors, http_errors = [], [], []


def check(name, ok, detail=''):
    checks.append({'check': name, 'ok': bool(ok), 'detail': detail})
    print(('OK  ' if ok else 'FAIL') + ' ' + name + (f' — {detail}' if detail else ''))


def sql(statement):
    return subprocess.run(PSQL + ['-tA', '-c', statement], check=True, capture_output=True, text=True).stdout.strip()


def token(email):
    r = requests.post(f'{API}/auth/login', json={'email': email, 'password': PASSWORD}, timeout=15)
    r.raise_for_status()
    return {'Authorization': f"Bearer {r.json()['accessToken']}"}


def api(method, path, headers, body=None, expected=200):
    r = requests.request(method, f'{API}{path}', headers=headers, json=body, timeout=15)
    if r.status_code != expected:
        raise AssertionError(f'{method} {path}: {r.status_code} {r.text[:300]}')
    return r.json() if r.content else None


def login(page, email):
    page.goto(f'{BASE}/login')
    page.get_by_placeholder('nombre@empresa.com').fill(email)
    page.get_by_placeholder('Tu contraseña').fill(PASSWORD)
    page.get_by_role('button', name='Ingresar').click()
    page.wait_for_url(lambda url: '/login' not in url, timeout=15000)


def fila(page, assessment_id):
    tabla = page.get_by_role('table', name='Historial de evaluaciones')
    return tabla.get_by_role('row').filter(has=page.get_by_text(f'#{assessment_id}', exact=True))


def historial_filtrado(page, organizacion):
    page.goto(f'{BASE}/historial')
    page.get_by_role('option', name=organizacion).wait_for(state='attached', timeout=15000)
    page.get_by_label('Organización').select_option(label=organizacion)
    page.get_by_role('button', name='Aplicar filtros').click()
    page.get_by_role('table', name='Historial de evaluaciones').wait_for(timeout=15000)
    page.wait_for_timeout(300)


# ---------- Preparación por API (evaluador de demostración) ----------
evaluador = token('evaluador@demo.local')
consultor = token('consultor@demo.local')
marca = datetime.datetime.now().strftime('%Y%m%d%H%M%S')
organizacion = f'Organización QA historial {marca}'
org = api('POST', '/organizations', evaluador, {'name': organizacion, 'teamSize': 5, 'targetProfile': 'BASICO'}, 201)
norma = next(s for s in api('GET', '/standards?page=0&size=100', evaluador)['content'] if s['code'] == '29110-5-1-2')
items = [i for sec in api('GET', f"/standards/{norma['id']}/checklist", evaluador) for i in sec['items']]
check('Checklist DEMO disponible para 29110-5-1-2', len(items) >= 2, f'{len(items)} ítems')

cerrada = api('POST', '/assessments', evaluador, {'organizationId': org['id'], 'standardId': norma['id']}, 201)
for n, item in enumerate(items[:-1]):
    api('PUT', f"/assessments/{cerrada['id']}/responses/{item['id']}", evaluador,
        {'value': 'P' if n == 0 else 'C', 'observation': 'Respuesta de QA'})
r = requests.post(f"{API}/assessments/{cerrada['id']}/finalize", headers=evaluador, timeout=15)
check('API: finalizar con un ítem pendiente responde 409', r.status_code == 409 and 'Falta 1 ítem' in r.text, r.text[:120])
r = requests.post(f"{API}/assessments/{cerrada['id']}/finalize", headers=consultor, timeout=15)
check('API: el consultor no puede finalizar (403)', r.status_code == 403, str(r.status_code))

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path=os.environ.get('CHROMIUM_PATH') or None, headless=True)

    def contexto(width=1366, height=900):
        ctx = browser.new_context(viewport={'width': width, 'height': height}, locale='es-EC',
                                  timezone_id='America/Guayaquil')
        page = ctx.new_page()
        page.on('pageerror', lambda e: js_errors.append(str(e)))
        page.on('response', lambda resp: http_errors.append(
            f'{resp.status} {resp.request.method} {resp.url.replace(BASE, "")}') if resp.status >= 400 else None)
        return ctx, page

    # ---------- Evaluador: responder el último ítem y finalizar en la interfaz ----------
    ctx, page = contexto()
    login(page, 'evaluador@demo.local')
    page.goto(f'{BASE}/evaluaciones')
    page.get_by_role('button', name=re.compile(re.escape(organizacion))).first.click()
    finalizar = page.get_by_role('button', name='Finalizar evaluación')
    finalizar.wait_for(timeout=15000)
    check('Finalizar deshabilitado con ítems pendientes', finalizar.is_disabled(),
          page.get_by_text(re.compile(r'Respondidos \d+ de \d+')).inner_text())
    ultimo = page.locator('li.library-detail-card').filter(has=page.get_by_role('heading', name=re.compile(re.escape(items[-1]['code']))))
    ultimo.get_by_label('Cumple', exact=True).click()
    page.get_by_role('status').filter(has_text='Respuesta guardada').wait_for(timeout=15000)
    finalizar.click()
    nota = page.get_by_role('note')
    nota.wait_for(timeout=15000)
    check('Evaluación finalizada desde la interfaz con fecha de Ecuador', 'Evaluación finalizada el' in nota.inner_text()
          and FECHA_EC.search(nota.inner_text()) is not None, nota.inner_text()[:120])
    check('Evaluación finalizada queda en solo lectura', ultimo.get_by_label('No cumple', exact=True).is_disabled()
          and page.get_by_role('button', name='Finalizar evaluación').count() == 0)
    r = requests.put(f"{API}/assessments/{cerrada['id']}/responses/{items[0]['id']}", headers=evaluador,
                     json={'value': 'NC'}, timeout=15)
    check('API: editar una finalizada responde 409', r.status_code == 409, r.text[:120])
    page.evaluate('window.scrollTo(0, 0)'); page.wait_for_timeout(300)
    page.screenshot(path=str(OUT / 'historial-finalizada.png'), full_page=True)

    # Segunda evaluación en curso (misma organización y norma)
    abierta = api('POST', '/assessments', evaluador, {'organizationId': org['id'], 'standardId': norma['id']}, 201)
    api('PUT', f"/assessments/{abierta['id']}/responses/{items[0]['id']}", evaluador, {'value': 'C'})
    congelado = api('GET', f"/assessments/{cerrada['id']}/metrics", evaluador)
    en_curso_antes = api('GET', f"/assessments/{abierta['id']}/metrics", evaluador)

    # ---------- Cambio de checklist (SQL de QA; #23 aún no ofrece administración) ----------
    seccion = sql(f"SELECT a.id FROM apartado a JOIN item_verificacion i ON i.apartado_id=a.id WHERE i.id={items[0]['id']}")
    sql("INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) "
        f"VALUES ({seccion},'QA-HIST-{marca}','Ítem agregado por QA (DEMO, no normativo)',NULL,'DEMO',999,TRUE)")
    try:
        historial_filtrado(page, organizacion)
        f_cerrada, f_abierta = fila(page, cerrada['id']), fila(page, abierta['id'])
        texto_cerrada, texto_abierta = f_cerrada.inner_text(), f_abierta.inner_text()
        pct_congelado = f"{congelado['percentage']:.1f} %"
        check('Historial: la finalizada conserva su porcentaje tras cambiar el checklist',
              'Finalizada' in texto_cerrada and pct_congelado in texto_cerrada, texto_cerrada.replace('\n', ' | '))
        en_curso = api('GET', f"/assessments/{abierta['id']}/metrics", evaluador)
        check('Historial: la evaluación en curso se recalcula con el checklist nuevo',
              'En curso' in texto_abierta and en_curso['counts']['totalItems'] == en_curso_antes['counts']['totalItems'] + 1
              and f"{en_curso['percentage']:.1f} %" in texto_abierta, texto_abierta.replace('\n', ' | '))
        check('Historial: fechas de inicio y cierre en formato de Ecuador', len(FECHA_EC.findall(texto_cerrada)) == 2,
              str(FECHA_EC.findall(texto_cerrada)))
        check('Historial: muestra el responsable', 'Evaluador de demostración' in texto_cerrada)
        despues = api('GET', f"/assessments/{cerrada['id']}/metrics", evaluador)
        check('Finalizada: el desglose por apartado no cambia tras agregar un ítem',
              despues['bySection'] == congelado['bySection'] and despues['counts'] == congelado['counts'],
              f"{sum(s['applicableItems'] for s in despues['bySection'])} ítems aplicables en el desglose")
        pagina = api('GET', f"/assessments/history?organizationId={org['id']}&size=1", consultor)
        check('API: el historial pagina (size=1 → 1 de 2, 2 páginas)',
              len(pagina['content']) == 1 and pagina['totalElements'] == 2 and pagina['totalPages'] == 2,
              f"{len(pagina['content'])} en página, {pagina['totalElements']} en total, {pagina['totalPages']} páginas")
        r = requests.get(f'{API}/assessments/history', headers=consultor, params={'size': 101}, timeout=15)
        check('API: size fuera de 1..100 responde 400', r.status_code == 400, str(r.status_code))

        # Comparar (la más antigua es la base)
        page.get_by_label(f"Comparar evaluación #{cerrada['id']}").check()
        page.get_by_label(f"Comparar evaluación #{abierta['id']}").check()
        page.get_by_role('button', name='Comparar seleccionadas').click()
        panel = page.get_by_role('region', name='Comparación de evaluaciones')
        panel.wait_for(timeout=15000)
        diferencia = round(en_curso['percentage'] - congelado['percentage'], 1)
        texto_panel = panel.inner_text()
        check('Comparación: diferencia en puntos y tendencia', f'Diferencia: {"+" if diferencia > 0 else ""}{diferencia:.1f} puntos porcentuales' in texto_panel
              and any(t in texto_panel for t in ['Mejora', 'Retroceso', 'Sin cambio']), texto_panel.replace('\n', ' | ')[:300])
        check('Comparación: indica el cambio o la permanencia del estado', 'El estado' in texto_panel)
        page.evaluate('window.scrollTo(0, 0)'); page.wait_for_timeout(300)
        page.screenshot(path=str(OUT / 'historial-desktop.png'), full_page=True)

        # Filtro por fechas (día de hoy en Ecuador) y por registro
        hoy = datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=-5))).date().isoformat()
        page.get_by_label('Inicio desde').fill(hoy)
        page.get_by_label('Inicio hasta').fill(hoy)
        page.get_by_label('Registro').select_option('FINALIZADA')
        page.get_by_role('button', name='Aplicar filtros').click()
        page.wait_for_timeout(800)
        filas = page.get_by_role('table', name='Historial de evaluaciones').get_by_role('row').count() - 1
        check('Filtro por día de Ecuador y estado FINALIZADA', filas == 1 and fila(page, cerrada['id']).count() == 1, f'{filas} fila(s)')
        paginacion = page.get_by_role('navigation', name='Paginación del historial').inner_text()
        check('Historial: muestra el conteo y la página', 'Mostrando 1–1 de 1' in paginacion and 'Página 1 de 1' in paginacion,
              paginacion.replace('\n', ' '))
        ctx.close()

        # ---------- Consultor: consulta y compara, sin reabrir ----------
        ctx, page = contexto()
        login(page, 'consultor@demo.local')
        historial_filtrado(page, organizacion)
        check('Consultor ve el historial completo de la organización', fila(page, cerrada['id']).count() == 1 and fila(page, abierta['id']).count() == 1)
        check('Consultor no tiene acción Reabrir', page.get_by_role('button', name=re.compile('Reabrir')).count() == 0)
        r = requests.post(f"{API}/assessments/{cerrada['id']}/reopen", headers=consultor, json={'reason': 'x'}, timeout=15)
        check('API: el consultor no puede reabrir (403)', r.status_code == 403, str(r.status_code))
        ctx.close()

        # ---------- Administrador: reabre con motivo ----------
        ctx, page = contexto()
        login(page, 'admin@demo.local')
        historial_filtrado(page, organizacion)
        page.get_by_role('button', name=f"Reabrir evaluación #{cerrada['id']}").click()
        confirmar = page.get_by_role('button', name='Confirmar reapertura')
        check('Reabrir exige motivo', confirmar.is_disabled())
        page.get_by_label('Motivo de la reapertura').fill('Corregir la respuesta parcial tras revisión de QA')
        confirmar.click()
        page.get_by_role('status').filter(has_text='reabierta').wait_for(timeout=15000)
        fila(page, cerrada['id']).get_by_text('Reabierta 1 vez').wait_for(timeout=15000)
        texto = fila(page, cerrada['id']).inner_text()
        check('Tras reabrir: en curso y con reapertura registrada', 'En curso' in texto and 'Reabierta 1 vez' in texto, texto.replace('\n', ' | '))
        fila(page, cerrada['id']).get_by_text('Reabierta 1 vez').click()
        detalle = fila(page, cerrada['id']).inner_text()
        check('Reapertura muestra quién, motivo y resultado anterior',
              'Administrador de demostración' in detalle and 'Corregir la respuesta parcial' in detalle
              and f'Resultado anterior: {pct_congelado}' in detalle, detalle.replace('\n', ' | ')[:300])
        ctx.close()

        # ---------- Evaluador: corrige y vuelve a finalizar ----------
        ctx, page = contexto()
        login(page, 'evaluador@demo.local')
        page.goto(f'{BASE}/evaluaciones')
        page.get_by_role('button', name=re.compile(re.escape(organizacion))).last.click()
        page.get_by_role('heading', name='Checklist').wait_for(timeout=15000)
        nuevo = page.locator('li.library-detail-card').filter(has=page.get_by_role('heading', name=re.compile(f'QA-HIST-{marca}')))
        nuevo.get_by_label('Cumple', exact=True).click()
        page.get_by_role('status').filter(has_text='Respuesta guardada').wait_for(timeout=15000)
        primero = page.locator('li.library-detail-card').filter(has=page.get_by_role('heading', name=re.compile(re.escape(items[0]['code']))))
        primero.get_by_label('Cumple', exact=True).click()
        page.get_by_role('status').filter(has_text='Respuesta guardada').wait_for(timeout=15000)
        page.get_by_role('button', name='Finalizar evaluación').click()
        page.get_by_role('note').wait_for(timeout=15000)
        historial_filtrado(page, organizacion)
        texto = fila(page, cerrada['id']).inner_text()
        check('Tras corregir y finalizar: nuevo resultado congelado y reapertura conservada',
              'Finalizada' in texto and '100.0 %' in texto and 'Reabierta 1 vez' in texto, texto.replace('\n', ' | '))
        ctx.close()

        # ---------- Vista móvil ----------
        ctx, page = contexto(390, 844)
        login(page, 'consultor@demo.local')
        historial_filtrado(page, organizacion)
        page.evaluate('window.scrollTo(0, 0)'); page.wait_for_timeout(300)
        page.screenshot(path=str(OUT / 'historial-mobile.png'), full_page=True)
        check('Vista móvil del historial', page.get_by_role('heading', name='Historial de evaluaciones').is_visible())
        ctx.close()
    finally:
        # Se retira el ítem de QA (sin respuestas de evaluaciones ajenas).
        sql(f"DELETE FROM respuesta WHERE item_id IN (SELECT id FROM item_verificacion WHERE codigo='QA-HIST-{marca}')")
        sql(f"DELETE FROM item_verificacion WHERE codigo='QA-HIST-{marca}'")
    browser.close()

# 401: refresh antes de iniciar sesión. 409/403: negativos intencionales de este guion.
esperados = re.compile(r'^(401 POST /api/v1/auth/refresh)$')
inesperados = [e for e in http_errors if not esperados.match(e)]
check('Sin errores de JavaScript', not js_errors, '; '.join(js_errors)[:300])
check('Sin errores HTTP inesperados en el navegador', not inesperados, '; '.join(inesperados)[:300])

resultado = {
    'generatedAt': datetime.datetime.now(datetime.timezone.utc).isoformat(),
    'base': BASE,
    'note': 'Datos sintéticos (perfil demo, NO NORMATIVOS). El cambio de checklist se simula por SQL porque la administración de contenido (#23) aún no existe.',
    'passed': sum(c['ok'] for c in checks),
    'total': len(checks),
    'checks': checks,
    'httpErrorsSeen': http_errors,
}
(OUT / 'historial-ui.json').write_text(json.dumps(resultado, ensure_ascii=False, indent=2) + '\n')
print(f"{resultado['passed']}/{resultado['total']} comprobaciones")
sys.exit(0 if resultado['passed'] == resultado['total'] else 1)
