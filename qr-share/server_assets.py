"""Serves Honmoon-3D-Assets.zip on :8082 (any path downloads it)."""
import http.server, os
Z = os.path.join(os.path.dirname(os.path.abspath(__file__)), "Honmoon-3D-Assets.zip")
class H(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Type", "application/zip")
        self.send_header("Content-Disposition", 'attachment; filename="Honmoon-3D-Assets.zip"')
        self.send_header("Content-Length", str(os.path.getsize(Z)))
        self.end_headers()
        self.wfile.write(open(Z, "rb").read())
http.server.ThreadingHTTPServer(("0.0.0.0", 8082), H).serve_forever()
