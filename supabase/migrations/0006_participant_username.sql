-- Katılımcı kullanıcı ID'si (takma ad): küçük harf, en çok 20 karakter.
-- Kod (P001…) oturuma özgüdür; aynı kullanıcı ID'sinin birden fazla kaydı (kodu) olabilir, bu bilinçli bir tercihtir.
-- Kod ve kullanıcı ID'si bir kez yazıldıktan sonra değiştirilemez.

alter table public.participants add column username text;

alter table public.participants
  add constraint participants_username_check
  check (username = lower(username) and char_length(username) between 1 and 20);

create index participants_username_idx on public.participants (username);

create or replace function public.participants_immutable_identity()
returns trigger
language plpgsql
as $$
begin
  if new.code is distinct from old.code then
    raise exception 'participants.code is immutable';
  end if;
  if old.username is not null and new.username is distinct from old.username then
    raise exception 'participants.username is immutable';
  end if;
  return new;
end;
$$;

create trigger participants_immutable_identity
  before update on public.participants
  for each row execute function public.participants_immutable_identity();
