create table korisnik (
  id uuid primary key default gen_random_uuid(),
  email text not null unique,
  lozinka_hash text not null,
  ime text not null,
  created_at timestamptz not null default now()
);

create table kviz (
  id uuid primary key default gen_random_uuid(),
  autor_id uuid not null references korisnik(id) on delete cascade,
  naziv text not null,
  opis text,
  javni boolean not null default false,
  created_at timestamptz not null default now()
);

create table pitanje (
  id uuid primary key default gen_random_uuid(),
  kviz_id uuid not null references kviz(id) on delete cascade,
  tip text not null check (tip in ('jedan', 'vise', 'tocno_netocno')),
  tekst text not null,
  vrijeme_s int not null default 20 check (vrijeme_s > 0),
  redni_broj int not null default 0
);

create table opcija (
  id uuid primary key default gen_random_uuid(),
  pitanje_id uuid not null references pitanje(id) on delete cascade,
  tekst text not null,
  tocna boolean not null default false
);

create index on kviz(autor_id);
create index on pitanje(kviz_id);
create index on opcija(pitanje_id);