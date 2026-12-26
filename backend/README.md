# KvizArena – backend (Spring Boot) i baza (PostgreSQL)

## Preduvjeti
- Java 21 (`java -version`)
- Docker i Docker Compose
- Maven wrapper dolazi s projektom (`mvnw`)

## Pokretanje
```
docker compose up -d db          # PostgreSQL na localhost:5433
cd backend
sh mvnw spring-boot:run          # API na http://localhost:8080
```
Zaustavljanje: `Ctrl+C` (backend), `docker compose stop db` (baza; podaci ostaju).
Sve zajedno s frontendom: `bash start-all.sh`.

## Baza
| Postavka | Vrijednost |
|---|---|
| Host / port | localhost:5433 (u kontejneru 5432) |
| Baza / korisnik / lozinka | kviz / kviz / kviz |
| Spajanje | `psql postgresql://kviz:kviz@localhost:5433/kviz` |

Shemu stvara Flyway pri pokretanju backenda iz
`backend/src/main/resources/db/migration/` (`V1__init_schema.sql`, ...).
Hibernate samo provjerava shemu (`ddl-auto=validate`).

### Pravila za migracije
- Svaka promjena sheme ide u **novu** datoteku `V<n>__opis.sql`.
- Već pushanu migraciju nikad ne mijenjati.
- Nakon `git pull` s novom migracijom samo ponovno pokreni backend.

### Reset lokalne baze (briše sve podatke)
```
docker compose down -v
docker compose up -d db
```

## Tablice
| Tablica | Sadržaj |
|---|---|
| korisnik | korisničko ime, BCrypt hash lozinke, ELO (početno 1000) |
| sesija | prijave; čuva se samo SHA-256 hash tokena |
| kviz, pitanje, opcija | kvizovi (`tocna` se nikad ne šalje klijentu prije predaje) |
| pokusaj, pokusaj_kviz | pokušaj rješavanja i kopija kviza s kojom se igra |
| odgovor_pokusaja, odgovor_opcija | predani odgovori i odabrane opcije |
| rezultat | konačni rezultat (odgovori se čitaju iz pokušaja) |
| dvoboj | izazov linkom, oba igrača igraju istu kopiju kviza |
| turnir, turnir_igrac | turnir za 8 ili 16 igrača, utakmice su dvoboji |

## Prijava
Klijent se registrira ili prijavi i dobije token. Token šalje u zaglavlju
`Authorization: Bearer <token>`. Zaglavlje `X-User-Id` se više ne prihvaća.
Privremeno je uključeno `kvizarena.auth.dozvoli-x-user-id=true`, jer frontend još šalje `X-User-Id`.
Kad frontend prijeđe na token, u `application.properties` treba postaviti `kvizarena.auth.dozvoli-x-user-id=false`.

## API
| Metoda | Putanja | Opis |
|---|---|---|
| POST | /api/auth/register | `{username, password, email?}` → `{token, expiresAt, user}` (201) |
| POST | /api/auth/login | `{username, password}` → `{token, expiresAt, user}` |
| POST | /api/auth/logout | briše sesiju (204) |
| GET | /api/auth/me | `{id, username, elo}` |
| POST | /api/quizzes/{id}/attempts | početak pokušaja → `AttemptResponse` (201) |
| GET | /api/attempts/{id} | stanje pokušaja (pitanja kojima je isteklo vrijeme se preskaču) |
| POST | /api/attempts/{id}/answers | `{questionId, selectedOptionIds}` → `AttemptResponse` |
| GET | /api/attempts/{id}/result | rezultat s točnim odgovorima, tek kad je pokušaj gotov |
| GET | /api/attempts/mine | povijest završenih pokušaja |
| POST | /api/duels | `{quizId, opponent?}` → dvoboj s kodom za link (201) |
| GET | /api/duels/mine | moji dvoboji |
| GET | /api/duels/{code} | stanje dvoboja; bodovi se vide tek na kraju |
| POST | /api/duels/{code}/accept | prihvaćanje izazova |
| POST | /api/duels/{code}/play | početak ili nastavak igre → `AttemptResponse`, dalje preko /api/attempts |
| GET | /api/duels/head-to-head/{username} | međusobni dvoboji i omjer pobjeda |
| GET | /api/leaderboard?limit=50 | ljestvica po ELO-u |
| POST | /api/tournaments | `{name, quizId, size: 8 ili 16, roundHours?}` (201) |
| GET | /api/tournaments | turniri u prijavama ili u tijeku |
| GET | /api/tournaments/{code} | igrači i ždrijeb |
| POST | /api/tournaments/{code}/join | prijava; turnir kreće kad se popuni |
| POST | /api/tournaments/{code}/leave | odjava (organizator time otkazuje turnir) |

Dvoboj ima rok od 72 sata (`kvizarena.dvoboj.rok-sati`). Ako do roka ne odigraju oba
igrača, dvoboj se poništava bez promjene ELO-a. Pobjeđuje igrač s više bodova, a kod
jednakih bodova brži. ELO koristi K = 32. U turniru kod neriješenog ili kad nitko ne
odigra prolazi igrač s manjim brojem iz ždrijeba, a ako je odigrao samo jedan, prolazi on.

## Testovi
`sh mvnw test` (baza mora biti pokrenuta). Testovi koji idu preko API-ja rade u
transakciji koja se na kraju poništi, pa ne ostavljaju podatke u bazi.

## Provjera da radi
- `http://localhost:8080/api/health`
- `psql ... -c "\dt"` i `select * from flyway_schema_history;`
- Frontend: `http://localhost:3000`

## Česti problemi
| Simptom | Rješenje |
|---|---|
| Connection to localhost:5433 refused | `docker compose up -d db` |
| port is already allocated | promijeni lijevi broj u `docker-compose.yml` i u `application.properties` |
| Schema validation failed | entitet ne odgovara tablici, ispravi entitet ili dodaj novu migraciju |
| Flyway checksum mismatch | netko je promijenio staru migraciju, vrati je i dodaj novu |