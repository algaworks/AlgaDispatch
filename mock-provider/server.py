"""Dependência HTTP determinística do laboratório; somente dados sintéticos."""
import json
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def request_body(self):
        if self.headers.get("Transfer-Encoding", "").lower() != "chunked":
            return self.rfile.read(int(self.headers.get("Content-Length", "0")))
        chunks = []
        while True:
            size = int(self.rfile.readline().split(b";", 1)[0], 16)
            if size == 0:
                while self.rfile.readline() not in (b"\r\n", b"\n", b""):
                    pass
                return b"".join(chunks)
            chunks.append(self.rfile.read(size))
            self.rfile.read(2)

    def do_GET(self):
        self.reply(200, {"status": "UP"})

    def do_POST(self):
        if self.path != "/quotes":
            self.reply(404, {"error": "not found"})
            return
        request = json.loads(self.request_body())
        attempt = int(request["attempt"])
        postal_code = request["postalCode"]
        affected = postal_code.startswith(os.getenv("PROVIDER_AFFECTED_PREFIX", "01"))
        delay = int(os.getenv("PROVIDER_DELAY_MS", "0"))
        failed_attempts = int(os.getenv("PROVIDER_FAILED_ATTEMPTS", "0"))
        fail = os.getenv("PROVIDER_FAIL", "false").lower() == "true"
        if affected:
            time.sleep(delay / 1000)
        print(f"Provider attempt {attempt}: affected={affected}, "
              f"delay_ms={delay if affected else 0}", flush=True)
        if affected and (fail or attempt <= failed_attempts):
            self.reply(503, {"error": "simulated provider failure"})
        else:
            self.reply(200, {"priceCents": 1620 if postal_code.startswith("01") else 2200,
                             "estimatedMinutes": 25 if postal_code.startswith("01") else 40})

    def reply(self, status, body):
        payload = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        try:
            self.wfile.write(payload)
        except (BrokenPipeError, ConnectionResetError):
            pass  # O timeout do cliente também faz parte dos experimentos.

    def log_message(self, *_):
        pass


ThreadingHTTPServer(("0.0.0.0", 8083), Handler).serve_forever()
