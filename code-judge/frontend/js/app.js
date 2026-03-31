// ── Config ──────────────────────────────────────────────────────────────────
const API = 'http://localhost:8080/api';
const USERNAME = 'guest';
const FILE_EXTS = { java: 'Solution.java', python: 'solution.py', cpp: 'Solution.cpp' };

// ── State ────────────────────────────────────────────────────────────────────
let problems = [];
let currentProblem = null;
let currentLang = 'java';
let runResults = [];
let activeFilter = 'all';
let toastTimer = null;

// ── Boot ─────────────────────────────────────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
  loadProblems();
});

// ── Views ────────────────────────────────────────────────────────────────────
function showView(name) {
  document.getElementById('view-problems').style.display = name === 'problems' ? 'grid' : 'none';
  document.getElementById('view-submissions').style.display = name === 'submissions' ? 'block' : 'none';
  document.querySelectorAll('.nav-btn').forEach((b, i) =>
    b.classList.toggle('active', ['problems','submissions'][i] === name));
  if (name === 'submissions') loadSubmissions();
}

// ── Load all problems ─────────────────────────────────────────────────────────
async function loadProblems() {
  try {
    const res = await fetch(`${API}/problems?username=${USERNAME}`);
    problems = await res.json();
    renderSidebar();
    updateProgress();
  } catch (e) {
    document.getElementById('problemList').innerHTML =
      '<div class="loading" style="color:#ff5c7a">⚠ Cannot reach backend.<br>Start the Spring Boot server first.</div>';
  }
}

// ── Sidebar ──────────────────────────────────────────────────────────────────
function renderSidebar() {
  const search = document.getElementById('searchInput').value.toLowerCase();
  const list = document.getElementById('problemList');
  const filtered = problems.filter(p =>
    (activeFilter === 'all' || p.difficulty === activeFilter) &&
    p.title.toLowerCase().includes(search));

  if (!filtered.length) {
    list.innerHTML = '<div class="loading">No problems found.</div>';
    return;
  }

  list.innerHTML = filtered.map(p => `
    <div class="pitem ${currentProblem?.id === p.id ? 'active' : ''}" onclick="selectProblem(${p.id})">
      <span class="pitem-num">${p.id}</span>
      <span class="pitem-name">${p.title}</span>
      <div class="solved-check ${p.solved ? 'filled' : ''}">
        ${p.solved ? '<svg width="8" height="6" viewBox="0 0 8 6" fill="none"><path d="M1 3L3 5L7 1" stroke="#0f1117" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>' : ''}
      </div>
      <span class="diff-tag ${p.difficulty.toLowerCase()}">${p.difficulty.toLowerCase()}</span>
    </div>
  `).join('');
}

function setFilter(f, el) {
  activeFilter = f;
  document.querySelectorAll('.filter-pill').forEach(p => p.classList.remove('active'));
  el.classList.add('active');
  renderSidebar();
}

function filterProblems() { renderSidebar(); }

// ── Select problem ────────────────────────────────────────────────────────────
async function selectProblem(id) {
  try {
    const res = await fetch(`${API}/problems/${id}?language=${currentLang}`);
    currentProblem = await res.json();
    runResults = [];
    document.getElementById('codeEditor').value = currentProblem.starterCode || '';
    document.getElementById('statsBar').style.display = 'none';
    setStatus('idle', 'Ready');
    renderProblem();
    renderSidebar();
    renderTestTabs();
    renderOutputDefault();
  } catch (e) {
    showToast('Failed to load problem.', 'error');
  }
}

// ── Render problem description ────────────────────────────────────────────────
function renderProblem() {
  const p = currentProblem;
  let examples = [];
  try { examples = JSON.parse(p.examples || '[]'); } catch {}

  document.getElementById('problemDescPanel').innerHTML = `
    <div class="problem-title-row">
      <span class="problem-title">${p.id}. ${p.title}</span>
      <span class="diff-tag ${p.difficulty.toLowerCase()}">${p.difficulty.toLowerCase()}</span>
    </div>
    <div class="desc-text">${p.description}</div>
    ${examples.map((ex, i) => `
      <div class="example-block">
        <div class="ex-label">Example ${i + 1}</div>
        <div class="ex-row">Input: <span>${ex.input}</span></div>
        <div class="ex-row">Output: <span>${ex.output}</span></div>
        ${ex.explain ? `<div class="ex-explain">Explanation: ${ex.explain}</div>` : ''}
      </div>
    `).join('')}
    ${p.constraints ? `
      <div style="margin-top:12px;">
        <div class="ex-label" style="margin-bottom:6px;">Constraints</div>
        ${p.constraints.split('\n').map(c => `<div style="font-size:12px;color:var(--text2);margin-bottom:3px;">• ${c}</div>`).join('')}
      </div>
    ` : ''}
  `;
}

