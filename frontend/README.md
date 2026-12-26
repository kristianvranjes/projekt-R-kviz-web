# KvizArena – frontend (Express + EJS + vanilla JS)

## Pokretanje
```
cd frontend
npm install
npm run mock     # radi odmah, s privremenim API-jem u memoriji (http://localhost:3000)
npm start        # prosljeđuje /api na Spring backend (zadano http://127.0.0.1:8080)
```
Druga adresa backenda: `API_URL=http://... npm start`.

## Što je gotovo (osnova / MVP)
Javni kvizovi + pretraga, prijava (privremena, samo ime), moji kvizovi, editor kviza (jedan točan / više točnih / točno-netočno),
rješavanje s timerom koji prati vrijeme poslužitelja, rezultat s pregledom odgovora, povijest pokušaja, dijeljenje linkom.
Nije još napravljeno: live kviz, dvoboji i ELO (backend za to ne postoji).

## API (implementirano u backendu: `QuizController`, `AttemptController`)
Korisnik dolazi u zaglavlju `X-User-Id` (UUID) dok se ne napravi prava prijava. Greške: JSON `{ "message": "..." }`.

| Metoda | Putanja | Tijelo → odgovor |
|---|---|---|
| GET | /api/quizzes | → `List<QuizSummaryResponse>` (javni) |
| GET | /api/quizzes/mine | → `List<QuizSummaryResponse>` |
| POST | /api/quizzes | `QuizRequest` → `QuizEditorResponse` (201) |
| GET | /api/quizzes/{id} | → `QuizResponse` (bez točnih odgovora) |
| GET | /api/quizzes/{id}/edit | → `QuizEditorResponse` |
| PUT | /api/quizzes/{id} | `QuizRequest` → `QuizEditorResponse` |
| DELETE | /api/quizzes/{id} | → 204 |
| POST | /api/quizzes/{id}/attempts | → `AttemptResponse` (201) |
| GET | /api/attempts/{id} | → `AttemptResponse` (nastavak nakon osvježavanja) |
| POST | /api/attempts/{id}/answers | `SubmitAnswerRequest` → `AttemptResponse` (status COMPLETED nakon zadnjeg) |
| GET | /api/attempts/{id}/result | → `QuizResultResponse` |
| GET | /api/attempts/mine | → `List<QuizResultResponse>` (završeni pokušaji) |

Greške pretvara `GlobalExceptionHandler` u backendu. `mock-api.js` ostaje za rad na frontendu bez Jave.

## Pokretanje cijele aplikacije (Docker)
```
docker compose up -d --build     # u korijenu repozitorija → http://localhost
```
Podaci su u memoriji backenda: restart ili redeploy briše sve kvizove i rezultate.
