const tabs = Array.from(document.querySelectorAll(".tab"));
const panels = Array.from(document.querySelectorAll(".panel"));
const pageBase = new URL(".", window.location.href);
const classPath = ["pharmasim.jar", "jfreechart.jar"]
  .map((jar) => `/app${new URL(jar, pageBase).pathname}`)
  .join(":");
let runtimePromise;
let displayCreated = false;
let simulatorStarted = false;
let demoRunning = false;

function setTab(name) {
  tabs.forEach((tab) => {
    const active = tab.dataset.panel === name;
    tab.classList.toggle("active", active);
    tab.setAttribute("aria-selected", String(active));
  });
  panels.forEach((panel) => {
    const active = panel.id === `panel-${name}`;
    panel.classList.toggle("active", active);
    panel.hidden = !active;
  });
  if (name === "simulator") startSimulator();
}

async function ensureRuntime() {
  if (!runtimePromise) {
    runtimePromise = (async () => {
      if (typeof window.cheerpjInit !== "function") {
        await new Promise((resolve, reject) => {
          const retry = document.createElement("script");
          retry.src = "https://cjrtnc.leaningtech.com/5.0/loader.js";
          retry.onload = () => typeof window.cheerpjInit === "function"
            ? resolve()
            : reject(new Error("CheerpJ loader loaded without exposing its API."));
          retry.onerror = () => reject(new Error("Could not load the CheerpJ 5.0 loader from its CDN."));
          document.head.append(retry);
        });
      }
      return window.cheerpjInit({ version: 17, status: "none" });
    })();
  }
  return runtimePromise;
}

function showJavaError(target, error) {
  const message = error && error.message ? error.message : String(error);
  target.textContent = `Unable to start the Java application: ${message}`;
  console.error(error);
}

async function startSimulator() {
  if (simulatorStarted) return;
  simulatorStarted = true;
  const status = document.getElementById("simulator-status");
  const loading = document.getElementById("simulator-loading");
  try {
    status.textContent = "Starting CheerpJ Java 17…";
    await ensureRuntime();
    if (!displayCreated) {
      window.cheerpjCreateDisplay(-1, -1, document.getElementById("simulator-display"));
      displayCreated = true;
    }
    status.textContent = "Launching PharmaSimGUI…";
    const appRun = window.cheerpjRunMain("pharmasim.PharmaSimGUI", classPath, "--browser");
    loading.classList.add("done");
    const exitCode = await appRun;
    if (exitCode !== 0) throw new Error(`PharmaSimGUI exited with code ${exitCode}.`);
  } catch (error) {
    simulatorStarted = false;
    loading.classList.remove("done");
    status.textContent = "Java startup failed.";
    showJavaError(status, error);
  }
}

async function runDemo() {
  if (demoRunning) return;
  demoRunning = true;
  const output = document.getElementById("console-output");
  const state = document.getElementById("console-state");
  const button = document.getElementById("run-demo");
  button.disabled = true;
  state.textContent = "RUNNING";
  state.style.color = "var(--cyan)";
  output.textContent = "Starting Java tests…";
  try {
    await ensureRuntime();
    const exitCode = await window.cheerpjRunMain("pharmasim.Demo", classPath, "--browser-console");
    const result = await window.cjFileBlob("/files/demo-console.txt");
    output.textContent = await result.text();
    state.textContent = exitCode === 0 ? "COMPLETE" : `EXIT ${exitCode}`;
    state.style.color = exitCode === 0 ? "var(--lime)" : "var(--pink)";
  } catch (error) {
    state.textContent = "ERROR";
    state.style.color = "var(--pink)";
    showJavaError(output, error);
  } finally {
    button.disabled = false;
    demoRunning = false;
  }
}

async function loadSources() {
  const list = document.getElementById("file-list");
  const code = document.getElementById("source-code");
  try {
    const response = await fetch(new URL("source-files.json", pageBase));
    if (!response.ok) throw new Error(`Could not load source file list (HTTP ${response.status}).`);
    const files = await response.json();
    document.getElementById("source-count").textContent = `${files.length} JAVA FILES`;
    document.getElementById("file-total").textContent = String(files.length);
    for (const name of files) {
      const button = document.createElement("button");
      button.className = "file-button";
      button.type = "button";
      button.innerHTML = '<span class="file-glyph">J</span>';
      button.append(document.createTextNode(name));
      button.addEventListener("click", () => selectSource(name, button));
      list.append(button);
    }
    if (files.length > 0) await selectSource(files[0], list.firstElementChild);
  } catch (error) {
    document.getElementById("source-count").textContent = "LOAD FAILED";
    list.textContent = error.message;
    code.textContent = error.message;
  }
}

async function selectSource(name, button) {
  const code = document.getElementById("source-code");
  document.querySelectorAll(".file-button").forEach((item) => item.classList.remove("active"));
  button.classList.add("active");
  document.getElementById("selected-file").textContent = name;
  code.className = "language-java";
  code.textContent = "Loading source…";
  try {
    const response = await fetch(new URL(`source/${encodeURIComponent(name)}`, pageBase));
    if (!response.ok) throw new Error(`Could not load ${name} (HTTP ${response.status}).`);
    code.textContent = await response.text();
    if (window.hljs) hljs.highlightElement(code);
  } catch (error) {
    code.textContent = error.message;
  }
}

tabs.forEach((tab) => tab.addEventListener("click", () => setTab(tab.dataset.panel)));
document.getElementById("run-demo").addEventListener("click", runDemo);
document.getElementById("fullscreen-button").addEventListener("click", async () => {
  const container = document.getElementById("simulator-container");
  try {
    if (document.fullscreenElement) await document.exitFullscreen();
    else await container.requestFullscreen();
  } catch (error) {
    console.error(error);
    document.getElementById("simulator-status").textContent = `Fullscreen unavailable: ${error.message}`;
  }
});

loadSources();
startSimulator();
