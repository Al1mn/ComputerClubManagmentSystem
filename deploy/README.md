# CyberCore на VPS

Для одного клуба рекомендую один Linux VPS с публичным IP. Стартовая оценка для
небольшого зала — 2 vCPU, 4 ГБ RAM и 35–40 ГБ SSD при сборке на сервере.
Это ориентир для первого запуска. Измерьте потребление под своей нагрузкой.

```text
браузер → club.example.com → Caddy (80, 443)
                            ├── /api/* → Spring Boot → PostgreSQL 18
                            └── остальные пути → файлы React из dist/
```

[Compose](../compose.yaml) поднимает три контейнера. Только `web` публикует порты.
Для сборки используются Dockerfile из [frontend](../frontend/Dockerfile) и
[backend](../backend/Dockerfile). Java и Node.js отдельно на сервере не нужны.
Встроенная в Spring сессия сбрасывается при перезапуске API. Брони, суммы и
время завершения остаются в PostgreSQL. Это конфигурация с одним экземпляром API.

## Домен и сеть

1. Если основной сайт уже работает, используйте отдельный поддомен, например
   `club.example.com`. В DNS создайте A-запись с именем `club` и публичным
   IPv4 сервера. AAAA указывайте только для настроенного IPv6 этого же VPS.
2. Откройте входящие TCP 80 и 443 в панели провайдера и на сервере. Проверьте,
   что эти порты свободны. Оставьте SSH доступным со своего адреса. Публиковать
   порты 5432, 5173 и 8080 не требуется.
3. Установите Git и [Docker Engine с плагином Compose](https://docs.docker.com/engine/install/ubuntu/).
   Для виртуальной машины дома дополнительно нужны доступный извне IP и
   проброс портов на роутере. При CGNAT проще использовать внешний VPS.
4. Выполните `dig +short club.example.com` со своего компьютера и сверьте результат
   с IP сервера. [Caddy](https://caddyserver.com/docs/automatic-https) получает и продлевает
   сертификат для домена при доступности сервера и правильно настроенном DNS.

## Первый запуск на чистом сервере

Выполняйте команды на VPS от пользователя с доступом к Docker. Для существующей
установки используйте раздел обновления ниже, чтобы сохранить её настройки.

```sh
git clone https://github.com/Al1mn/ComputerClubManagmentSystem.git cybercore
cd cybercore
umask 077
cp .env.example .env
chmod 600 .env
nano .env
```

Заполните `.env` в корне репозитория. Для каждого пароля отдельно вызовите
`openssl rand -hex 24` и сохраните значения в менеджере паролей.

| Параметр | Значение |
| --- | --- |
| `DOMAIN` | Реальный домен без протокола, порта и пути |
| `POSTGRES_PASSWORD` | Пароль системной роли PostgreSQL |
| `DB_PASSWORD` | Другой пароль для роли приложения `cybercore` |
| `ADMIN_EMAIL` | Почта первого администратора |
| `ADMIN_PASSWORD` | Уникальный пароль первого администратора |

Файл `.env` исключён из Git. Не переносите локальный `.env.local` на сервер.
Изменение паролей в файле после инициализации PostgreSQL само по себе не
меняет пароли ролей в БД. Сценарий [init.sql](init.sql) выполняется при
создании пустого тома. В этом варианте VPS получает новую базу с исходными
зонами и ПК. Локальные данные не отправляются на сервер.

```sh
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs --tail=60 api web
```

Подставьте свой домен и проверьте ответ после запуска приложения.

```sh
curl -fsS https://club.example.com/api/session
curl -fsSI https://club.example.com/bookings
```

Ожидается JSON с полем `csrfToken` и HTTP 200 для страницы. Войдите по
`https://club.example.com/login`. После успешного входа очистите **оба**
поля `ADMIN_EMAIL` и `ADMIN_PASSWORD` в `.env`, затем выполните
`docker compose up -d --force-recreate api`. Пароль останется в базе в виде хеша.
После перезапуска снова войдите и проверьте загрузку карты. Убедитесь, что
зарегистрированный клиент видит только свои брони. Перед публичным открытием
настройте ограничение частоты запросов к входу и регистрации у провайдера
или на пограничном прокси, мониторинг диска и автоматические резервные копии.

## Резервная копия и проверка восстановления

Выполняйте в корне проекта перед обновлениями и ежедневно по расписанию на VPS.
Храните зашифрованную копию вне сервера. Ограничьте доступ к архивам, они содержат
адреса клиентов и хеши паролей.

```sh
umask 077
mkdir -p "$HOME/cybercore-backups"
dump="$HOME/cybercore-backups/club-$(date +%Y%m%d-%H%M%S).dump"
docker compose exec -T db pg_dump -U cybercore -d cybercore -Fc > "$dump" &&
  docker compose exec -T db pg_restore --list < "$dump" > /dev/null
```

Проверка восстановления в отдельной базе с уникальным именем оставляет рабочую базу нетронутой.

```sh
checkdb="restore_$(date +%s)"
docker compose exec -T db createdb -U postgres -O cybercore "$checkdb" &&
  docker compose exec -T db pg_restore -U cybercore -d "$checkdb" --no-owner --no-acl --exit-on-error < "$dump" &&
  docker compose exec -T db psql -U cybercore -d "$checkdb" -c 'SELECT count(*) FROM computer;' &&
  docker compose exec -T db dropdb -U postgres "$checkdb"
```

## Обновление

После резервного копирования запишите текущую ревизию и соберите новые образы до замены контейнеров.

```sh
git rev-parse HEAD
git pull --ff-only
docker compose build
docker compose up -d
docker compose ps
docker compose logs --tail=60 api web
```

При ошибке проверьте логи и совместимость миграций с предыдущей ревизией.
Откат исходников не отменяет изменения в базе. Для остановки используйте
`docker compose stop`. Не удаляйте тома `pgdata`, `certificates` и `caddy_config`.

[GitHub Actions](../.github/workflows/verify.yml) проверяет сборку и запускает
[тест контейнеров](smoke.sh) с локальным сертификатом. Для сервера с Cloudflare Tunnel доступен [автодеплой](auto/README.md). Ключи SSH и пароли сервера в CI не передаются.
