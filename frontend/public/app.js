(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const fmtDate = d => new Date(d).toLocaleString('hr-HR');
  const fmtDur = s => (s >= 60 ? Math.floor(s / 60) + ' min ' : '') + (s % 60) + ' s';
  const body = document.body, page = body.dataset.page, id = body.dataset.id;

  async function api(path, opt = {}) {
    const r = await fetch('/api' + path, { method: opt.method || 'GET', headers: { 'Content-Type': 'application/json' }, body: opt.body ? JSON.stringify(opt.body) : undefined });
    const t = await r.text(); let d = null;
    try { d = t ? JSON.parse(t) : null; } catch {}
    if (!r.ok) throw new Error((d && d.message) || 'Greška ' + r.status);
    return d;
  }
  const quizTitle = async q => { try { return (await api('/quizzes/' + q)).title; } catch { return '(kviz nedostupan)'; } };
  const card = x => `<a class="card" href="/kviz/${x.id}"><h3>${esc(x.title)}</h3><p>${esc(x.description || '')}</p><span class="muted">${x.questionCount} pitanja</span></a>`;

  const logout = $('#logout');
  if (logout) logout.onclick = () => { ['uid', 'uname'].forEach(n => document.cookie = n + '=; path=/; max-age=0'); location.href = '/'; };

  const pages = {};

  pages.index = async () => {
    const box = $('#list'), q = $('#q'); let all = [];
    const draw = () => {
      const f = q.value.toLowerCase(), l = all.filter(x => (x.title + ' ' + (x.description || '')).toLowerCase().includes(f));
      box.innerHTML = l.length ? l.map(card).join('') : '<p class="muted">Nema kvizova.</p>';
    };
    try { all = await api('/quizzes'); draw(); } catch (e) { box.innerHTML = `<p class="err">${esc(e.message)}</p>`; }
    q.oninput = draw;
  };

  pages.login = () => {
    $('#f').onsubmit = e => {
      e.preventDefault();
      const name = $('#name').value.trim(); if (!name) return;
      const uid = localStorage.getItem('uid') || crypto.randomUUID(); localStorage.setItem('uid', uid);
      const set = (k, v) => document.cookie = `${k}=${encodeURIComponent(v)}; path=/; max-age=31536000; SameSite=Lax`;
      set('uid', uid); set('uname', name);
      location.href = body.dataset.next || '/';
    };
  };

  pages.mine = async () => {
    const box = $('#mine'), hist = $('#hist');
    const load = async () => {
      try {
        const l = await api('/quizzes/mine');
        box.innerHTML = l.length ? l.map(x => `<div class="card"><h3>${esc(x.title)}</h3><p class="muted">${x.questionCount} pitanja · ${x.isPublic ? 'javni' : 'privatni'}</p>
          <div class="row"><a class="btn sm" href="/kviz/${x.id}">Igraj</a><a class="btn sm ghost" href="/kviz/${x.id}/uredi">Uredi</a>
          <button class="btn sm ghost" data-copy="${x.id}">Kopiraj link</button><button class="btn sm danger" data-del="${x.id}">Obriši</button></div></div>`).join('')
          : '<p class="muted">Još nema kvizova. <a href="/kviz/novi">Napravi prvi</a>.</p>';
      } catch (e) { box.innerHTML = `<p class="err">${esc(e.message)}</p>`; }
    };
    box.onclick = async e => {
      const c = e.target.dataset.copy, d = e.target.dataset.del;
      if (c) { navigator.clipboard.writeText(location.origin + '/kviz/' + c); e.target.textContent = 'Kopirano ✓'; }
      if (d && confirm('Obrisati kviz?')) { try { await api('/quizzes/' + d, { method: 'DELETE' }); load(); } catch (er) { alert(er.message); } }
    };
    load();
    try {
      const h = await api('/attempts/mine'), t = {};
      await Promise.all([...new Set(h.map(x => x.quizId))].map(async q => t[q] = await quizTitle(q)));
      hist.innerHTML = h.length ? `<table><tr><th>Kviz</th><th>Bodovi</th><th>Datum</th><th></th></tr>${h.map(x => `<tr><td>${esc(t[x.quizId])}</td><td>${x.score} / ${x.maxScore} (${Math.round(x.percentage)} %)</td><td>${fmtDate(x.completedAt)}</td><td><a href="/rezultat/${x.attemptId}">Pregled</a></td></tr>`).join('')}</table>` : '<p class="muted">Još nema završenih pokušaja.</p>';
    } catch (e) { hist.innerHTML = `<p class="err">${esc(e.message)}</p>`; }
  };

  pages.editor = async () => {
    const msg = $('#msg'), root = $('#qs');
    const blank = () => ({ text: '', type: 'SINGLE_CHOICE', timeLimitSeconds: 20, points: 100, options: [{ text: '', correct: true }, { text: '', correct: false }] });
    let s = { title: '', description: '', isPublic: true, questions: [blank()] };
    if (id) {
      try {
        const d = await api(`/quizzes/${id}/edit`);
        s = { title: d.title, description: d.description || '', isPublic: d.isPublic, questions: d.questions.map(q => ({ text: q.text, type: q.type, timeLimitSeconds: q.timeLimitSeconds, points: q.pts, options: q.options.map(o => ({ text: o.text, correct: o.correct })) })) };
      } catch (e) { msg.textContent = e.message; return; }
    }
    $('#title').value = s.title; $('#desc').value = s.description; $('#pub').checked = s.isPublic;
    $('#title').oninput = e => s.title = e.target.value; $('#desc').oninput = e => s.description = e.target.value; $('#pub').onchange = e => s.isPublic = e.target.checked;
    const TYPES = { SINGLE_CHOICE: 'Jedan točan', MULTIPLE_CHOICE: 'Više točnih', TRUE_FALSE: 'Točno/netočno' };

    const draw = () => {
      root.innerHTML = s.questions.map((q, i) => `<section class="card q" data-i="${i}">
        <div class="row between"><b>Pitanje ${i + 1}</b><button type="button" class="btn sm danger" data-act="delq">Ukloni</button></div>
        <input data-f="text" placeholder="Tekst pitanja" value="${esc(q.text)}">
        <div class="row">
          <label>Tip<select data-f="type">${Object.entries(TYPES).map(([k, v]) => `<option value="${k}"${k === q.type ? ' selected' : ''}>${v}</option>`).join('')}</select></label>
          <label>Vrijeme (s)<input type="number" min="5" max="300" data-f="timeLimitSeconds" value="${q.timeLimitSeconds}"></label>
          <label>Bodovi<input type="number" min="1" max="1000" data-f="points" value="${q.points}"></label>
        </div>
        ${q.options.map((o, j) => `<div class="row opt" data-j="${j}">
          <input type="${q.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'}" name="c${i}" data-f="correct" title="Točan odgovor"${o.correct ? ' checked' : ''}>
          <input data-f="otext" placeholder="Odgovor ${j + 1}" value="${esc(o.text)}"${q.type === 'TRUE_FALSE' ? ' readonly' : ''}>
          ${q.type !== 'TRUE_FALSE' && q.options.length > 2 ? '<button type="button" class="btn sm ghost" data-act="delo">×</button>' : ''}</div>`).join('')}
        ${q.type !== 'TRUE_FALSE' && q.options.length < 10 ? '<button type="button" class="btn sm ghost" data-act="addo">+ Odgovor</button>' : ''}
      </section>`).join('');
    };

    root.addEventListener('input', e => {
      const f = e.target.dataset.f, qe = e.target.closest('[data-i]'); if (!f || !qe) return;
      const q = s.questions[qe.dataset.i], oe = e.target.closest('[data-j]'), o = oe && q.options[oe.dataset.j];
      if (f === 'text') q.text = e.target.value;
      if (f === 'otext') o.text = e.target.value;
      if (f === 'timeLimitSeconds' || f === 'points') q[f] = Number(e.target.value);
    });
    root.addEventListener('change', e => {
      const f = e.target.dataset.f, qe = e.target.closest('[data-i]'); if (!f || !qe) return;
      const q = s.questions[qe.dataset.i];
      if (f === 'type') {
        q.type = e.target.value;
        if (q.type === 'TRUE_FALSE') q.options = [{ text: 'Točno', correct: true }, { text: 'Netočno', correct: false }];
        else if (q.type === 'SINGLE_CHOICE') { const k = Math.max(0, q.options.findIndex(o => o.correct)); q.options.forEach((o, j) => o.correct = j === k); }
        draw();
      }
      if (f === 'correct') {
        const j = Number(e.target.closest('[data-j]').dataset.j);
        if (q.type === 'MULTIPLE_CHOICE') q.options[j].correct = e.target.checked; else q.options.forEach((o, k) => o.correct = k === j);
      }
    });
    root.addEventListener('click', e => {
      const a = e.target.dataset.act, qe = e.target.closest('[data-i]'); if (!a) return;
      const i = Number(qe.dataset.i), q = s.questions[i];
      if (a === 'delq' && s.questions.length > 1) s.questions.splice(i, 1);
      if (a === 'addo') q.options.push({ text: '', correct: false });
      if (a === 'delo') q.options.splice(Number(e.target.closest('[data-j]').dataset.j), 1);
      draw();
    });
    $('#addq').onclick = () => { s.questions.push(blank()); draw(); };
    $('#save').onclick = async () => {
      msg.textContent = '';
      try {
        const body = { title: s.title, description: s.description, isPublic: s.isPublic, questions: s.questions };
        await api(id ? '/quizzes/' + id : '/quizzes', { method: id ? 'PUT' : 'POST', body });
        location.href = '/moji-kvizovi';
      } catch (e) { msg.textContent = e.message; }
    };
    draw();
  };

  pages.play = async () => {
    const box = $('#play'), key = 'attempt:' + id; let tick;
    const show = a => {
      clearInterval(tick);
      if (a.status !== 'IN_PROGRESS') { sessionStorage.removeItem(key); location.href = '/rezultat/' + a.attemptId; return; }
      sessionStorage.setItem(key, a.attemptId);
      const q = a.currentQuestion, multi = q.type === 'MULTIPLE_CHOICE';
      const end = new Date(a.questionDeadline) - (new Date(a.serverTime) - Date.now()), total = q.timeLimitSeconds * 1000; // vrijeme poslužitelja, ne lokalno odbrojavanje
      box.innerHTML = `<div class="row between"><span class="muted">Pitanje ${a.currentQnIdx + 1} / ${a.totalQuestions}</span><span id="t" class="timer"></span></div>
        <div class="bar"><i id="bar"></i></div><h2>${esc(q.text)}</h2>${multi ? '<p class="muted">Odaberi sve točne odgovore.</p>' : ''}
        ${q.options.map(o => `<label class="opt-btn"><input type="${multi ? 'checkbox' : 'radio'}" name="o" value="${o.id}"><span>${esc(o.text)}</span></label>`).join('')}
        <button id="send" class="btn">Potvrdi odgovor</button><p id="msg" class="err"></p>`;
      let sent = false;
      const send = async () => {
        if (sent) return; sent = true; clearInterval(tick);
        const ids = [...box.querySelectorAll('input:checked')].map(i => i.value);
        try { show(await api(`/attempts/${a.attemptId}/answers`, { method: 'POST', body: { questionId: q.id, selectedOptionIds: ids } })); }
        catch (e) { sent = false; $('#msg').textContent = e.message; }
      };
      const upd = () => { const left = Math.max(0, end - Date.now()); $('#t').textContent = Math.ceil(left / 1000) + ' s'; $('#bar').style.width = (left / total * 100) + '%'; if (left <= 0) send(); };
      upd(); tick = setInterval(upd, 200); $('#send').onclick = send;
    };

    const saved = sessionStorage.getItem(key);
    if (saved) { try { show(await api('/attempts/' + saved)); return; } catch { sessionStorage.removeItem(key); } }
    let quiz;
    try { quiz = await api('/quizzes/' + id); } catch (e) { box.innerHTML = `<p class="err">${esc(e.message)}</p>`; return; }
    box.innerHTML = `<h1>${esc(quiz.title)}</h1><p>${esc(quiz.description || '')}</p><p class="muted">${quiz.questions.length} pitanja · svako ima vremensko ograničenje</p>
      <div class="row"><button id="start" class="btn">Započni kviz</button><button id="copy" class="btn ghost">Kopiraj link</button></div><p id="msg" class="err"></p>`;
    $('#copy').onclick = e => { navigator.clipboard.writeText(location.href); e.target.textContent = 'Kopirano ✓'; };
    $('#start').onclick = async () => { try { show(await api(`/quizzes/${id}/attempts`, { method: 'POST' })); } catch (e) { $('#msg').textContent = e.message; } };
  };

  pages.result = async () => {
    const box = $('#res');
    try {
      const r = await api(`/attempts/${id}/result`), title = await quizTitle(r.quizId);
      const li = (a, o) => { const sel = a.selectedOptionIds.includes(o.id), cor = a.correctOptionIds.includes(o.id); return `<li class="${cor ? 'ok' : sel ? 'bad' : ''}">${esc(o.text)}${sel ? ' <small>(tvoj odgovor)</small>' : ''}${cor ? ' ✓' : ''}</li>`; };
      box.innerHTML = `<h1>${esc(title)}</h1><p class="score">${r.score} / ${r.maxScore} <small class="muted">(${Math.round(r.percentage)} %)</small></p>
        <div class="stats"><div><b>${r.correctAnswers}</b>točno</div><div><b>${r.incorrectAnswers}</b>netočno</div><div><b>${r.unansweredQn}</b>bez odgovora</div><div><b>${fmtDur(r.durationSeconds)}</b>trajanje</div></div>
        <div class="row"><a class="btn" href="/kviz/${r.quizId}">Igraj ponovno</a><a class="btn ghost" href="/">Javni kvizovi</a><a class="btn ghost" href="/moji-kvizovi">Moji kvizovi</a></div>
        <h2>Pregled odgovora</h2><div class="rev">${r.answers.map((a, i) => `<div class="card"><div class="row between"><b>${i + 1}. ${esc(a.questionText)}</b>
          <span class="tag ${a.correct ? 'ok' : ''}">${a.correct ? 'Točno' : a.timedOut ? 'Isteklo vrijeme' : 'Netočno'} · ${a.earnedPts}/${a.maxPts}</span></div>
          <ul>${a.options.map(o => li(a, o)).join('')}</ul></div>`).join('')}</div>`;
    } catch (e) { box.innerHTML = `<p class="err">${esc(e.message)}</p>`; }
  };

  if (pages[page]) pages[page]();
})();
