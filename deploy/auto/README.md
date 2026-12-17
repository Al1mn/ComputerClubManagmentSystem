# Автодеплой на Ubuntu в UTM

После push в `main` [GitHub Actions](../../.github/workflows/verify.yml) запускает проверки
фронтенда, бэкенда и Docker Compose. Задание `publish` выполняется только для push
в `main` после успеха всех трёх проверок. Оно сверяет SHA с текущей вершиной ветки
и продвигает `deploy/production` без принудительной перезаписи. Pull request
не публикуется. Если несколько пушей приходят подряд, устаревшие версии пропускаются.

На Ubuntu системный таймер раз в минуту проверяет `deploy/production` через
исходящее HTTPS-соединение. SSH-ключи, токен Cloudflare и пароли БД в GitHub
не передаются. Пока ВМ выключена, обновление ждёт её следующего запуска.
Зелёный статус GitHub подтверждает допуск к публикации. Фактическая версия на ВМ
записана в `/var/lib/cybercore-deploy/current` после проверки приложения.

## Установка для существующего сервера

Сначала запустите [CyberCore через Cloudflare Tunnel](../CLOUDFLARE.md).
Служба рассчитана на пользователя `gnorw`, каталог `/home/gnorw/cybercore`,
публичный репозиторий Al1mn/ComputerClubManagmentSystem и проект Compose `cybercore`.
Убедитесь, что локальная ветка — main, а отслеживаемые файлы не изменены.

```bash
cd ~/cybercore
sudo bash deploy/auto/install.sh
```

Установка выполняется один раз. При изменении самих файлов службы повторите её
после проверки изменений. Рабочая копия скрипта установлена отдельно в
`/usr/local/libexec/cybercore-update`. Доступ к Docker выдаётся через
SupplementaryGroups только процессу службы. Это привилегированный доступ.
Ограничьте права записи в main и deploy/production, особенно для изменений
Dockerfile, Compose и workflow. Не отправляйте коммиты в deploy/production вручную.

## Диагностика

```bash
systemctl list-timers cybercore-deploy.timer
journalctl -u cybercore-deploy.service -n 40 --no-pager
cat /var/lib/cybercore-deploy/current
cd ~/cybercore
git ls-remote origin refs/heads/deploy/production
sudo docker compose --profile tunnel ps
```

Образы собираются из архива проверенного коммита, пока работают старые
контейнеры. Переключаются только api и web. При перезапуске API возможен
короткий перерыв и потребуется повторный вход. PostgreSQL и cloudflared
остаются запущенными. Изменения их конфигурации применяйте отдельно.
После переключения проверяются `/api/session` и `/bookings` через внутренний Caddy.

Если проверка не прошла, скрипт пытается вернуть образы с тегом previous
и записывает проблемный SHA в файл failed. При этом рабочая копия уже может
содержать новый код. Миграции БД автоматически не откатываются. Делайте
[резервные копии](../README.md#резервная-копия-и-проверка-восстановления)
и вводите изменения схемы, совместимые с предыдущей версией.
Исправление отправьте новым коммитом в main. Для повторной попытки того же
SHA после устранения причины сбоя выполните на ВМ:

```bash
mv /var/lib/cybercore-deploy/failed /var/lib/cybercore-deploy/failed.previous
sudo systemctl start cybercore-deploy.service
```

Приостановка новых обновлений и возобновление:

```bash
sudo systemctl disable --now cybercore-deploy.timer
sudo systemctl enable --now cybercore-deploy.timer
```

Остановка таймера не прерывает уже начатую сборку. Перед ручными работами
дождитесь завершения службы. Контролируйте место на диске через `df -h /`
и `sudo docker system df`. При нехватке места проверьте кеш сборки.
