"""Serves a page with a QR code; scanning it on the same Wi-Fi downloads the Honmoon APK.
Run: python server.py   (then open http://localhost:8080 on the laptop)
Only two things are served: the page and the one APK file below."""
import http.server, io, socket, os
import segno

APK = r"C:\Users\rp094\OneDrive\Desktop\song\Opentune\app\build\outputs\apk\release\app-release.apk"
PORT = 8081


def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("10.255.255.255", 1))
        return s.getsockname()[0]
    finally:
        s.close()


IP = lan_ip()
URL = f"http://{IP}:{PORT}/Honmoon.apk"
buf = io.BytesIO()
segno.make(URL, error="m").save(buf, kind="png", scale=10, border=2, dark="#111111", light="#ffffff")
import base64
QR = '<img alt="QR" src="data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode() + '">'

PAGE = f"""<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1">
<title>Get Honmoon</title>
<style>
body{{margin:0;min-height:100vh;display:grid;place-items:center;background:#0b0b0d;color:#fff;font-family:system-ui,sans-serif}}
main{{text-align:center;padding:24px}}h1{{font-size:34px;margin:0 0 6px}}p{{color:#aaa;margin:6px 0}}
.qr{{background:#fff;border-radius:24px;padding:14px;display:inline-block;margin:22px 0}}.qr img{{width:280px;height:280px;display:block;image-rendering:pixelated}}
a.btn{{display:inline-block;background:#ff4d5a;color:#fff;text-decoration:none;padding:14px 28px;border-radius:30px;font-weight:600;margin-top:8px}}
code{{color:#ddd}}
</style>
<main><h1>Honmoon</h1><p>Scan with your phone camera (same Wi-Fi)</p>
<div class=qr>{QR}</div><p><code>{URL}</code></p>
<a class=btn href="/Honmoon.apk">Download APK</a>
<p style="font-size:13px;margin-top:22px">On the phone: allow "install unknown apps" for your browser when asked.</p></main>"""


class H(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split("?")[0]
        if path in ("/", "/index.html"):
            b = PAGE.encode()
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(b)))
            self.end_headers()
            self.wfile.write(b)
        elif path == "/Honmoon.apk" and os.path.exists(APK):
            self.send_response(200)
            self.send_header("Content-Type", "application/vnd.android.package-archive")
            self.send_header("Content-Disposition", 'attachment; filename="Honmoon.apk"')
            self.send_header("Content-Length", str(os.path.getsize(APK)))
            self.end_headers()
            with open(APK, "rb") as f:
                while chunk := f.read(1 << 16):
                    self.wfile.write(chunk)
        else:
            self.send_error(404)


print(f"Open http://localhost:{PORT}  |  phone URL: {URL}")
type("S6",(http.server.ThreadingHTTPServer,),{"address_family":socket.AF_INET6})(("::1", PORT), H).serve_forever()
