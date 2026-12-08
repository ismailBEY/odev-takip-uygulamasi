#!/usr/bin/env python3
"""Small API test agent: asks an LLM to choose scenarios, then executes safe checks."""

import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
import uuid

BASE_URL = os.environ.get("APP_BASE_URL", "http://127.0.0.1:8080").rstrip("/")
ALLOWED = {"create_and_list", "complete_task", "delete_task", "reject_blank_title"}
FALLBACK = ["create_and_list", "complete_task", "delete_task", "reject_blank_title"]


def request_json(path, method="GET", data=None):
    body = None if data is None else json.dumps(data).encode("utf-8")
    headers = {"Content-Type": "application/json"} if body else {}
    request = urllib.request.Request(BASE_URL + path, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raw = error.read()
        try:
            payload = json.loads(raw) if raw else None
        except json.JSONDecodeError:
            payload = raw.decode("utf-8", errors="replace")
        return error.code, payload


def ask_agent():
    base_url = os.environ.get("AI_BASE_URL", "https://api.openai.com/v1").rstrip("/")
    local_ollama = base_url.startswith(("http://localhost:11434", "http://127.0.0.1:11434"))
    api_key = os.environ.get("AI_API_KEY") or ("ollama" if local_ollama else None)
    if not api_key:
        return FALLBACK, "Yerel senaryo seçici (AI_API_KEY ayarlanmamış)"

    model = os.environ.get("AI_MODEL")
    if not model and local_ollama:
        raise ValueError("Ollama model adını AI_MODEL olarak ayarlayın (ollama list ile görebilirsiniz).")
    model = model or "gpt-4o-mini"
    prompt = (
        "Ödev Takip REST API gereksinimleri: POST /api/tasks {title}, GET /api/tasks, "
        "PUT /api/tasks/{id}/complete, DELETE /api/tasks/{id}. Boş görev adı 400 döndürür. "
        "Mevcut JUnit, API ve Selenium testleri oluşturma, listeleme ve tamamlama akışlarının bir kısmını kapsıyor. "
        "Mevcut testlerin tamamlamadığı davranışlara öncelik ver ve olası kapsam boşluklarını kapat. "
        "Yalnızca şu senaryo adlarından uygun olanları seç: " + ", ".join(sorted(ALLOWED)) + ". "
        'JSON dışında metin yazma. Şema: {"scenarios":["create_and_list", ...]}.'
    )
    payload = {"model": model, "temperature": 0, "response_format": {"type": "json_object"}, "messages": [
        {"role": "system", "content": "Sen yazılım test ajanısın. Yalnızca istenen JSON biçimini döndür."},
        {"role": "user", "content": prompt},
    ]}
    request = urllib.request.Request(
        base_url + "/chat/completions", data=json.dumps(payload).encode("utf-8"),
        headers={"Authorization": "Bearer " + api_key, "Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(request, timeout=30) as response:
        result = json.loads(response.read())
    content = result["choices"][0]["message"]["content"]
    start, end = content.find("{"), content.rfind("}")
    try:
        chosen = json.loads(content[start:end + 1])["scenarios"]
    except (json.JSONDecodeError, KeyError, TypeError):
        chosen = re.findall(r"['\"](create_and_list|complete_task|delete_task|reject_blank_title)['\"]", content)
        if not chosen:
            raise ValueError("AI ajanı geçerli senaryo listesi döndürmedi: " + content[:300])
    if not isinstance(chosen, list) or not chosen or any(item not in ALLOWED for item in chosen):
        raise ValueError("AI ajanı izin verilen senaryo listesini döndürmedi.")
    provider = f"Ollama ({model})" if local_ollama else model
    return list(dict.fromkeys(chosen)), provider


def run_scenario(name):
    unique = "AI-agent-" + uuid.uuid4().hex[:8]
    if name == "create_and_list":
        status, task = request_json("/api/tasks", "POST", {"title": unique})
        assert status == 201 and task["title"] == unique, f"Görev oluşturma başarısız: HTTP {status}"
        status, tasks = request_json("/api/tasks")
        assert status == 200 and any(item["id"] == task["id"] for item in tasks), "Görev listede bulunamadı"
    elif name == "complete_task":
        status, task = request_json("/api/tasks", "POST", {"title": unique})
        assert status == 201, f"Hazırlık görevi oluşturulamadı: HTTP {status}"
        status, completed = request_json(f"/api/tasks/{task['id']}/complete", "PUT")
        assert status == 200 and completed["completed"], "Görev tamamlandı durumuna geçmedi"
    elif name == "delete_task":
        status, task = request_json("/api/tasks", "POST", {"title": unique})
        assert status == 201, f"Hazırlık görevi oluşturulamadı: HTTP {status}"
        status, _ = request_json(f"/api/tasks/{task['id']}", "DELETE")
        assert status == 204, f"Görev silinemedi: HTTP {status}"
        status, tasks = request_json("/api/tasks")
        assert status == 200 and all(item["id"] != task["id"] for item in tasks), "Silinen görev listede kaldı"
    elif name == "reject_blank_title":
        status, _ = request_json("/api/tasks", "POST", {"title": "   "})
        assert status == 400, f"Boş görev adı reddedilmedi: HTTP {status}"
    else:
        raise ValueError("Bilinmeyen senaryo: " + name)


def main():
    deadline = time.time() + 90
    while True:
        try:
            status, _ = request_json("/api/tasks")
            if status == 200:
                break
        except (OSError, urllib.error.URLError):
            pass
        if time.time() > deadline:
            raise RuntimeError("Uygulama 90 saniye içinde hazır olmadı: " + BASE_URL)
        time.sleep(2)

    scenarios, provider = ask_agent()
    results = []
    failures = []
    for scenario in scenarios:
        try:
            run_scenario(scenario)
            results.append({"scenario": scenario, "result": "passed"})
            print("PASS", scenario)
        except Exception as error:
            results.append({"scenario": scenario, "result": "failed", "error": str(error)})
            failures.append(scenario)
            print("FAIL", scenario, error, file=sys.stderr)
    report = {"agent": provider, "results": results, "passed": not failures}
    with open("ai-agent-report.json", "w", encoding="utf-8") as output:
        json.dump(report, output, ensure_ascii=False, indent=2)
    print(json.dumps(report, ensure_ascii=False, indent=2))
    if failures:
        raise RuntimeError("Başarısız AI test senaryoları: " + ", ".join(failures))


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("AI test agent failed:", error, file=sys.stderr)
        raise
