"""Stands in for the Chairman's server while the app is tested on a virtual phone. It speaks the same language, with fixed answers."""
import json
import os
from http.server import BaseHTTPRequestHandler, HTTPServer

WORDS = ("Gibril, I need you now. A buyer has said yes to the family film. Step one, open your Orange Money and look for fifty leones. "
         "Step two, come back here and tell me what you see. This is the very last sentence of my message.")


class H(BaseHTTPRequestHandler):
    def do_POST(self):
        o = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        mine = self.headers.get("x-chairman") == "a" * 64
        code, r = 200, {"error": "do"}
        if o["do"] == "pair":
            code, r = (200, {"token": "a" * 64}) if o["code"] == "GOOD123" else (403, {"error": "code"})
        elif not mine:
            code, r = 401, {"error": "pair"}
        elif o["do"] == "check":
            r = {"call": {"id": open("ring-now").read().strip(), "why": "A buyer said yes", "words": WORDS} if os.path.exists("ring-now") else None}
        elif o["do"] == "say":
            r = {"say": "You said: " + o["words"] + ". That is a weak plan, and here is a better one."}
        elif o["do"] == "talk":
            r = {"talk": [{"who": "gibril", "words": "Old question"}, {"who": "chairman", "words": "Old answer"}]}
        elif o["do"] == "answered":
            r = {"ok": True}
        if o["do"] != "check":
            open("shots/server.txt", "a").write(f"{o} -> {code}\n")
        b = json.dumps(r).encode()
        self.send_response(code)
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)

    def log_message(self, *a):
        pass


HTTPServer(("0.0.0.0", 8787), H).serve_forever()
