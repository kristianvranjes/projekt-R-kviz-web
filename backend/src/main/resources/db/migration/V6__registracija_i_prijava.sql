-- prava registracija: korisničko ime i lozinka (BCrypt hash u lozinka_hash)
alter table korisnik add column korisnicko_ime text;
create unique index korisnik_korisnicko_ime_uq on korisnik (lower(korisnicko_ime));

-- prijava: klijent dobije token, a u bazi se čuva samo njegov SHA-256 hash
create table sesija (
  token_hash text primary key,
  korisnik_id uuid not null references korisnik(id) on delete cascade,
  created_at timestamptz not null default now(),
  istjece_at timestamptz not null
);
create index on sesija(korisnik_id);
