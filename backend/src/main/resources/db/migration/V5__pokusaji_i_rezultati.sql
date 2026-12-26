-- pokušaj rješavanja kviza
-- kviz_id može postati null ako se kviz obriše; pitanja su spremljena u pokusaj_kviz
create table pokusaj (
  id uuid primary key default gen_random_uuid(),
  kviz_id uuid references kviz(id) on delete set null,
  korisnik_id uuid not null references korisnik(id) on delete cascade,
  status text not null default 'IN_PROGRESS'
    check (status in ('IN_PROGRESS', 'COMPLETED', 'EXPIRED')),
  started_at timestamptz not null default now(),
  completed_at timestamptz,
  trenutno_pitanje_od timestamptz,
  trenutno_pitanje int not null default 0 check (trenutno_pitanje >= 0),
  bodovi int not null default 0
);

-- kopija kviza (s točnim odgovorima) u trenutku početka pokušaja,
-- da uređivanje ili brisanje kviza ne pokvari pokušaj koji traje ni povijest
create table pokusaj_kviz (
  pokusaj_id uuid primary key references pokusaj(id) on delete cascade,
  sadrzaj jsonb not null
);

-- predani odgovor na jedno pitanje unutar pokušaja
-- pitanje_id namjerno nema FK: uređivanje kviza zamjenjuje pitanja novima,
-- a povijest pokušaja mora ostati
create table odgovor_pokusaja (
  id uuid primary key default gen_random_uuid(),
  pokusaj_id uuid not null references pokusaj(id) on delete cascade,
  pitanje_id uuid not null,
  redni_broj int not null default 0,
  predan_at timestamptz,
  tocan boolean not null default false,
  isteklo_vrijeme boolean not null default false,
  bodovi int not null default 0,
  unique (pokusaj_id, pitanje_id)
);

-- opcije koje je korisnik odabrao u odgovoru (bez FK, isti razlog kao gore)
create table odgovor_opcija (
  odgovor_id uuid not null references odgovor_pokusaja(id) on delete cascade,
  opcija_id uuid not null,
  redni_broj int not null,
  primary key (odgovor_id, redni_broj)
);

-- konačni rezultat završenog pokušaja; odgovori se čitaju iz odgovor_pokusaja
create table rezultat (
  pokusaj_id uuid primary key references pokusaj(id) on delete cascade,
  kviz_id uuid references kviz(id) on delete set null,
  korisnik_id uuid not null references korisnik(id) on delete cascade,
  ukupno_pitanja int not null,
  tocni int not null,
  netocni int not null,
  neodgovoreni int not null,
  bodovi int not null,
  max_bodovi int not null,
  postotak double precision not null,
  trajanje_s bigint not null,
  completed_at timestamptz not null
);

create index on pokusaj(korisnik_id);
create index on pokusaj(kviz_id);
create index on rezultat(korisnik_id);
create index on rezultat(kviz_id);
