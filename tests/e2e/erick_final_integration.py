import io,json,os,secrets,socket,subprocess,time,traceback
from pathlib import Path
import requests
from pypdf import PdfReader
from openpyxl import load_workbook
from playwright.sync_api import sync_playwright

APP=Path(__file__).resolve().parents[2]
ROOT=Path(os.environ.get('ISOGUIA_QA_DIR',str(Path.home()/'.hermes/cache/scratch/isoguia-final-qa')))
ROOT.mkdir(parents=True,exist_ok=True)
OUT=ROOT/'acceptance';OUT.mkdir(exist_ok=True)
container='isoguia-s3-qa-'+secrets.token_hex(4)
children=[];opened=[];result={'checks':[],'limits':['Respuestas y organización sintéticas sobre 78 ítems académicos trazables; no certificación ni validación normativa independiente.','No valida equipo físico distinto, texto íntegro de normas ni laboratorio externo.']}
password=secrets.token_urlsafe(24)

def run(*args,**kwargs):
    return subprocess.run(list(args),check=True,capture_output=True,text=True,**kwargs).stdout.strip()
def port():
    with socket.socket() as s:s.bind(('127.0.0.1',0));return s.getsockname()[1]
def check(name,ok,details=None):
    assert ok,(name,details)
    result['checks'].append({'name':name,'passed':True,'details':details})
def wait_ready(url,proc=None):
    for _ in range(120):
        if proc and proc.poll() is not None:raise RuntimeError('Server exited before readiness')
        try:
            if requests.get(url,timeout=1).status_code==200:return
        except requests.RequestException:pass
        time.sleep(0.5)
    raise TimeoutError(url)
def sql(query):
    return run('docker','exec','-i',container,'psql','-U','isoguia','-d','isoguia','-v','ON_ERROR_STOP=1','-At','-c',query)

