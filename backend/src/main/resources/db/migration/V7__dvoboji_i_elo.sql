alter table korisnik add column elo int not null default 1000;

-- dvoboj: izazov linkom (kod), oba igrača igraju istu kopiju kviza (sadrzaj)
create table dvoboj (
  id uuid primary key default gen_random_uuid(),
  kod text not null unique,
  kviz_id uuid references kviz(id) on delete set null,
  naziv_kviza text not null,
  sadrzaj jsonb not null,
  status text not null check (status in ('WAITING', 'OPEN', 'ACCEPTED', 'COMPLETED', 'EXPIRED')),
  izazivac_id uuid references korisnik(id) on delete cascade,
  protivnik_id uuid references korisnik(id) on delete cascade,
  pokusaj_izazivaca uuid unique references pokusaj(id) on delete set null,
  pokusaj_protivnika uuid unique references pokusaj(id) on delete set null,
  rok timestamptz,
  pobjednik_id uuid references korisnik(id) on delete set null,
  nerijeseno boolean not null default false,
  elo_promjena_izazivaca int,
  elo_promjena_protivnika int,
  created_at timestamptz not null default now(),
  accepted_at timestamptz,
  completed_at timestamptz,
  check (izazivac_id is null or protivnik_id is null or izazivac_id <> protivnik_id)
);
create index on dvoboj(izazivac_id);
create index on dvoboj(protivnik_id);
create index on dvoboj(status, rok);