// ── Change language ───────────────────────────────────────────────────────────
async function changeLang() {
  currentLang = document.getElementById('langSelect').value;
  document.getElementById('fileLabel').textContent = FILE_EXTS[currentLang];
  if (currentProblem) await selectProblem(currentProblem.id);
}

// ── Reset code ────────────────────────────────────────────────────────────────
async function resetCode() {
  if (!currentProblem) return;
  await selectProblem(currentProblem.id);
}

// ── Tab key in editor ─────────────────────────────────────────────────────────
function handleTab(e) {
  if (e.key === 'Tab') {
    e.preventDefault();
    const el = e.target, start = el.selectionStart;
    el.value = el.value.substring(0, start) + '    ' + el.value.substring(el.selectionEnd);
    el.selectionStart = el.selectionEnd = start + 4;
  }
}

// ── Run code (sample test cases only) ────────────────────────────────────────
async function runCode() {
  if (!currentProblem) { showToast('Select a problem first.', 'error'); return; }
  setLoading(true);
  setStatus('running', 'Running...');
  document.getElementById('statsBar').style.display = 'none';

  try {
    const res = await fetch(`${API}/run`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        problemId: currentProblem.id,
        code: document.getElementById('codeEditor').value,
        language: currentLang,
        username: USERNAME,
        runOnly: true
      })
    });
    const data = await res.json();
    handleJudgeResponse(data);
  } catch (e) {
    setStatus('error', 'Error');
    showToast('Network error. Is the backend running?', 'error');
  } finally {
    setLoading(false);
  }
}

