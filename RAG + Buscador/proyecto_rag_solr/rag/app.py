from flask import Flask, request, jsonify, render_template
import re
import requests

app = Flask(__name__)

TEST = False

#SOLR_URL = "http://solr:8983/solr/mycore/select"
SOLR_URL = "http://host.docker.internal:8983/solr/corpus/select"
SOLR_QUERY_FIELDS = "text"
OLLAMA_URL = "http://ollama:11434/api/generate"

def format_doc(doc):
    parts = []
    for key, value in doc.items():
        if key.startswith("_"):
            continue
        if isinstance(value, list):
            value = ", ".join(str(v) for v in value)
        parts.append(f"{key}: {value}")
    return " | ".join(parts)

def search_solr(query, top_k=5):
    q = query.strip() if query and query.strip() else "*:*"
    if q != "*:*":
        q = re.sub(r"[¿?¡!\"'()\[\]{}:]", " ", q).strip() or "*:*"
    params = {
        "q": q,
        "defType": "edismax",
        "qf": SOLR_QUERY_FIELDS,
        "q.op": "OR",
        "mm": 1,
        "rows": top_k,
        "wt": "json"
    }
    try:
        response = requests.get(SOLR_URL, params=params, timeout=10)
        if TEST:
            print("Solr URL:", response.url, flush=True)
            print("Solr Status:", response.status_code, flush=True)
            print("Solr Body:", response.text, flush=True)
        data = response.json()
        if "response" not in data:
            err = data.get("error", {}).get("msg", data)
            return [f"Error de Solr ({response.status_code}): {err}"]
        docs = data["response"]["docs"]
        return [format_doc(doc) for doc in docs]
    except Exception as e:
        return [f"Error: {e}"]

def call_model(prompt):
    payload = {
        #"model": "mistral",
        "model": "llama3.2:1b",
        "prompt": prompt,
        "stream": False
    }
    response = requests.post(OLLAMA_URL, json=payload)
    if TEST:
        print("Ollama Status:", response.status_code, flush=True)
        print("Ollama Body:", response.text, flush=True)
    data = response.json()
    if "response" not in data:
        return f"Error de Ollama ({response.status_code}): {data.get('error', data)}"
    return data["response"]

@app.route("/")
def index():
    return render_template("index.html")

@app.route("/rag", methods=["POST"])
def rag_pipeline():
    query = request.json.get("query")
    docs = search_solr(query)
    context = "\n".join(docs) if docs else "No se encontraron documentos relevantes en Solr."
    prompt = f"Responde a la siguiente Pregunta: {query}.\nBásate principalmente en este Contexto:\n{context}\nRespuesta:"
    answer = call_model(prompt)

    if TEST:
        print(f"Contexto:\n{context}", flush=True)
        print(f"Prompt:\n{prompt}", flush=True)
        print(f"Answer:\n{answer}", flush=True)

    result = {"answer": answer, "test": TEST}
    if TEST:
        result["debug"] = {
            "context": context,
            "prompt": prompt,
            "answer": answer
        }
    return jsonify(result)

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)