# CyberCore

Веб-приложение для компьютерного клуба. В репозитории два независимых проекта.
[Бэкенд](backend) на Spring Boot обрабатывает запросы и хранит данные в PostgreSQL.
[Фронтенд](frontend) на React и Vite показывает карту зала, кабинет игрока и рабочее место администратора.

## Структура

```text
backend/
  pom.xml
  src/main/java/floopy/dev/cybercore/
    CyberCoreApplication.java
    config/       Spring Security, часы клуба, создание администратора
    controller/   HTTP API для входа, бронирований, зала и кошелька
    dto/          данные запросов и ответов
    exception/    ошибки бизнес-правил и обработка исключений API
    model/        сущности JPA и правила изменения их состояния
    repository/   интерфейсы Spring Data JPA и запросы
    scheduler/    проверка истёкших броней и завершение сессий
    service/      бизнес-операции и транзакции
  src/main/resources/db/migration/
  src/test/       тесты API, модели и интеграции с PostgreSQL
frontend/
  index.html
  vite.config.js
  public/         статические файлы
  src/
    api/          HTTP-клиент, сессия, CSRF
    components/   карта, кошелёк, брони, формы и история
    hooks/        обновление данных и таймеров
    pages/        авторизация и кабинет
    styles/       стили по разделам
    utils/        расчёт времени, занятости и стоимости
  test/           тесты на Node.js
```

## Быстрый запуск

Понадобятся JDK 27, PostgreSQL 18 с расширением `btree_gist`, Node.js 24 или 26 и npm.
Maven Wrapper находится в `backend/`. Каждый блок команд запускается из корня репозитория.

Для первой установки запустите PostgreSQL и создайте базы, если они ещё не существуют.
На macOS с Homebrew сервер запускается командой `brew services start postgresql@18`.

```sh
createdb cybercore
createdb cybercore_test
```

**Терминал 1 — API**

```sh
cd backend
./mvnw spring-boot:run
```

**Терминал 2 — интерфейс**

```sh
cd frontend
npm ci
npm run dev
```

