#!/usr/bin/env bash
# Human-like black-box E2E: build the shipped jar, run it as a user would
# against the bundled legacy demo project, and assert visible outcomes.
# Ollama is disabled on purpose: the honest rule-based fallback must answer.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p e2e-artifacts
PORT="${E2E_PORT:-18090}"
BASE="http://127.0.0.1:$PORT"
MVN="${MVN:-mvn}"
command -v java >/dev/null || { echo "java not on PATH" | tee e2e-artifacts/FAIL.txt; exit 1; }
"$MVN" -B -q -DskipTests package ${MAVEN_ARGS:-}
JAR=$(ls target/*.jar | grep -v original | head -1)
java -jar "$JAR" --server.port="$PORT" \
  --companion.project-dir="$PWD/examples/legacy-demo" \
  --companion.ollama.enabled=false --companion.screen.enabled=false \
  > e2e-artifacts/app.log 2>&1 &
PID=$!
trap 'kill $PID 2>/dev/null || true' EXIT
python3 - "$BASE" <<'PY'
import json, sys, time, urllib.request
base = sys.argv[1]
def req(path, data=None):
    r = urllib.request.Request(base + path,
        data=json.dumps(data).encode() if data is not None else None,
        headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(r, timeout=15) as resp:
        return resp.status, resp.read().decode()
deadline = time.time() + 90
while True:
    try:
        if req("/api/status")[0] == 200: break
    except Exception:
        if time.time() > deadline: raise SystemExit("app did not start")
        time.sleep(2)
checks = []
def check(name, cond, detail=""):
    checks.append((name, bool(cond)))
    print(("PASS " if cond else "FAIL ") + name, detail)
status, html = req("/")
check("panel page loads", status == 200 and "<html" in html.lower())
_, body = req("/api/status"); s = json.loads(body)
check("demo project scanned", s["projectScanEnabled"] is True, body[:200])
check("open findings reported", s["openFindings"] > 0, str(s["openFindings"]))
_, body = req("/api/findings"); f = json.loads(body)
check("findings listed with titles", len(f) > 0 and all(x.get("ruleId") for x in f))
_, body = req("/api/checklist")
check("checklist present", bool(json.loads(body)))
_, body = req("/api/chat", {"question": "How do I migrate WebSecurityConfigurerAdapter?"})
a = json.loads(body)
check("chat answers via honest rules fallback",
      a["source"] == "rules" and len(a["text"]) > 20, body[:200])
_, body = req("/api/screen/pause", {})
check("screen pause responds", "paused" in body or "enabled" in body, body[:120])
_, body = req("/api/screen/resume", {})
check("screen resume responds", bool(body))
open("e2e-artifacts/result.json", "w").write(json.dumps(
    {"checks": [{"name": n, "pass": p} for n, p in checks]}, indent=2))
if not all(p for _, p in checks): raise SystemExit("human E2E FAILED")
print("Human E2E PASSED", len(checks), "checks")
PY
