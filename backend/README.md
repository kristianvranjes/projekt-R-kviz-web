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
korisnik, kviz, pitanje, opcija (`tocna` se nikad ne šalje klijentu), pokusaj, odgovor_pokusaja.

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