Откройте [CyberCore](http://127.0.0.1:5173). Для проверки доступности API служит
[GET /api/session](http://127.0.0.1:8080/api/session). При изменении порта бэкенда
задайте адрес прокси, например `API_TARGET=http://127.0.0.1:8081 npm run dev`.
При обновлении с предыдущей версии данные и аккаунты сохраняются.

### Первый администратор

Если в базе ещё нет администратора, для первого запуска вместо обычной команды
в терминале 1 выполните эти команды в bash или zsh.

```sh
cd backend
export ADMIN_EMAIL=admin@example.org
printf 'Пароль администратора (минимум 8 символов, максимум 72 байта) '
read -rs ADMIN_PASSWORD
export ADMIN_PASSWORD
./mvnw spring-boot:run
```

После остановки сервера выполните `unset ADMIN_EMAIL ADMIN_PASSWORD`.
Для следующих запусков достаточно обычной команды. Обновление переменной не меняет пароль
существующего администратора. Хеши хранятся в BCrypt. Spring Boot не читает `.env.local`
автоматически. Храните секреты на стороне бэкенда.

Откройте [вход сотрудника](http://127.0.0.1:5173/login). В другом профиле браузера
[зарегистрируйте клиента](http://127.0.0.1:5173/register). Клиент создаёт заявку
в кошельке, сотрудник после оплаты подтверждает её в разделе «Касса». После
пополнения выберите компьютер на карте и начните игру.

### Настройки бэкенда

| Переменная | Значение по умолчанию |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/cybercore` |
| `TEST_DB_URL` | `jdbc:postgresql://localhost:5432/cybercore_test` |
| `DB_USER` | Имя пользователя ОС |
| `DB_PASSWORD` | Пустой пароль для локального подключения |
| `SERVER_ADDRESS` | `127.0.0.1` |
| `SERVER_PORT` | `8080` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Пустые, автоматическое создание отключено |

Для подключения с паролем укажите `DB_USER` и `DB_PASSWORD` перед запуском.
Владелец БД должен иметь права для миграций. Если создание расширений ограничено,
попросите администратора БД заранее установить `btree_gist` в обеих базах.

## API

Фронтенд использует относительный путь `/api`. Vite проксирует его на Spring Boot
и при разработке, и при локальном просмотре готовой сборки.
Сессия хранится на сервере, браузер передаёт cookie. Перед POST клиент получает
`csrfToken` через `GET /api/session` и отправляет его в заголовке `X-CSRF-TOKEN`.
После входа и выхода токен запрашивается заново. Для входа используется
`application/x-www-form-urlencoded`, для остальных запросов с телом — JSON.

| Метод и путь | Назначение |
| --- | --- |
| GET `/api/session` | Данные текущего пользователя и CSRF-токен |
| POST `/api/register` | Регистрация клиента по имени, почте и паролю |
| POST `/api/login`, `/api/logout` | Вход по полям `username` и `password`, выход |
| GET `/api/floor` | Карта и интервалы занятости без личных данных игроков |
| GET `/api/dashboard?page=0` | Брони, баланс, платежи и история с учётом роли |
| POST `/api/bookings` | Бронирование или немедленный старт игры |
| POST `/api/bookings/{id}/{action}` | Действия `START`, `CANCEL`, `FINISH` |
| POST `/api/customer/top-ups` | Заявка на пополнение |
| POST `/api/admin/top-ups/{id}` | Решение сотрудника по заявке |
| POST `/api/admin/computers`, `/api/admin/zones/{id}` | Настройка ПК и тарифов |

React обновляет карту каждые пять секунд, данные кабинета каждые десять секунд.
Таймеры синхронизируются с часами сервера.

## Схема PostgreSQL

[Миграции Flyway](backend/src/main/resources/db/migration) создают схему и начальный зал.
Hibernate при запуске проверяет соответствие сущностей схеме.

```mermaid
erDiagram
    ZONE ||--o{ COMPUTER : groups
    COMPUTER ||--o{ BOOKING : receives
    CLUB_USER ||--o{ BOOKING : reserves
    CLUB_USER ||--o{ TOP_UP : requests
    CLUB_USER o|--o{ TOP_UP : reviews
    ZONE {
        bigint id PK
        varchar name UK
        int hourly_rate
    }
    COMPUTER {
        bigint id PK
        varchar code UK
        bigint zone_id FK
        varchar hardware
        boolean maintenance
    }
    CLUB_USER {
        bigint id PK
        varchar email UK
        varchar name
        varchar password_hash
        varchar role
    }
    BOOKING {
        bigint id PK
        bigint customer_id FK
        bigint computer_id FK
        timestamptz starts_at
        timestamptz ends_at
        int hourly_rate
        timestamptz started_at
        timestamptz finished_at
        timestamptz cancelled_at
        int charge
    }
    TOP_UP {
        bigint id PK
        bigint customer_id FK
        int amount
        timestamptz requested_at
        bigint reviewed_by FK
        timestamptz reviewed_at
        boolean approved
    }
```

- Пользователи, зоны, компьютеры, брони и пополнения разделены. Текущий
  тариф относится к зоне. При бронировании фиксируется согласованная ставка,
  чтобы изменение цен не меняло условия уже принятой брони.
- Одна бронь допускает одну игровую сессию. Плановые и фактические интервалы
  хранятся раздельно в одной строке. Сумма списания фиксируется при завершении.
  Остаток вычисляется из подтверждённых пополнений и списаний. Доступная сумма
  дополнительно учитывает резерв открытых броней.
- Внешние ключи, проверки, уникальные индексы и ограничения исключения GiST
  защищают данные. Интервалы вида `[начало, конец)` допускают соседние слоты
  и исключают пересечения по ПК и клиенту. Блокировки строк сериализуют
  операции с общим балансом и повторное подтверждение оплаты.

## Правила клуба

- Первоначально 16 ПК. Standard стоит 600 ₸/ч, VIP 900 ₸/ч, Pro 1 200 ₸/ч.
  Сотрудник может добавить ПК, изменить конфигурацию, зону, статус обслуживания
  или тариф. Для изменения ПК нужно закрыть его активные брони.
- Время клуба соответствует `Asia/Almaty`. Слот от 15 минут до 6 часов
  с шагом 15 минут, максимум на 30 дней вперёд. Вариант «Сейчас» запускает игру
  сразу. Для будущей брони нужно нажать «Начать» в первые 10 минут. При
  неявке или отмене до старта резерв снимается без списания.
- Каждая начатая минута оплачивается, итог округляется вверх до целого тенге.
  Планировщик каждые пять секунд проверяет сроки. После перезапуска он
  завершит просроченные игры по плановому времени окончания.
- Подтверждение на кассе моделирует оплату в клубе. Внешний эквайринг,
  дистанционная блокировка ОС и автоматический сбор характеристик ПК
  в приложение не входят.

## Проверка и сборка

```sh
cd backend
./mvnw clean verify
```

Бэкенд собирается в `backend/target/cybercore-backend-0.0.1-SNAPSHOT.jar`.
Для тестов используйте отдельную базу `cybercore_test` с исходными тарифами.
Тесты проверяют права доступа, регистрацию, расчёт сумм, отмены, автоматическое завершение,
обслуживание и конкурирующие транзакции.

```sh
cd frontend
npm ci
npm run check
npm test
npm run build
npm run preview
```

Просмотр сборки доступен по адресу [127.0.0.1:4173](http://127.0.0.1:4173)
при запущенном API. Для развёртывания разместите `frontend/dist/` на веб-сервере,
перенаправьте `/api/*` на запущенный JAR с сохранением префикса `/api`, а для
клиентских маршрутов `/login` и `/register` отдавайте `index.html`.

[GitHub Actions](.github/workflows/verify.yml) запускает два независимых задания
на push и pull request. Бэкенд проверяется с контейнером PostgreSQL, фронтенд
проходит проверку форматирования, тесты и сборку Vite.
