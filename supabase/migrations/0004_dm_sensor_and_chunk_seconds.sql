-- `dm` (DeviceMotion, türetilmiş akış) sensörünü ekler ve chunk_seconds varsayılanını 5→10 saniyeye çıkarır (§3.4).

update app_config
set config = jsonb_set(
    jsonb_set(config, '{chunk_seconds}', '10'::jsonb, true),
    '{sensors,dm}', '{"enabled": true, "rate_hz": 50}'::jsonb, true
)
where id = 1;
