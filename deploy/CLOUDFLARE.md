# CyberCore в UTM через Cloudflare Tunnel

Браузер открывает `https://club.example.com`. Cloudflare передаёт запрос через
зашифрованный туннель в контейнер `cloudflared`. В Docker этот контейнер обращается
к Caddy по `http://web:80`. Caddy обслуживает React и проксирует `/api/*` в Spring.
PostgreSQL остаётся во внутренней сети. [Дополнение Compose](../compose.tunnel.yaml)
убирает все опубликованные порты. На роутере проброс не нужен.

## 1. Подготовить Ubuntu

Откройте терминал Ubuntu или выполните на Mac `ssh ubuntu`. Все дальнейшие команды
выполняются в Ubuntu от обычного пользователя. Для Ubuntu 26.04 в UTM проверьте время и установите Docker.

```bash
date -u
sudo timedatectl set-ntp true
timedatectl status
sudo apt update
sudo apt install -y docker.io docker-compose-v2 docker-buildx git openssl
sudo systemctl enable --now docker
sudo docker compose version
```

Сверьте дату и время UTC с Mac. Если они расходятся, проверьте доступ к NTP,
перезапустите ВМ и повторите проверку до запуска клуба. Приложению нужны точные
часы для бронирований. Если есть исходящий фильтр, разрешите DNS, HTTPS и
исходящие подключения к Cloudflare на порт 7844 по UDP и TCP.

Для новой машины один раз клонируйте проект, если папки ещё нет.

```bash
git clone https://github.com/Al1mn/ComputerClubManagmentSystem.git ~/cybercore
```

На уже подготовленной ВМ начинайте отсюда.

```bash
cd ~/cybercore
bash deploy/tunnel.sh start
```

Скрипт сам вызывает sudo для Docker при необходимости. Не запускайте сам скрипт
через sudo. При первом запуске он создаёт `.env` с паролями, если его ещё нет,
затем собирает сервисы и проверяет карту и API. До подключения токена внешнего
доступа нет. На новой базе появятся 16 ПК и администратор. Данные с Mac не копируются.
Для просмотра первоначальных данных входа выполните в приватном терминале
`grep '^ADMIN_' .env`. Сохраните их в менеджере паролей. Не пересылайте содержимое
файла, вывод Compose с раскрытыми переменными или скриншоты с секретами.

## 2. Подключить домен

Если домен уже имеет статус Active в Cloudflare, переходите к шагу 3.

1. В [Cloudflare Dashboard](https://dash.cloudflare.com/) выберите **Domains → Onboard a domain**.
   Добавьте корневое имя, например `example.com`, и выберите тариф.
2. Сравните импортированные DNS-записи с действующими. Сохраните A, AAAA,
   CNAME, MX, TXT и другие записи, которые нужны сайту и почте. Если DNSSEC
   включён, отключите его у регистратора до смены NS и дождитесь удаления старой DS.
3. У регистратора замените nameservers на выданные Cloudflare. Дождитесь
   **Active** в Cloudflare и настройте DNSSEC заново, если он использовался.
   [Инструкция по подключению домена](https://developers.cloudflare.com/fundamentals/manage-domains/add-site/).
4. Выберите свободный поддомен первого уровня, например `club`. Запись
   с домашним IP или локальным адресом ВМ создавать не нужно. Если имя уже
   используется, выберите другое, чтобы не нарушить работу существующего сайта.

## 3. Подключить туннель

1. Перейдите в **Networking → Tunnels → Create a tunnel**. Если предложен тип,
   выберите **Cloudflared**. Имя можно задать как `cybercore-utm`.
2. Выберите вариант **Docker**. Скопируйте только длинное значение после
   `--token`. Запускать предложенную команду целиком не требуется.
3. В Ubuntu выполните следующую команду. Вставьте токен в скрытое приглашение
   и нажмите Enter. При запросе sudo сначала введите пароль Ubuntu.

```bash
cd ~/cybercore
bash deploy/tunnel.sh connect
```

4. Дождитесь подключения в панели Cloudflare и нажмите **Continue**.
   Статус исправного туннеля — **Healthy**. [Официальная инструкция](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/get-started/create-remote-tunnel/).

Токен хранится в `.tunnel-token` с правами 600 и передаётся только контейнеру
через [--token-file](https://developers.cloudflare.com/tunnel/reference/run-parameters/).
При утечке замените токен в панели и повторите команду `connect`.

## 4. Опубликовать приложение

Чтобы ограничить доступ преподавателем или командой, перед публикацией создайте
Cloudflare Access для нужного имени с разрешёнными адресами почты. Иначе после
добавления маршрута страница входа и регистрация будут доступны в интернете.

Внутри туннеля выберите **Routes → Add route → Published application**.

| Поле | Что указать |
| --- | --- |
| Subdomain | `club` |
| Domain | Ваш домен из списка |
| Path | Оставить пустым |
| Service type | HTTP |
| URL | `web:80` или `http://web:80`, если поле включает протокол |

Нажмите **Add route**. Проверьте появление DNS-записи для поддомена.
Один маршрут обслуживает интерфейс и API. Адрес `localhost` внутри
контейнера указывает на сам коннектор. Включите редирект HTTP на HTTPS для
этого имени. Если весь домен поддерживает HTTPS, подходит настройка
[SSL/TLS → Edge Certificates → Always Use HTTPS](https://developers.cloudflare.com/ssl/edge-certificates/additional-options/always-use-https/).
Она влияет на все поддомены. Иначе используйте отдельное правило Redirect Rule
для выбранного имени. Не включайте кеширование ответов `/api/*`.

## 5. Проверить и обслуживать

Откройте `https://club.example.com/login` с телефона через мобильный интернет,
подставив своё имя. Проверьте вход и загрузку зала. После сохранения данных
администратора в менеджере паролей очистите значения ADMIN_EMAIL и ADMIN_PASSWORD
в `.env` и повторите `bash deploy/tunnel.sh start`. Хеш пароля останется в базе.
Сохраните строки COMPOSE_FILE, DOMAIN и пароли БД.

```bash
cd ~/cybercore
bash deploy/tunnel.sh status
sudo docker compose --profile tunnel logs --tail=40 cloudflared
sudo docker compose logs --tail=40 web api db
```

- **Нет соединения**. Проверьте часы, интернет в Ubuntu, токен и исходящий порт 7844.
- **502**. Проверьте `http://web:80`, статус контейнеров и доступность API.
- **Вход не сохраняется**. Открывайте адрес через HTTPS, поскольку cookie имеет атрибут Secure.
- **Автодеплой**. [Настройка и проверка systemd](auto/README.md).
- **Ручное обновление при отключённом автодеплое**. Сделайте [резервную копию](README.md#резервная-копия-и-проверка-восстановления),
  выполните `git pull --ff-only` и `bash deploy/tunnel.sh start`.
- **Остановка доступа**. Выполните `bash deploy/tunnel.sh disconnect`. При новом
  запуске через start сохранённый токен снова подключит туннель. Для длительного
  отключения удалите опубликованный маршрут в панели Cloudflare.
- **Доступность**. Mac и виртуальная машина должны работать и иметь выход в интернет.
  После сна проверьте часы и статус туннеля. Автозапуск Docker не включает саму ВМ.
