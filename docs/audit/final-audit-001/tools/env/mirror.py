import http.server, urllib.request, os, time, socketserver, ssl
CACHE='/tmp/claude-0/-home-user/28d33ffc-ba78-5d47-b59f-903116cd922f/scratchpad/env/m2cache'
UP=['https://repo.maven.apache.org/maven2','https://repo1.maven.org/maven2']
ctx=ssl.create_default_context(cafile='/root/.ccr/ca-bundle.crt')
op=urllib.request.build_opener(urllib.request.ProxyHandler({'https':'http://127.0.0.1:43383'}),urllib.request.HTTPSHandler(context=ctx))
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self,*a): pass
    def fetch(self):
        p=self.path.split('?')[0]
        for pre in ('/maven2','/'):
            if p.startswith(pre+'/') or pre=='/': 
                if pre=='/maven2': p=p[len('/maven2'):]
                break
        f=os.path.join(CACHE,p.lstrip('/'))
        if os.path.isfile(f): return 200,open(f,'rb').read()
        last=404
        for i in range(20):
            try:
                d=op.open(UP[i%2]+p,timeout=60).read()
                os.makedirs(os.path.dirname(f),exist_ok=True); open(f,'wb').write(d); return 200,d
            except urllib.error.HTTPError as e: last=e.code
            except Exception: last=502
            time.sleep(0.3 if last==404 else 1)
        return last,b''
    def do_GET(self,head=False):
        c,d=self.fetch(); self.send_response(c); self.send_header('Content-Length',str(len(d))); self.end_headers()
        if not head and c==200: self.wfile.write(d)
    def do_HEAD(self): self.do_GET(True)
class S(socketserver.ThreadingMixIn,http.server.HTTPServer): daemon_threads=True
S(('0.0.0.0',8888),H).serve_forever()
