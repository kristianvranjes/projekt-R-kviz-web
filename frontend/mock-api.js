// Privremeni API u memoriji, oblikovan prema DTO-ovima iz backenda. Koristi se s: npm run mock
// Točni odgovori nikad ne idu klijentu prije predaje (kao i u pravom backendu).
const { Router } = require('express');
const { randomUUID: uuid } = require('crypto');
const r = Router(), quizzes = new Map(), attempts = new Map();
const fail = (code, msg) => { throw { code, msg }; };
const uid = req => req.get('X-User-Id') || null;
const h = fn => (req, res) => {
  try { fn(req, res); } catch (e) {
    if (e.code) res.status(e.code).json({ message: e.msg });
    else if (typeof e === 'string') res.status(400).json({ message: e });
    else { console.error(e); res.status(500).json({ message: 'Greška na poslužitelju.' }); }
  }
};
const summary = q => ({ id: q.id, title: q.title, description: q.description, isPublic: q.isPublic, questionCount: q.questions.length, createdAt: q.createdAt });
const hidden = q => ({ id: q.id, text: q.text, type: q.type, timeLimitSeconds: q.timeLimitSeconds, pts: q.pts, options: q.options.map(o => ({ id: o.id, text: o.text })) });
const getQuiz = id => quizzes.get(id) || fail(404, 'Kviz nije pronađen.');
const owns = (q, u) => (u && u === q.ownerId) || fail(403, 'Nemate vlasništvo nad ovim kvizom.');
const access = (q, u) => q.isPublic || owns(q, u);

function build(b, owner, old) {
  if (!b.title || !b.title.trim()) throw 'Naslov je obavezan.';
  if (!b.questions || !b.questions.length) throw 'Kviz mora imati barem jedno pitanje.';
  const questions = b.questions.map((q, i) => {
    const n = q.options.filter(o => o.correct).length, p = `Pitanje ${i + 1}: `;
    if (!q.text || !q.text.trim() || q.options.length < 2 || q.options.some(o => !o.text || !o.text.trim())) throw p + 'upišite tekst pitanja i barem dva odgovora.';
    if (q.type === 'SINGLE_CHOICE' && n !== 1) throw p + 'mora imati točno jedan točan odgovor.';
    if (q.type === 'MULTIPLE_CHOICE' && n < 2) throw p + 'mora imati barem dva točna odgovora.';
    if (q.type === 'TRUE_FALSE' && (q.options.length !== 2 || n !== 1)) throw p + 'T/N ima dva odgovora i jedan točan.';
    return { id: uuid(), text: q.text.trim(), type: q.type, timeLimitSeconds: q.timeLimitSeconds, pts: q.points,
      options: q.options.map(o => ({ id: uuid(), text: o.text.trim(), correct: !!o.correct })) };
  });
  const now = new Date().toISOString();
  return { id: old ? old.id : uuid(), ownerId: owner, title: b.title.trim(), description: b.description || '', isPublic: !!b.isPublic, createdAt: old ? old.createdAt : now, questions };
}

// --- Kvizovi ---
r.get('/quizzes', h((req, res) => res.json([...quizzes.values()].filter(q => q.isPublic).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(summary))));
r.get('/quizzes/mine', h((req, res) => res.json([...quizzes.values()].filter(q => q.ownerId === uid(req)).sort((a, b) => b.createdAt.localeCompare(a.createdAt)).map(summary))));
r.post('/quizzes', h((req, res) => { const q = build(req.body, uid(req) || fail(403, 'Prijava je obavezna.')); quizzes.set(q.id, q); res.status(201).json(q); }));
r.get('/quizzes/:id', h((req, res) => { const q = getQuiz(req.params.id); access(q, uid(req)); res.json({ ...summary(q), ownerId: q.ownerId, updatedAt: q.createdAt, questions: q.questions.map(hidden) }); }));
r.get('/quizzes/:id/edit', h((req, res) => { const q = getQuiz(req.params.id); owns(q, uid(req)); res.json(q); }));
r.put('/quizzes/:id', h((req, res) => { const o = getQuiz(req.params.id); owns(o, uid(req)); const q = build(req.body, o.ownerId, o); quizzes.set(q.id, q); res.json(q); }));
r.delete('/quizzes/:id', h((req, res) => { owns(getQuiz(req.params.id), uid(req)); quizzes.delete(req.params.id); res.status(204).end(); }));

