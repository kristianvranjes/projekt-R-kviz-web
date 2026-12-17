-- privremena prijava: korisnik može postojati bez emaila i lozinke
alter table korisnik alter column email drop not null;
alter table korisnik alter column lozinka_hash drop not null;

-- tipovi pitanja kao u Java enumu
alter table pitanje drop constraint pitanje_tip_check;
update pitanje set tip = case tip
  when 'jedan' then 'SINGLE_CHOICE'
  when 'vise' then 'MULTIPLE_CHOICE'
  when 'tocno_netocno' then 'TRUE_FALSE'
  else tip end;
alter table pitanje add constraint pitanje_tip_check
  check (tip in ('SINGLE_CHOICE','MULTIPLE_CHOICE','TRUE_FALSE'));

alter table pitanje add column bodovi int not null default 100 check (bodovi > 0);
alter table opcija add column redni_broj int not null default 0;