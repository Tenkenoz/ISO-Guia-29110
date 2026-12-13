"""Medición reproducible de pantallas y API; nunca acredita laboratorio por sí sola."""
import csv
import json
import math
import os
import platform
import statistics
import subprocess
import time
from datetime import datetime
from pathlib import Path
from playwright.sync_api import sync_playwright


def summarize(samples):
    ordered = sorted(samples)
    return {"n":len(samples),"min_ms":min(samples),"p50_ms":statistics.median(samples),
            "p95_ms":ordered[math.ceil(.95*len(samples))-1],"max_ms":max(samples)}


def measure(base, front, standard_id, password, evaluator, out):
    out = Path(out)
    records = []
    meta = {"recordedAt":datetime.now().astimezone().isoformat(),"os":platform.platform(),
            "machine":platform.machine(),"cpuModel":platform.processor(),
            "environment":"Equipo local de desarrollo, no laboratorio identificado",
            "frontendMode":"Vite development server, no caché/CDN de Render",
            "urls":{"frontend":front,"api":base},"viewport":{"width":1440,"height":1050},
            "dataset":"14 partes, 78 ítems académicos trazables, 13 del Perfil Básico; respuestas sintéticas",
            "laboratoryAcceptance":False,"coldDefinition":"Contexto privado nuevo, caché HTTP deshabilitada; backend ya arrancado",
            "timingDefinition":"Desde page.goto hasta contenido esperado visible, 13 ítems y dos frames; sesión preparada fuera del cronómetro",
            "network":"Loopback local; incluye navegación y API pero no simula red del laboratorio"}
    try:
        cpu = Path('/proc/cpuinfo').read_text()
        meta['cpuModel'] = next(l.split(':',1)[1].strip() for l in cpu.splitlines() if l.startswith('model name'))
        meta['memoryTotal'] = next(l.strip() for l in Path('/proc/meminfo').read_text().splitlines() if l.startswith('MemTotal:'))
    except (OSError, StopIteration):
        pass
    meta['codeCommit'] = subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()
    routes = {'ficha':'/biblioteca/29110-5-1-2', 'checklist':f'/evaluaciones?standardId={standard_id}&iniciar=1'}
    with sync_playwright() as pw:
        for cycle in (1,2):
            browser = pw.chromium.launch(headless=True)
            meta['browser'] = 'Chromium '+browser.version
            for screen,route in routes.items():
                for mode,amount in [('frio',10),('caliente',30)]:
                    context = None
                    page = None
                    try:
                        for n in range(amount):
                            if context is None:
                                context = browser.new_context(viewport=meta['viewport'],service_workers='block')
                                login = context.request.post(front+'/api/v1/auth/login',data={'email':'evaluador@demo.local','password':password})
                                assert login.status == 200, ('measurement_login',login.status)
                                page = context.new_page()
                                if mode == 'frio':
                                    client = context.new_cdp_session(page)
                                    client.send('Network.enable')
                                    client.send('Network.setCacheDisabled', {'cacheDisabled':True})
                            start = time.perf_counter()
                            page.goto(front+route,wait_until='domcontentloaded',timeout=30000)
                            if screen == 'ficha':
                                page.get_by_role('link',name='Iniciar evaluación',exact=True).wait_for(timeout=30000)
                            else:
                                page.get_by_role('heading',name='Checklist',exact=True).wait_for(timeout=30000)
                                page.wait_for_function("document.querySelectorAll('input[type=radio]').length === 52")
                            page.evaluate('() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r)))')
                            elapsed = (time.perf_counter()-start)*1000
                            records.append({'cycle':cycle,'scenario':screen+'_'+mode,'sample':n+1,'milliseconds':elapsed})
                            if n == 0 and cycle == 1:
                                page.screenshot(path=str(out/f'medicion-{screen}-{mode}.png'),full_page=True)
                            if mode == 'frio':
                                context.close();context=None;page=None
                    finally:
                        if context is not None:context.close()
            browser.close()
    for label,path in [('api_ficha',f'/standards/{standard_id}'),('api_checklist',f'/standards/{standard_id}/checklist')]:
        for n in range(30):
            start=time.perf_counter();response=evaluator.get(base+'/api/v1'+path,timeout=30)
            assert response.status_code==200
            records.append({'cycle':1,'scenario':label,'sample':n+1,'milliseconds':(time.perf_counter()-start)*1000})
    groups={}
    for record in records:groups.setdefault(f"ciclo{record['cycle']}/{record['scenario']}",[]).append(record['milliseconds'])
    result={'environment':meta,'samples':records,'summary':{k:summarize(v) for k,v in groups.items()},
            'verdict':'DIAGNOSTICO_LOCAL; RNF04 de laboratorio no acreditado'}
    (out/'rnf04-diagnostico.json').write_text(json.dumps(result,ensure_ascii=False,indent=2))
    with (out/'rnf04-muestras.csv').open('w',newline='') as f:
        writer=csv.DictWriter(f,fieldnames=['cycle','scenario','sample','milliseconds']);writer.writeheader();writer.writerows(records)
    return result
