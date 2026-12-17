#!/usr/bin/env python3
"""데모용 대상 서비스 X (표준 라이브러리만 사용, 계획서 3.8).

웹 화면 버튼으로 모드를 바꿔 Y의 상태 판정을 시연한다.
- normal : 200 OK (정상)
- error  : 500 (오류 응답 → HTTP 실패)
- slow   : 5초 지연 후 200 (제한시간 초과 → 시간 초과 실패)
- stop   : 응답 없이 연결 종료 (연결 실패)

대상 서비스와 Y가 같은 PC에서 돌면 로컬 수집(LOCAL) 데모가 된다.
실행:  python3 demo/target-service.py --port 9000
감시 등록 URL:  http://localhost:9000/
제어 화면:      http://localhost:9000/control
"""
import argparse
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MODE = "normal"

CONTROL_PAGE = """<!DOCTYPE html><html lang="ko"><head><meta charset="utf-8">
<title>대상 서비스 X 제어</title>
<style>body{{font-family:sans-serif;margin:40px}}button{{padding:12px 20px;margin:6px;font-size:16px}}
.cur{{font-weight:bold;color:#2980b9}}</style></head><body>
<h1>대상 서비스 X 제어</h1>
<p>현재 모드: <span class="cur">{mode}</span></p>
<form method="post" action="/mode">
  <button name="m" value="normal">정상 (200)</button>
  <button name="m" value="error">오류 응답 (500)</button>
  <button name="m" value="slow">지연 (5초)</button>
  <button name="m" value="stop">중지 (연결 종료)</button>
</form>
<p>감시 URL: <code>http://localhost:{port}/</code></p>
</body></html>"""


def make_handler(port):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass  # 조용히

        def do_GET(self):
            global MODE
            if self.path.startswith("/control"):
                body = CONTROL_PAGE.format(mode=MODE, port=port).encode("utf-8")
                self.send_response(200)
                self.send_header("Content-Type", "text/html; charset=utf-8")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            # 감시 대상 엔드포인트
            if MODE == "stop":
                self.close_connection = True  # 응답 없이 연결 종료 → 연결 실패
                return
            if MODE == "slow":
                time.sleep(5)
            if MODE == "error":
                self.send_error(500, "demo error")
                return
            body = b"OK"
            self.send_response(200)
            self.send_header("Content-Type", "text/plain")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_POST(self):
            global MODE
            if self.path.startswith("/mode"):
                length = int(self.headers.get("Content-Length", 0))
                data = self.rfile.read(length).decode("utf-8")
                for pair in data.split("&"):
                    if pair.startswith("m="):
                        MODE = pair[2:]
                self.send_response(303)
                self.send_header("Location", "/control")
                self.end_headers()
                return
            self.send_error(404)

    return Handler


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=9000)
    args = parser.parse_args()
    server = ThreadingHTTPServer(("0.0.0.0", args.port), make_handler(args.port))
    print(f"대상 서비스 X: http://localhost:{args.port}/  (제어: /control)")
    server.serve_forever()


if __name__ == "__main__":
    main()
