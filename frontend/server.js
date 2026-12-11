// KvizArena frontend: Express poslužuje EJS stranice i prosljeđuje /api na Spring backend.
const express = require('express');
const path = require('path');

const PORT = process.env.PORT || 3000;
const API = process.env.API_URL || 'http://127.0.0.1:8080';
const MOCK = process.argv.includes('--mock') || process.env.MOCK === '1';

const app = express();
app.set('view engine', 'ejs');
app.set('views', path.join(__dirname, 'views'));
app.use(express.static(path.join(__dirname, 'public')));

// Privremena "prijava": korisnik je cookie uid (UUID) + uname. Zamijeniti pravom prijavom kad backend dobije auth.
const getCookie = (req, n) => ((req.headers.cookie || '').split('; ').find(c => c.startsWith(n + '=')) || '').split('=')[1];
app.use((req, res, next) => {
  const id = getCookie(req, 'uid');
  req.user = id ? { id, name: decodeURIComponent(getCookie(req, 'uname') || '') } : null;
  res.locals.user = req.user;
  next();
});

// --- API: mock ili proxy na backend (backend čita korisnika iz zaglavlja X-User-Id) ---
app.use('/api', express.json(), (req, res, next) => { req.headers['x-user-id'] = req.user ? req.user.id : ''; next(); });
if (MOCK) {
  app.use('/api', require('./mock-api'));
} else {
  app.use('/api', async (req, res) => {
    try {
      const hasBody = !['GET', 'HEAD', 'DELETE'].includes(req.method);
      const r = await fetch(API + '/api' + req.url, {
        method: req.method,
        headers: { 'Content-Type': 'application/json', 'X-User-Id': req.headers['x-user-id'] },
        body: hasBody ? JSON.stringify(req.body) : undefined,
      });
      res.status(r.status).type('json').send(await r.text());
    } catch (e) {
      res.status(502).json({ message: 'Backend nije dostupan (' + API + ').' });
    }
  });
}

// --- Stranice ---
const page = (view, title, auth) => (req, res) => {
  if (auth && !req.user) return res.redirect('/prijava?next=' + encodeURIComponent(req.originalUrl));
  const next = /^\/(?!\/)/.test(req.query.next || '') ? req.query.next : '/';
  res.render(view, { title, page: view, id: req.params.id || '', next });
};
app.get('/', page('index', 'Javni kvizovi'));
app.get('/prijava', page('login', 'Prijava'));
app.get('/moji-kvizovi', page('mine', 'Moji kvizovi', true));
app.get('/kviz/novi', page('editor', 'Novi kviz', true));
app.get('/kviz/:id/uredi', page('editor', 'Uredi kviz', true));
app.get('/kviz/:id', page('play', 'Kviz', true));
app.get('/rezultat/:id', page('result', 'Rezultat', true));

app.listen(PORT, () => console.log(`KvizArena frontend: http://localhost:${PORT}  (${MOCK ? 'MOCK API' : 'backend ' + API})`));
