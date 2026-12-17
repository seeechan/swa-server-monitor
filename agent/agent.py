#!/usr/bin/env python3
"""원격 경량 에이전트 (확장 2, 계획서 6.2).

감시할 서버(원격 호스트)에 설치한다. Y(RemoteAgentMetricsCollector)가 Pull로 물어보면
그 호스트의 CPU·메모리·디스크 사용률을 돌려준다. 읽기 전용, 엔드포인트는 /metrics 하나뿐이다.

  GET /metrics?disk=/   헤더 X-Agent-Token: <토큰>
  토큰이 틀리면 401. 수집은 psutil을 쓰고, 없으면 Linux /proc로 대체한다.

응답(지표별 독립 실패):
  {"collectedAt":"2026-12-10T01:23:45Z",
   "cpu":{"result":"MEASURED","value":42.1},
   "memory":{"result":"MEASURED","value":63.0},
   "disk":{"result":"FAILED","reason":"path not found: /data"}}

실행:  AGENT_TOKEN=secret python3 agent/agent.py --port 9100
보안은 최소한(읽기 전용 + 공유 토큰). 운영 수준 보안(TLS, 토큰 순환)은 로드맵.
"""
import argparse
import json
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

try:
    import psutil  # 있으면 사용
except ImportError:
    psutil = None

TOKEN = os.environ.get("AGENT_TOKEN", "")


def measured(value):
    return {"result": "MEASURED", "value": round(float(value), 1)}


def failed(reason):
    return {"result": "FAILED", "reason": reason}


def read_cpu():
    try:
        if psutil:
            return measured(psutil.cpu_percent(interval=0.2))
        # /proc 대체: 두 번 읽어 차분
        a = _proc_cpu()
        time.sleep(0.2)
        b = _proc_cpu()
        idle = b[0] - a[0]
        total = b[1] - a[1]
        if total <= 0:
            return failed("cpu sampling failed")
        return measured((1 - idle / total) * 100.0)
    except Exception as e:
        return failed(f"cpu read failed: {e}")


def _proc_cpu():
    with open("/proc/stat") as f:
        parts = [float(x) for x in f.readline().split()[1:]]
    idle = parts[3]
    total = sum(parts)
    return idle, total


def read_memory():
    try:
        if psutil:
            return measured(psutil.virtual_memory().percent)
        info = {}
        with open("/proc/meminfo") as f:
            for line in f:
                k, v = line.split(":")
                info[k.strip()] = float(v.strip().split()[0])
        total = info["MemTotal"]
        avail = info.get("MemAvailable", info.get("MemFree", 0))
        return measured((total - avail) / total * 100.0)
    except Exception as e:
        return failed(f"memory read failed: {e}")


def read_disk(path):
    try:
        if psutil:
            return measured(psutil.disk_usage(path).percent)
        st = os.statvfs(path)
        total = st.f_blocks * st.f_frsize
        free = st.f_bavail * st.f_frsize
        if total <= 0:
            return failed(f"disk total zero: {path}")
        return measured((total - free) / total * 100.0)
    except Exception as e:
        return failed(f"path not found: {path} ({e})")


def make_handler():
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass

        def do_GET(self):
            parsed = urlparse(self.path)
            if parsed.path != "/metrics":
                self.send_error(404)
                return
            if TOKEN and self.headers.get("X-Agent-Token") != TOKEN:
                self.send_error(401, "invalid token")
                return
            disk = parse_qs(parsed.query).get("disk", ["/"])[0]
            body = json.dumps({
                "collectedAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
                "cpu": read_cpu(),
                "memory": read_memory(),
                "disk": read_disk(disk),
            }).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

    return Handler


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=9100)
    args = parser.parse_args()
    server = ThreadingHTTPServer(("0.0.0.0", args.port), make_handler())
    print(f"에이전트 실행: http://0.0.0.0:{args.port}/metrics  (토큰 {'설정됨' if TOKEN else '없음'})")
    server.serve_forever()


if __name__ == "__main__":
    main()
