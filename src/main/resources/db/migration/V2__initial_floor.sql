INSERT INTO zone(name,hourly_rate) VALUES ('Standard',600),('VIP',900),('Pro',1200);
INSERT INTO computer(code,zone_id,hardware)
SELECT 'PC-' || lpad(n::text,2,'0'), z.id,
       CASE z.name WHEN 'Standard' THEN 'RTX 4060 · 16 GB · 165 Hz'
                   WHEN 'VIP' THEN 'RTX 4070 · 32 GB · 240 Hz'
                   ELSE 'RTX 4080 · 32 GB · 360 Hz' END
FROM generate_series(1,16) AS n
JOIN zone z ON z.name = CASE WHEN n <= 8 THEN 'Standard' WHEN n <= 12 THEN 'VIP' ELSE 'Pro' END;