// --- Pokušaji ---
const view = a => {
  const q = quizzes.get(a.quizId), cur = a.status === 'IN_PROGRESS' ? q.questions[a.idx] : null;
  return { attemptId: a.id, quizId: a.quizId, status: a.status, currentQnIdx: a.idx, totalQuestions: q.questions.length, startedAt: a.startedAt,
    questionDeadline: a.deadline, serverTime: new Date().toISOString(), currentQuestion: cur ? hidden(cur) : null };
};
const deadline = q => new Date(Date.now() + q.timeLimitSeconds * 1000).toISOString();
const mine = (a, u) => (a && a.userId === u) || fail(404, 'Pokušaj nije pronađen.');
const result = a => {
  const q = quizzes.get(a.quizId);
  const answers = q.questions.map(qq => {
    const s = a.answers.find(x => x.questionId === qq.id) || {};
    return { questionId: qq.id, questionText: qq.text, options: qq.options.map(o => ({ id: o.id, text: o.text })), selectedOptionIds: s.selected || [],
      correctOptionIds: qq.options.filter(o => o.correct).map(o => o.id), correct: !!s.correct, timedOut: !!s.timedOut, earnedPts: s.earned || 0, maxPts: qq.pts, submittedAt: s.at || null };
  });
  const correct = answers.filter(x => x.correct).length, unans = answers.filter(x => !x.selectedOptionIds.length).length;
  const maxScore = answers.reduce((s, x) => s + x.maxPts, 0);
  return { attemptId: a.id, quizId: a.quizId, userId: a.userId, totalQn: answers.length, correctAnswers: correct, incorrectAnswers: answers.length - correct - unans,
    unansweredQn: unans, score: a.score, maxScore, percentage: maxScore ? a.score / maxScore * 100 : 0,
    durationSeconds: Math.round((new Date(a.completedAt) - new Date(a.startedAt)) / 1000), completedAt: a.completedAt, answers };
};
r.post('/quizzes/:id/attempts', h((req, res) => {
  const q = getQuiz(req.params.id), u = uid(req) || fail(403, 'Prijava je obavezna.'); access(q, u);
  const a = { id: uuid(), quizId: q.id, userId: u, status: 'IN_PROGRESS', startedAt: new Date().toISOString(), idx: 0, deadline: deadline(q.questions[0]), answers: [], score: 0 };
  attempts.set(a.id, a); res.status(201).json(view(a));
}));
r.get('/attempts/mine', h((req, res) => res.json([...attempts.values()].filter(a => a.userId === uid(req) && a.status !== 'IN_PROGRESS').sort((a, b) => b.completedAt.localeCompare(a.completedAt)).map(result))));
r.get('/attempts/:id', h((req, res) => { const a = attempts.get(req.params.id); mine(a, uid(req)); res.json(view(a)); }));
r.post('/attempts/:id/answers', h((req, res) => {
  const a = attempts.get(req.params.id); mine(a, uid(req));
  if (a.status !== 'IN_PROGRESS') fail(409, 'Pokušaj je već završen.');
  const q = quizzes.get(a.quizId), cur = q.questions[a.idx], { questionId, selectedOptionIds } = req.body;
  if (questionId !== cur.id) fail(409, 'Odgovor ne pripada trenutnom pitanju.');
  const timedOut = Date.now() > new Date(a.deadline).getTime() + 1500; // mala tolerancija za mrežu
  const sel = timedOut ? [] : selectedOptionIds, ids = cur.options.map(o => o.id);
  const right = cur.options.filter(o => o.correct).map(o => o.id);
  const correct = !timedOut && sel.every(i => ids.includes(i)) && sel.length === right.length && right.every(i => sel.includes(i));
  const earned = correct ? cur.pts : 0;
  a.answers.push({ questionId, selected: sel, correct, timedOut, earned, at: new Date().toISOString() });
  a.score += earned; a.idx++;
  if (a.idx >= q.questions.length) { a.status = 'COMPLETED'; a.completedAt = new Date().toISOString(); } else a.deadline = deadline(q.questions[a.idx]);
  res.json(view(a));
}));
r.get('/attempts/:id/result', h((req, res) => { const a = attempts.get(req.params.id); mine(a, uid(req)); if (a.status === 'IN_PROGRESS') fail(409, 'Pokušaj još traje.'); res.json(result(a)); }));

// Primjer kviza
const T = (t, c) => ({ text: t, correct: c });
const seed = build({ title: 'Opće znanje: zagrijavanje', description: 'Kratki primjer kviza za isprobavanje aplikacije.', isPublic: true, questions: [
  { text: 'Glavni grad Hrvatske je Zagreb.', type: 'TRUE_FALSE', timeLimitSeconds: 10, points: 100, options: [T('Točno', true), T('Netočno', false)] },
  { text: 'Koji je najveći planet Sunčevog sustava?', type: 'SINGLE_CHOICE', timeLimitSeconds: 15, points: 100, options: [T('Mars', false), T('Jupiter', true), T('Venera', false), T('Zemlja', false)] },
  { text: 'Koji od navedenih su programski jezici?', type: 'MULTIPLE_CHOICE', timeLimitSeconds: 20, points: 200, options: [T('Java', true), T('HTML', false), T('Python', true), T('CSS', false)] },
] }, '00000000-0000-0000-0000-000000000000');
quizzes.set(seed.id, seed);
module.exports = r;
