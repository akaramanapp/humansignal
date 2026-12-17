create sequence public.participant_code_seq
  as integer
  minvalue 1
  maxvalue 99999
  start with 1
  increment by 1
  no cycle;

do $$
declare
  last_code integer;
begin
  select max(substring(code from 2)::integer) into last_code
  from public.participants;
  if last_code is not null then
    perform setval('public.participant_code_seq', last_code, true);
  end if;
end;
$$;

create or replace function public.allocate_participant_code()
returns text
language sql
volatile
security definer
set search_path = public
as $$
  select 'P' || lpad(nextval('public.participant_code_seq')::text, 3, '0');
$$;

grant usage, select on sequence public.participant_code_seq to service_role;
revoke all on sequence public.participant_code_seq from anon, authenticated;
grant execute on function public.allocate_participant_code() to service_role;
revoke execute on function public.allocate_participant_code() from public, anon, authenticated;
