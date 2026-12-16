\getenv app_password DB_PASSWORD
CREATE ROLE cybercore LOGIN PASSWORD :'app_password';
ALTER DATABASE cybercore OWNER TO cybercore;