try:
    dbpass=secrets.token_urlsafe(24)
    run('docker','run','--detach','--name',container,'--publish','127.0.0.1::5432','--env','POSTGRES_DB=isoguia','--env','POSTGRES_USER=isoguia','--env',f'POSTGRES_PASSWORD={dbpass}','postgres:16-alpine')
    mapping=json.loads(run('docker','inspect',container))[0]['NetworkSettings']['Ports']['5432/tcp'][0]['HostPort']
    for _ in range(60):
        ready=subprocess.run(['docker','exec',container,'pg_isready','-U','isoguia','-d','isoguia'],capture_output=True)
        if ready.returncode==0:break
        time.sleep(.5)
    else:raise TimeoutError('PostgreSQL')
    bp,fp=port(),port();base=f'http://127.0.0.1:{bp}';front=f'http://127.0.0.1:{fp}'
    env=os.environ.copy();env.update(DB_URL=f'jdbc:postgresql://127.0.0.1:{mapping}/isoguia',DB_USERNAME='isoguia',DB_PASSWORD=dbpass,AUTH_JWT_SECRET=secrets.token_urlsafe(48),AUTH_DEMO_ENABLED='true',AUTH_DEMO_PASSWORD=password,AUTH_REFRESH_COOKIE_SECURE='false',CORS_ALLOWED_ORIGINS=front,SERVER_PORT=str(bp),SPRING_PROFILES_ACTIVE='',EVIDENCE_STORAGE_MODE='database',EVIDENCE_STORAGE_PATH=str(ROOT/'evidence-storage'))
    def start_backend():
        log=open(OUT/'backend-runtime.log','a');opened.append(log)
        proc=subprocess.Popen([str(Path(os.environ['JAVA_HOME'])/'bin/java'),'-jar',str(APP/'backend/target/iso-guia-0.0.1-SNAPSHOT.jar')],cwd=APP/'backend',env=env,stdout=log,stderr=subprocess.STDOUT);children.append(proc)
        wait_ready(base+'/actuator/health',proc);return proc
    backend=start_backend()
    cfg=ROOT/'acceptance-vite.config.mjs'
    cfg.write_text(f"export default {{ root: {json.dumps(str(APP/'frontend'))}, server: {{host:'127.0.0.1',port:{fp},strictPort:true,proxy:{{'/api':{json.dumps(base)}}}}} }}\n")
    flog=open(OUT/'frontend-runtime.log','w');opened.append(flog)
    frontend=subprocess.Popen(['node',str(APP/'frontend/node_modules/vite/bin/vite.js'),'--config',str(cfg)],cwd=APP/'frontend',stdout=flog,stderr=subprocess.STDOUT);children.append(frontend)
    wait_ready(front,frontend)
    def login(role):
        s=requests.Session();r=s.post(base+'/api/v1/auth/login',json={'email':f'{role}@demo.local','password':password},timeout=10)
        if r.status_code!=200:raise AssertionError(('login',role,r.status_code,r.text[:300]))
        d=r.json();token=d.get('accessToken') or d.get('token');assert token,d.keys();s.headers['Authorization']='Bearer '+token;return s
    evaluator,admin,consultor=login('evaluador'),login('admin'),login('consultor')
    def api(s,method,path,status=200,**kwargs):
        r=s.request(method,base+'/api/v1'+path,timeout=30,**kwargs);assert r.status_code==status,(method,path,r.status_code,r.text[:500]);return r
    org=api(evaluator,'POST','/organizations',201,json={'name':'QA Sprint 3 — organización sintética','teamSize':4,'targetProfile':'BASICO'}).json();oid=org['id']
    standards=api(evaluator,'GET','/standards?page=0&size=100').json()['content'];standard=next(n for n in standards if n['code']=='29110-5-1-2');sid=standard['id']
    sections=api(evaluator,'GET',f'/standards/{sid}/checklist').json();items=[item for section in sections for item in section['items']];check('basic_13_academic_items',len(items)==13 and all(not i['code'].startswith('DEMO-') for i in items))
    coverage=[]
    for st in standards:
        ss=api(evaluator,'GET',f'/standards/{st["id"]}/checklist').json()
        ii=[i for sec in ss for i in sec['items']]
        coverage.append({'code':st['code'],'items':len(ii)})
    check('fourteen_parts_78_items',len(coverage)==14 and sum(c['items'] for c in coverage)==78 and all(c['items']==(13 if c['code']=='29110-5-1-2' else 5) for c in coverage),coverage)
    (OUT/'checklist-coverage.json').write_text(json.dumps(coverage,ensure_ascii=False,indent=2))
    def assessment(s):return api(s,'POST','/assessments',201,json={'organizationId':oid,'standardId':sid}).json()['id']
    noanswers=assessment(evaluator);m0=api(evaluator,'GET',f'/assessments/{noanswers}/metrics').json();check('no_answers_zero',m0['percentage']==0 and m0['state']=='NO_INICIADO',m0['counts'])
    allna=assessment(evaluator)
    for item in items:api(evaluator,'PUT',f'/assessments/{allna}/responses/{item["id"]}',json={'value':'NA','observation':'Fuera del alcance sintético'})
    mna=api(evaluator,'GET',f'/assessments/{allna}/metrics').json();check('all_na_null',mna['percentage'] is None and mna['state']=='SIN_ITEMS_APLICABLES',mna['counts'])
    aid=assessment(evaluator)
    for item,value in zip(items,['C','P','NC']+['NA']*(len(items)-3)):
        api(evaluator,'PUT',f'/assessments/{aid}/responses/{item["id"]}',json={'value':value,'observation':'Observación sintética con acentos áéíóú — '+value})
    m=api(evaluator,'GET',f'/assessments/{aid}/metrics').json();check('mixed_metrics',m['percentage']==50 and m['state']=='EN_PROGRESO',m['counts'])
    # Real evidence/action APIs, not SQL substitutes.
    path=f'/assessments/{aid}/responses/{items[1]["id"]}'
    action=api(evaluator,'PUT',path+'/improvement-action',json={'description':'Acción sintética persistida: revisar evidencia','finding':'Brecha sintética','priority':'ALTA','status':'ABIERTA'}).json()
    api(evaluator,'PUT',f'/assessments/{aid}/responses/{items[2]["id"]}/improvement-action',json={'description':'Acción sintética persistida: revisar evidencia','finding':'Brecha NC sintética','priority':'MEDIA'})
    ev=api(evaluator,'POST',path+'/evidences',201,json={'url':'https://example.org/evidencia-sintetica','description':'Evidencia sintética de revisión'}).json()
    uploaded=api(evaluator,'POST',path+'/evidences/file',201,files={'file':('revision.txt','código,acción y ñ'.encode(),'text/plain'),'description':(None,'Archivo sintético UTF-8')}).json()
    api(admin,'PUT',f'/evidences/{ev["id"]}',json={'description':'Evidencia sintética editada','observation':'Edición administrativa'})
    edited=api(evaluator,'GET',path+'/evidences').json()
    check('evidence_keeps_original_responsible',next(e for e in edited if e['id']==ev['id'])['responsibleId']==ev['responsibleId'])
    check('file_upload_download_utf8',api(evaluator,'GET',f'/evidences/{uploaded["id"]}/download').content=='código,acción y ñ'.encode())
    check('action_real_history',len(api(evaluator,'GET',path+'/improvement-action/history').json())==1)
    api(consultor,'GET',path+'/evidences',403)
    check('evidence_consultant_denied',True)
    gaps=api(evaluator,'GET',f'/assessments/{aid}/gaps').json();check('gaps_p_nc_actions',len(gaps['gaps'])==2 and all(g.get('improvementAction',{}).get('description') for g in gaps['gaps']),[{'value':g['value'],'actionText':g['actionText']} for g in gaps['gaps']])
    foreign=assessment(admin)
    api(evaluator,'GET',f'/assessments/{foreign}/metrics',403);api(evaluator,'GET',f'/assessments/{foreign}/report?format=pdf',403)
    api(consultor,'GET',f'/assessments/{aid}/metrics');api(consultor,'GET',f'/assessments/{aid}/report?format=pdf',403)
    api(requests.Session(),'GET',f'/assessments/{aid}/metrics',401)
    api(evaluator,'GET',f'/assessments/{aid}/report?format=csv',400)
    api(evaluator,'GET','/dashboard?organizationId=0',400)
    notfound=api(evaluator,'GET','/assessments/99999999/metrics',404).json();check('not_found_uri',notfound['type'].endswith('/not-found'),notfound)
    check('auth_roles_errors',True,'401 anonymous; 403 other evaluator and consultant export; 400 invalid filter/format; 404 missing ID')
    dash=api(evaluator,'GET',f'/dashboard?organizationId={oid}&standardId={sid}').json();row=dash['standards'][0];check('dashboard_owner_latest',row['latestAssessmentId']==aid and row['percentage']==50 and foreign not in [p['assessmentId'] for p in row['trend']],row)
    pdf=api(evaluator,'GET',f'/assessments/{aid}/report?format=pdf');(OUT/'evaluacion-sintetica.pdf').write_bytes(pdf.content)
    parsed=PdfReader(io.BytesIO(pdf.content));text='\n'.join(p.extract_text() for p in parsed.pages)
    check('pdf_real_content',len(parsed.pages)>0 and '50.0' in text and 'Acción sintética persistida' in text and 'Evidencia sintética' in text,{'pages':len(parsed.pages),'bytes':len(pdf.content)})
    xlsx=api(evaluator,'GET',f'/assessments/{aid}/report?format=xlsx');(OUT/'evaluacion-sintetica.xlsx').write_bytes(xlsx.content)
    wb=load_workbook(io.BytesIO(xlsx.content));cells=[c for sh in wb for row in sh for c in row];values='\n'.join(str(c.value) for c in cells if c.value is not None)
    check('xlsx_real_content_no_formula',bool(wb.sheetnames) and 'Acción sintética persistida' in values and 'Evidencia sintética' in values and all(c.data_type!='f' for c in cells),{'sheets':wb.sheetnames,'bytes':len(xlsx.content),'actionDescriptionPresent':'Acción sintética persistida' in values})
    sql(f"UPDATE respuesta SET observacion=repeat('Texto sintético extenso para comprobar paginación y acentos. ',120)||'FIN-DE-TEXTO-LARGO' WHERE evaluacion_id={aid} AND valor='P'")
    longpdf=api(evaluator,'GET',f'/assessments/{aid}/report?format=pdf');(OUT/'paginacion-sintetica.pdf').write_bytes(longpdf.content)
    longparsed=PdfReader(io.BytesIO(longpdf.content));longtext='\n'.join(p.extract_text() for p in longparsed.pages)
    check('pdf_long_content_pagination',len(longparsed.pages)>1 and 'FIN-DE-TEXTO-LARGO' in longtext,{'pages':len(longparsed.pages)})
    sql(f"UPDATE respuesta SET observacion='Observación sintética con acentos áéíóú — P' WHERE evaluacion_id={aid} AND valor='P'")
    backend.terminate();backend.wait(timeout=20);backend=start_backend()
    check('file_persistence_after_restart',api(evaluator,'GET',f'/evidences/{uploaded["id"]}/download').content=='código,acción y ñ'.encode())
    check('action_persistence_after_restart',api(evaluator,'GET',path+'/improvement-action').json()['id']==action['id'])
    restored=api(evaluator,'GET',f'/assessments/{aid}/metrics').json();check('restart_persistence',restored['counts']==m['counts'] and restored['percentage']==m['percentage'])
    latency=[]
    for _ in range(10):
        t=time.perf_counter();api(evaluator,'GET',f'/standards/{sid}/checklist');latency.append((time.perf_counter()-t)*1000)
    result['timing']={'checklist_samples_ms':latency,'scope':'Local QA host sobre checklist académico de 13 ítems; no acredita RNF04 de laboratorio'}
    # Administration on real PostgreSQL, including search and 401/403 errors.
    api(requests.Session(),'GET','/admin/users',401)
    api(evaluator,'GET','/admin/users',403);api(consultor,'GET','/admin/users',403)
    family=api(admin,'POST','/admin/families',201,json={'code':'QA-FINAL','name':'Familia sintética final','sortOrder':1}).json()
    check('admin_family_create_update_delete',api(admin,'PUT',f'/admin/families/{family["id"]}',json={'code':'QA-FINAL','name':'Familia sintética editada','sortOrder':2}).json()['name']=='Familia sintética editada')
    api(admin,'DELETE',f'/admin/families/{family["id"]}',204)
    for query in ['', '?q=', '?q=29110']:
        check('admin_standard_search_'+query,api(admin,'GET','/admin/standards'+query).json()['totalElements']>=14)
    user=api(admin,'POST','/admin/users',201,json={'fullName':'Usuario sintético final','email':'qa-final@example.test','password':secrets.token_urlsafe(22),'role':'CONSULTOR'}).json()
    user['active']=False
    check('admin_user_update',not api(admin,'PUT',f'/admin/users/{user["id"]}',json={'fullName':user['fullName'],'email':user['email'],'role':'EVALUADOR','active':False}).json()['active'])
    check('admin_audit_persisted',len(api(admin,'GET','/admin/audit').json())>=5)
    browser_errors=[];http_errors=[]
    with sync_playwright() as p:
        browser=p.chromium.launch(headless=True)
        ac=browser.new_context(viewport={'width':1440,'height':1050})
        assert ac.request.post(front+'/api/v1/auth/login',data={'email':'admin@demo.local','password':password}).status==200
        ap=ac.new_page();ap.goto(front+'/administracion');ap.get_by_role('heading',name='Administración',exact=True).wait_for()
        ap.get_by_role('tab',name='Familias',exact=True).click();ap.get_by_role('heading',name='Nueva familia',exact=True).wait_for()
        check('browser_admin_tabs',ap.get_by_role('tab',name='Familias',exact=True).get_attribute('aria-selected')=='true')
        ap.get_by_role('tab',name='Familias',exact=True).press('ArrowRight')
        check('browser_admin_keyboard',ap.get_by_role('tab',name='Normas',exact=True).get_attribute('aria-selected')=='true')
        ap.screenshot(path=str(OUT/'admin-desktop.png'),full_page=True)
        ap.set_viewport_size({'width':390,'height':844});ap.screenshot(path=str(OUT/'admin-mobile.png'),full_page=True)
        check('browser_admin_mobile',not ap.evaluate('document.documentElement.scrollWidth>innerWidth'))
        ac.close()
        context=browser.new_context(viewport={'width':1440,'height':1050},accept_downloads=True)
        lr=context.request.post(front+'/api/v1/auth/login',data={'email':'evaluador@demo.local','password':password});check('browser_real_login_api',lr.status==200)
        page=context.new_page();page.on('pageerror',lambda e:browser_errors.append(str(e)))
        page.on('response',lambda r:http_errors.append({'url':r.url.split('?')[0],'status':r.status}) if r.status>=500 else None)
        page.goto(front+'/tablero');page.get_by_role('heading',name='Tablero y reportes').wait_for()
        page.get_by_label('Organización',exact=True).select_option(str(oid));page.get_by_label('Norma',exact=True).select_option(str(sid))
        page.get_by_role('button',name='Ver desglose de 29110-5-1-2',exact=True).click();page.get_by_role('heading',name='Desglose por apartado',exact=True).wait_for()
        page.get_by_role('table',name='Brechas y acciones',exact=True).wait_for();check('browser_dashboard_sections_gaps',page.get_by_role('table',name='Brechas y acciones',exact=True).get_by_text('Acción sintética persistida: revisar evidencia').count()==2)
        page.screenshot(path=str(OUT/'tablero-desktop.png'),full_page=True)
        with page.expect_download() as down:page.get_by_role('button',name='Descargar PDF de 29110-5-1-2',exact=True).click()
        downloaded=down.value;downloaded.save_as(str(OUT/'browser-export.pdf'));check('browser_pdf_download',downloaded.failure() is None and (OUT/'browser-export.pdf').read_bytes().startswith(b'%PDF'))
        page.reload();page.get_by_role('button',name='Ver desglose de 29110-5-1-2',exact=True).wait_for();check('browser_reload',page.get_by_role('article',name='Norma 29110-5-1-2',exact=True).get_by_text('50.0 %',exact=True).count()>0)
        page.get_by_label('Norma',exact=True).select_option(str(sid));page.get_by_role('button',name='Ver desglose de 29110-5-1-2',exact=True).wait_for()
        page.set_viewport_size({'width':390,'height':844});page.get_by_role('button',name='Ver desglose de 29110-5-1-2',exact=True).click();page.get_by_role('heading',name='Desglose por apartado',exact=True).wait_for();page.screenshot(path=str(OUT/'tablero-mobile.png'),full_page=True)
        overflow=page.evaluate('document.documentElement.scrollWidth>innerWidth');check('mobile_no_page_overflow',not overflow)
        page.set_viewport_size({'width':1440,'height':1050})
        page.goto(front+'/biblioteca/29110-5-1-2');page.get_by_role('link',name='Iniciar evaluación',exact=True).wait_for()
        page.screenshot(path=str(OUT/'ficha.png'),full_page=True)
        page.evaluate("window.qaClicks=0; document.addEventListener('click',()=>window.qaClicks++)")
        page.get_by_role('link',name='Iniciar evaluación',exact=True).click()
        page.get_by_role('heading',name='Checklist',exact=True).wait_for()
        first=page.locator('input[type=radio][value=P]').first
        with page.expect_response(lambda r: '/responses/' in r.url and r.request.method=='PUT' and r.status==200):first.click()
        clicks=page.evaluate('window.qaClicks')
        check('rnf01_mark_from_ficha_two_clicks',clicks==2,{'clicks':clicks,'scope':'Chromium local, organización existente; marca real persistida por HTTP'})
        page.screenshot(path=str(OUT/'checklist-acciones.png'),full_page=True)
        context.close()
        cc=browser.new_context();lr=cc.request.post(front+'/api/v1/auth/login',data={'email':'consultor@demo.local','password':password});assert lr.status==200
        cp=cc.new_page();cp.goto(front+'/tablero');cp.get_by_role('heading',name='Tablero y reportes').wait_for();cp.get_by_label('Organización',exact=True).select_option(str(oid));cp.get_by_label('Norma',exact=True).select_option(str(sid));cp.get_by_role('button',name='Ver desglose de 29110-5-1-2',exact=True).wait_for();check('browser_consultor_no_export',cp.get_by_role('button',name='Descargar PDF de 29110-5-1-2',exact=True).count()==0)
        cc.close();browser.close()
    check('browser_no_js_or_500_errors',not browser_errors and not http_errors,{'pageErrors':browser_errors,'http500':http_errors})
    result['ids']={'organizationId':oid,'standardId':sid,'assessmentId':aid,'allNaId':allna}
    if os.environ.get('ISOGUIA_MEASURE_RNF04') == '1':
        from measure_rnf04 import measure
        measured=measure(base,front,sid,password,evaluator,OUT)
        result['measurementSummary']=measured['summary']
    result['passed']=True
except Exception as e:
    result['passed']=False;result['error']=str(e);result['traceback']=traceback.format_exc();raise
finally:
    for proc in reversed(children):
        if proc.poll() is None:
            proc.terminate()
            try:proc.wait(timeout=15)
            except subprocess.TimeoutExpired:proc.kill();proc.wait()
    subprocess.run(['docker','rm','-f',container],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
    for f in opened:f.close()
    (OUT/'acceptance.json').write_text(json.dumps(result,ensure_ascii=False,indent=2))
    print(json.dumps({'passed':result.get('passed'), 'checks':len(result['checks']),'error':result.get('error'),'artifact':str(OUT/'acceptance.json')},ensure_ascii=False))
