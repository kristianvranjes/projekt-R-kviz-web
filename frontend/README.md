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

## API koji frontend očekuje (backend treba controllere, trenutno postoji samo `/api/health`)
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

Backend još treba: `@RestControllerAdvice` koji exceptione pretvara u 400/403/404/409 s `message`, i `AttemptService` (DTO-ovi i modeli već postoje).
Referentna implementacija logike je u `mock-api.js`.