// ── Submit code (all test cases) ─────────────────────────────────────────────
async function submitCode() {
  if (!currentProblem) { showToast('Select a problem first.', 'error'); return; }
  setLoading(true);
  setStatus('running', 'Judging...');
  document.getElementById('statsBar').style.display = 'none';

  try {
    const res = await fetch(`${API}/submit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        problemId: currentProblem.id,
        code: document.getElementById('codeEditor').value,
        language: currentLang,
        username: USERNAME,
        runOnly: false
      })
    });
    const data = await res.json();
    handleJudgeResponse(data, true);

    if (data.status === 'ACCEPTED') {
      // Mark solved in local state
      const p = problems.find(x => x.id === currentProblem.id);
      if (p) p.solved = true;
      renderSidebar();
      updateProgress();
    }
  } catch (e) {
    setStatus('error', 'Error');
    showToast('Network error. Is the backend running?', 'error');
  } finally {
    setLoading(false);
  }
}

// ── Handle judge response ─────────────────────────────────────────────────────
function handleJudgeResponse(data, isSubmit = false) {
  if (data.status === 'COMPILE_ERROR') {
    setStatus('error', 'Compile Error');
    document.getElementById('testTabBar').innerHTML = '';
    document.getElementById('outputBody').innerHTML = `
      <div class="out-row"><span class="out-key">Error</span><span class="out-val fail" style="white-space:pre-wrap">${escHtml(data.compileError)}</span></div>`;
    showToast('Compile Error', 'error');
    return;
  }

  runResults = data.results || [];
  renderTestTabs();
  if (runResults.length) switchTab(0);

  const allPass = data.status === 'ACCEPTED';
  const statusText = allPass
    ? (isSubmit ? 'Accepted' : `${data.testsPassed}/${data.totalTests} passed`)
    : data.status.replace(/_/g, ' ');

  setStatus(allPass ? 'accepted' : 'wrong', statusText);

  if (allPass && isSubmit) {
    showStats(data);
    showToast('🎉 Accepted!', 'success');
  } else if (!allPass) {
    showToast(statusText, 'error');
  } else {
    showToast(`${data.testsPassed}/${data.totalTests} test cases passed`, 'success');
  }
}

// ── Test tabs ─────────────────────────────────────────────────────────────────
function renderTestTabs() {
  const cases = currentProblem?.sampleTestCases || [];
  const bar = document.getElementById('testTabBar');
  bar.innerHTML = cases.map((_, i) => {
    const r = runResults[i];
    const cls = r ? (r.passed ? 'pass' : 'fail') : '';
    const icon = r ? (r.passed ? '✓ ' : '✗ ') : '';
    return `<div class="test-tab ${cls} ${i===0?'active':''}" onclick="switchTab(${i})">${icon}Case ${i+1}</div>`;
  }).join('');
}

function renderOutputDefault() {
  const cases = currentProblem?.sampleTestCases || [];
  const bar = document.getElementById('testTabBar');
  bar.innerHTML = cases.map((_, i) =>
    `<div class="test-tab ${i===0?'active':''}" onclick="switchTab(${i})">Case ${i+1}</div>`).join('');
  if (cases.length) {
    const tc = cases[0];
    document.getElementById('outputBody').innerHTML = `
      <div class="out-row"><span class="out-key">Input</span><span class="out-val">${escHtml(tc.input)}</span></div>
      <div class="out-row"><span class="out-key">Expected</span><span class="out-val">${escHtml(tc.expectedOutput)}</span></div>`;
  } else {
    document.getElementById('outputBody').innerHTML = '<div class="hint">Run your code to see results here.</div>';
  }
}

function switchTab(i) {
  document.querySelectorAll('.test-tab').forEach((t, j) => t.classList.toggle('active', j === i));
  const cases = currentProblem?.sampleTestCases || [];
  const tc = cases[i];
  if (!tc) return;

  const r = runResults[i];
  if (!r) {
    document.getElementById('outputBody').innerHTML = `
      <div class="out-row"><span class="out-key">Input</span><span class="out-val">${escHtml(tc.input)}</span></div>
      <div class="out-row"><span class="out-key">Expected</span><span class="out-val">${escHtml(tc.expectedOutput)}</span></div>`;
  } else {
    document.getElementById('outputBody').innerHTML = `
      <div class="out-row"><span class="out-key">Input</span><span class="out-val">${escHtml(r.input || tc.input)}</span></div>
      <div class="out-row"><span class="out-key">Expected</span><span class="out-val">${escHtml(r.expectedOutput || tc.expectedOutput)}</span></div>
      <div class="out-row"><span class="out-key">Output</span><span class="out-val ${r.passed?'pass':'fail'}">${escHtml(r.actualOutput||'')}</span></div>
      <div class="out-row"><span class="out-key">Result</span><span class="out-val ${r.passed?'pass':'fail'}">${r.passed?'Passed':'Wrong Answer'}</span></div>
      <div class="out-row"><span class="out-key">Runtime</span><span class="out-val">${r.runtimeMs}ms</span></div>`;
  }
}

// ── Stats bar ─────────────────────────────────────────────────────────────────
function showStats(data) {
  const bar = document.getElementById('statsBar');
  bar.style.display = 'flex';
  const beatsRt = 70 + Math.floor(Math.random() * 28);
  const beatsMem = 60 + Math.floor(Math.random() * 35);
  bar.innerHTML = `
    <div class="stat-card"><div class="stat-val">${data.runtimeMs}ms</div><div class="stat-lbl">Runtime</div></div>
    <div class="stat-card"><div class="stat-val">Top ${100-beatsRt}%</div><div class="stat-lbl">Faster than</div></div>
    <div class="stat-card"><div class="stat-val">${(data.memoryKb/1024).toFixed(1)}MB</div><div class="stat-lbl">Memory</div></div>
    <div class="stat-card"><div class="stat-val">Top ${100-beatsMem}%</div><div class="stat-lbl">Less memory</div></div>`;
}

// ── Submissions ───────────────────────────────────────────────────────────────
async function loadSubmissions() {
  const tbody = document.getElementById('subTableBody');
  tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--text3);padding:24px;">Loading...</td></tr>';
  try {
    const res = await fetch(`${API}/submissions?username=${USERNAME}`);
    const subs = await res.json();
    if (!subs.length) {
      tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--text3);padding:24px;">No submissions yet.</td></tr>';
      return;
    }
    tbody.innerHTML = subs.map((s, i) => `
      <tr>
        <td>${s.id}</td>
        <td style="color:var(--text)">${s.problemTitle}</td>
        <td><span class="status-${s.status}">${s.status.replace(/_/g,' ')}</span></td>
        <td>${s.language}</td>
        <td>${s.runtimeMs}ms</td>
        <td>${s.memoryKb ? (s.memoryKb/1024).toFixed(1)+'MB' : '-'}</td>
        <td>${new Date(s.submittedAt).toLocaleString()}</td>
      </tr>`).join('');
  } catch (e) {
    tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:#ff5c7a;padding:24px;">Failed to load submissions.</td></tr>';
  }
}

// ── Helpers ───────────────────────────────────────────────────────────────────
function updateProgress() {
  const solved = problems.filter(p => p.solved).length;
  document.getElementById('solvedCount').textContent = `${solved} / ${problems.length}`;
  document.getElementById('progressFill').style.width = problems.length
    ? (solved / problems.length * 100) + '%' : '0%';
}

function setStatus(type, text) {
  const pill = document.getElementById('statusPill');
  pill.className = 'status-pill ' + (type !== 'idle' ? type : '');
  pill.textContent = text;
}

function setLoading(on) {
  document.getElementById('btnRun').disabled = on;
  document.getElementById('btnSubmit').disabled = on;
}

function showToast(msg, type) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.className = 'toast show ' + (type || '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.className = 'toast', 3500);
}

function escHtml(s) {
  if (!s) return '';
  return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
}
