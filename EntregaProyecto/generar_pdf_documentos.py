from pathlib import Path
import subprocess, re, base64, mimetypes
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parent
jobs=[('03_Informe_tecnico/Informe_tecnico_fuente.md','03_Informe_tecnico/Informe_tecnico_ISO_Guia_29110.pdf',True),('05_Manuales/Manual_tecnico_fuente.md','05_Manuales/Manual_tecnico_instalacion.pdf',False)]
with sync_playwright() as p:
    browser=p.chromium.launch(headless=True,args=['--no-sandbox'])
    for source,dest,apa in jobs:
        f=root/source
        body=subprocess.check_output(['pandoc',str(f),'-t','html5'],text=True)
        def embed(m):
            asset=f.parent/m.group(1)
            if not asset.is_file(): return m.group(0)
            mime=mimetypes.guess_type(str(asset))[0] or 'image/png'
            return 'src="data:'+mime+';base64,'+base64.b64encode(asset.read_bytes()).decode()+'"'
        body=re.sub(r'src="([^"]+)"',embed,body)
        css='''@page{size:A4;margin:25.4mm}*{box-sizing:border-box}body{font-family:"Times New Roman",serif;font-size:12pt;line-height:1.5;color:#17243b}h1{font-size:20pt;line-height:1.25;margin-bottom:24pt}h2{font-size:15pt;margin-top:22pt}h3{font-size:13pt}h1,h2,h3{break-after:avoid}img{max-width:100%;max-height:220mm;object-fit:contain}figure{margin:15pt 0;break-inside:avoid}figcaption{font-size:10pt}table{border-collapse:collapse;width:100%;font-size:9pt;line-height:1.3;overflow-wrap:anywhere}td,th{border:1px solid #cbd5df;padding:5pt;vertical-align:top}thead{display:table-header-group}tr{break-inside:avoid}pre{white-space:pre-wrap;overflow-wrap:anywhere;font-size:8pt;line-height:1.3;background:#f4f6f8;padding:8pt}code{overflow-wrap:anywhere}a{color:#087f8c}blockquote{margin:10pt 0;padding:8pt 12pt;border-left:3pt solid #087f8c;font-size:10pt}'''
        if not apa: css+='body{font-family:"DejaVu Sans",sans-serif;font-size:10pt;line-height:1.45}'
        page=browser.new_page()
        page.set_content('<html><head><meta charset="utf-8"><base href="'+f.parent.as_uri()+'/"><style>'+css+'</style></head><body>'+body+'</body></html>',wait_until='networkidle')
        page.pdf(path=str(root/dest),format='A4',print_background=True,display_header_footer=True,header_template='<span></span>',footer_template='<div style="width:100%;text-align:center;font-size:9px;color:#53667b"><span class="pageNumber"></span></div>',margin={'top':'25.4mm','bottom':'25.4mm','left':'25.4mm','right':'25.4mm'})
        page.close()
        print(dest)
    browser.close()
