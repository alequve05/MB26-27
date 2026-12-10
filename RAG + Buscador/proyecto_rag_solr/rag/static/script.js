async function sendQuery() {
  const query = document.getElementById("query").value;
  const responseElement = document.getElementById("response");
  const debugSection = document.getElementById("debug-section");

  responseElement.textContent = "Consultando...";
  debugSection.style.display = "none";

  try {
    const res = await fetch("/rag", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ query: query })
    });

    const data = await res.json();
    responseElement.textContent = data.answer;

    if (data.test && data.debug) {
      document.getElementById("debug-context").textContent = data.debug.context;
      document.getElementById("debug-prompt").textContent = data.debug.prompt;
      document.getElementById("debug-answer").textContent = data.debug.answer;
      debugSection.style.display = "block";
    }
  } catch (err) {
    responseElement.textContent = `Error al consultar: ${err}`;
  }
}