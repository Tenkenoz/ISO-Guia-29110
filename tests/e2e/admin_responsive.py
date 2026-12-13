import io,json,os,secrets,socket,subprocess,time,traceback
from pathlib import Path
import requests
from pypdf import PdfReader
from openpyxl import load_workbook
from playwright.sync_api import sync_playwright

APP=Path(__file__).resolve().parents[2]
ROOT=Path(os.environ.get('ISOGUIA_QA_DIR',str(Path.home()/'.hermes/cache/scratch/isoguia-admin-responsive')))
ROOT.mkdir(parents=True,exist_ok=True)
OUT=ROOT/'acceptance';OUT.mkdir(exist_ok=True)
container='isoguia-s3-qa-'+secrets.token_hex(4)
children=[];opened=[];result={'checks':[],'limits':['Prueba local de administración; no acredita auditoría completa de accesibilidad ni instalación externa.']}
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
    env=os.environ.copy();env.update(DB_URL=f'jdbc:postgresql://127.0.0.1:{mapping}/isoguia',DB_USERNAME='isoguia',DB_PASSWORD=dbpass,AUTH_JWT_SECRET=secrets.token_urlsafe(48),AUTH_DEMO_ENABLED='true',AUTH_DEMO_PASSWORD=password,AUTH_REFRESH_COOKIE_SECURE='false',CORS_ALLOWED_ORIGINS=front,SERVER_PORT=str(bp),SPRING_PROFILES_ACTIVE='demo',EVIDENCE_STORAGE_PATH=str(ROOT/'evidence-storage'))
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
    with sync_playwright() as p:
        browser=p.chromium.launch(headless=True)
        context=browser.new_context(viewport={'width':390,'height':844})
        assert context.request.post(front+'/api/v1/auth/login',data={'email':'admin@demo.local','password':password}).status==200
        page=context.new_page();page.goto(front+'/administracion');page.get_by_role('heading',name='Administración',exact=True).wait_for()
        for label in ['Usuarios y roles','Familias','Normas','Apartados e ítems','Auditoría']:
            page.get_by_role('tab',name=label,exact=True).click();page.wait_for_load_state('networkidle')
            widths=page.evaluate('({viewport:innerWidth,page:document.documentElement.scrollWidth})')
            check('mobile_'+label,widths['page']<=widths['viewport'],widths)
            if label=='Normas':page.screenshot(path=str(OUT/'admin-normas-mobile.png'),full_page=True)
        context.close();browser.close()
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
