"""Optional single-user trial proxy. Host behind a managed HTTPS reverse proxy.
No API keys or chat messages are logged, and no tools are executed.
"""
import hmac
import json
import os
import time
import threading
import urllib.request
import urllib.error
from collections import deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

INSTRUCTIONS = (
    "Você é o Assistente Guardian em português brasileiro. Explique benefícios, limites e riscos. "
    "Acessibilidade: monitoramento de serviços selecionados, nenhuma reativação automática de permissões. "
    "Shizuku: consultas avançadas autorizadas. ADB/DUMP: diagnóstico somente leitura. "
    "AutoCAR: volume e mídia no telefone; ganho depende da rota. Teste com carro parado e volume baixo. "
    "Microfone de teste opcional, descarta áudio e pode interferir com outros aplicativos. "
    "Não invente diagnósticos nem prometa reparos. Não peça senhas ou tokens. Sugira passos reversíveis. "
    "Android Auto na central não é certificado; iOS/CarPlay planejado. Perfil Google local, sem nuvem. "
    "Nunca execute comandos ou altere permissões; o usuário confirma qualquer ação."
)

def validated_messages(data):
    messages = data.get("messages") if isinstance(data, dict) else None
    if not isinstance(messages, list) or not 1 <= len(messages) <= 12:
        raise ValueError("messages")
    clean = []
    for item in messages:
        if not isinstance(item, dict) or item.get("role") not in {"user", "assistant"}:
            raise ValueError("role")
        content = item.get("content")
        limit = 2000 if item["role"] == "user" else 6000
        if not isinstance(content, str) or not content.strip() or len(content) > limit:
            raise ValueError("content")
        clean.append({"role": item["role"], "content": content})
    if clean[-1]["role"] != "user":
        raise ValueError("last message")
    return clean

def upstream(messages, api_key, model):
    body = json.dumps({"model":model,"instructions":INSTRUCTIONS,"input":messages,
                       "max_output_tokens":900,"store":False}, ensure_ascii=False).encode()
    req = urllib.request.Request("https://api.openai.com/v1/responses", data=body,
        headers={"Authorization":"Bearer "+api_key,"Content-Type":"application/json"},method="POST")
    with urllib.request.urlopen(req, timeout=35) as response:
        data = json.loads(response.read(524289))
    chunks = [part.get("text","") for item in data.get("output",[]) for part in item.get("content",[])
              if part.get("type")=="output_text"]
    answer = "".join(chunks).strip()
    if not answer:
        raise ValueError("empty")
    return answer[:6000]

class Limiter:
    def __init__(self):
        self.times = deque()
        self.lock=threading.Lock()
    def allow(self):
        now=time.monotonic()
        with self.lock:
            while self.times and now-self.times[0]>=86400: self.times.popleft()
            if len(self.times)>=100 or sum(now-t<60 for t in self.times)>=8:return False
            self.times.append(now)
            return True

def handler(api_key, model, token, ask=upstream):
    limiter = Limiter()
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *args): pass
        def reply(self,status,body):
            raw=json.dumps(body,ensure_ascii=False).encode()
            self.send_response(status);self.send_header("Content-Type","application/json; charset=utf-8")
            self.send_header("Cache-Control","no-store");self.send_header("Content-Length",str(len(raw)))
            self.end_headers();self.wfile.write(raw)
        def do_POST(self):
            if self.path!="/v1/guardian/chat":return self.reply(404,{"error":"not_found"})
            auth=self.headers.get("Authorization","")
            if not hmac.compare_digest(auth.encode(),("Bearer "+token).encode()):
                return self.reply(401,{"error":"unauthorized"})
            try:
                size=int(self.headers.get("Content-Length","0"))
                if size<=0 or size>131072:raise ValueError("size")
                messages=validated_messages(json.loads(self.rfile.read(size)))
            except (ValueError,UnicodeError):
                return self.reply(400,{"error":"invalid_request"})
            if not limiter.allow():return self.reply(429,{"error":"trial_limit"})
            try:answer=ask(messages,api_key,model)
            except Exception:return self.reply(502,{"error":"upstream_unavailable"})
            return self.reply(200,{"answer":answer})
    return Handler

if __name__=="__main__":
    api_key=os.environ.get("OPENAI_API_KEY","")
    model=os.environ.get("GUARDIAN_MODEL","")
    token=os.environ.get("GUARDIAN_PAIRING_TOKEN","")
    if not api_key or not model or len(token)<32:raise SystemExit("Configure OPENAI_API_KEY, GUARDIAN_MODEL e token de pareamento forte no servidor.")
    # Only the TLS reverse proxy should expose this process externally.
    ThreadingHTTPServer(("127.0.0.1",int(os.environ.get("PORT","8080"))),handler(api_key,model,token)).serve_forever()
