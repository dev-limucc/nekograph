"""Live view of the test phone on http://127.0.0.1:8791 (this PC only; the laptop reaches it through ssh -L).
Click = tap, drag = swipe, typing = keyboard. Nothing is written to disk or to a log."""
import http.server, json, os, subprocess, sys
ADB = sys.argv[1]; PHONE = sys.argv[2] if len(sys.argv) > 2 else 'emulator-5580'; HOSTS = {'127.0.0.1:8791', 'localhost:8791'}; NOWIN = 0x08000000
def adb(*a, out=False):
    r = subprocess.run([ADB, '-s', PHONE, *a], capture_output=True, creationflags=NOWIN, timeout=20); return r.stdout if out else None
PAGE = b'''<!doctype html><meta charset=utf-8><title>Nekograph test phone</title><style>body{margin:0;height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;background:#15181c;color:#cfd5dc;font:15px system-ui}
img{height:calc(100vh - 70px);border-radius:22px;cursor:pointer;user-select:none;-webkit-user-drag:none}button{background:#2b3138;color:inherit;border:0;border-radius:14px;padding:8px 18px;font:inherit;cursor:pointer}</style>
<img id=s draggable=false><div><button data-k=4>Back</button> <button data-k=3>Home</button> <button data-k=66>Enter</button></div><script>
const s=document.getElementById('s'),post=(p,b)=>fetch(p,{method:'POST',headers:{'Content-Type':'application/json','X-View':'1'},body:JSON.stringify(b)});let d;
async function loop(){try{const r=await fetch('screen?'+Date.now());const u=URL.createObjectURL(await r.blob());const o=s.src;s.src=u;await s.decode();if(o)URL.revokeObjectURL(o)}catch(e){}setTimeout(loop,250)}loop();
const at=e=>{const r=s.getBoundingClientRect();return[(e.clientX-r.left)/r.width*1080|0,(e.clientY-r.top)/r.height*2400|0]};
s.onmousedown=e=>d=at(e);s.onmouseup=e=>{const u=at(e);d&&post('touch',{a:d,b:u});d=null};
document.querySelectorAll('button').forEach(b=>b.onclick=()=>{post('key',{k:+b.dataset.k});b.blur()});
addEventListener('keydown',e=>{if(e.ctrlKey||e.altKey||e.metaKey)return;const m={Backspace:67,Enter:66,Escape:4,ArrowLeft:21,ArrowRight:22};if(m[e.key])post('key',{k:m[e.key]});else if(e.key.length==1)post('text',{t:e.key});else return;e.preventDefault()});
</script>'''
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def ok(self, body=b'', kind='text/plain'):
        self.send_response(200); self.send_header('Content-Type', kind); self.send_header('Content-Length', str(len(body))); self.send_header('Cache-Control', 'no-store'); self.end_headers(); self.wfile.write(body)
    def do_GET(self):
        if self.headers.get('Host') not in HOSTS: return self.send_error(403)
        if self.path == '/': return self.ok(PAGE, 'text/html')
        if self.path.startswith('/screen'): return self.ok(adb('exec-out', 'screencap', '-p', out=True), 'image/png')
        self.send_error(404)
    def do_POST(self):
        # the extra header cannot be sent by another website
        if self.headers.get('Host') not in HOSTS or self.headers.get('X-View') != '1': return self.send_error(403)
        b = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        if self.path == '/touch':
            (x, y), (u, v) = [[int(n) for n in p] for p in (b['a'], b['b'])]
            adb('shell', 'input', *(['tap', str(x), str(y)] if abs(x-u) + abs(y-v) < 25 else ['swipe', str(x), str(y), str(u), str(v), '250']))
        elif self.path == '/key': adb('shell', 'input', 'keyevent', str(int(b['k'])))
        elif self.path == '/text':
            c = str(b['t'])[:1]; adb('shell', "input text '%s'" % ('%s' if c == ' ' else c.replace("'", "'\\''")))
        self.ok()
http.server.ThreadingHTTPServer(('127.0.0.1', 8791), H).serve_forever()
