-- turnir za 8 ili 16 igrača, svaka utakmica je jedan dvoboj
create table turnir (
  id uuid primary key default gen_random_uuid(),
  kod text not null unique,
  naziv text not null,
  kviz_id uuid references kviz(id) on delete set null,
  naziv_kviza text not null,
  sadrzaj jsonb not null,
  organizator_id uuid not null references korisnik(id) on delete cascade,
  velicina int not null check (velicina in (8, 16)),
  status text not null check (status in ('REGISTRATION', 'RUNNING', 'FINISHED', 'CANCELLED')),
  rok_runde_sati int not null default 48 check (rok_runde_sati > 0),
  pobjednik_id uuid references korisnik(id) on delete set null,
  created_at timestamptz not null default now(),
  started_at timestamptz,
  finished_at timestamptz
);

create table turnir_igrac (
  turnir_id uuid not null references turnir(id) on delete cascade,
  korisnik_id uuid not null references korisnik(id) on delete cascade,
  nositelj int,
  joined_at timestamptz not null default now(),
  primary key (turnir_id, korisnik_id),
  unique (turnir_id, nositelj)
);

alter table dvoboj add column turnir_id uuid references turnir(id) on delete cascade;
alter table dvoboj add column runda int;
alter table dvoboj add column pozicija int;
alter table dvoboj add constraint dvoboj_turnir_mjesto_uq unique (turnir_id, runda, pozicija);
