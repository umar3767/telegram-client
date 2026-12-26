# Постоянная подпись Orvio с Android

Делайте это в своём аккаунте GitHub на доверенном телефоне. Никому не пересылайте ключ, его Base64, пароль, токен или код авторизации. Ключ от прежнего тестового APK GitHub не сохранил. Новый сертификат обеспечит совместимость **последующих** выпусков с этой же подписью и пакетом. Не удаляйте установленное приложение, пока не решите, как сохранить нужные данные.

## 1. Ограничьте доступ к подписи

В браузере откройте [Settings → Environments](https://github.com/umar3767/telegram-client/settings/environments) репозитория. При необходимости включите версию сайта для ПК. Нажмите **New environment**, введите `orvio-signing` и нажмите **Configure environment**. В **Deployment branches and tags** выберите **Selected branches and tags** и добавьте правило типа **Branch** с точным именем `design-refinement`. Ограничьте права записи в эту ветку. Для ручной проверки включите **Required reviewers**, выберите себя и сохраните. Перед выдачей доступа сверяйте коммит и задание подписи. Если включили подтверждение, откройте **Actions → нужный запуск → Review deployments** и разрешите только проверенное задание.

## 2. Создайте ключ в закрытом каталоге

Установите [Termux из F-Droid](https://f-droid.org/packages/com.termux/). В Termux выполните команды по порядку. Не включайте запись экрана.

```sh
pkg update
pkg install openjdk-17 gh
umask 077
mkdir -p "$HOME/orvio"
cd "$HOME/orvio"
keytool -genkeypair -alias orvio -keyalg RSA -keysize 4096 -validity 12000 -storetype PKCS12 -keystore orvio.p12 -dname "CN=Orvio Android"
```

При запросе введите дважды новый уникальный пароль из менеджера паролей, например 32 случайных латинских буквы и цифры. Ввод не отображается. Не указывайте пароль прямо в командной строке. Если уже есть ваш постоянный ключ, повторно его не генерируйте. Для имеющегося ключа нужны те же формат и псевдоним или согласованное изменение конфигурации.

## 3. Сделайте резервную копию

Файл `$HOME/orvio/orvio.p12` зашифрован паролем. Сохраните отдельную защищённую копию в личном зашифрованном хранилище, например через `termux-setup-storage`, затем `cp "$HOME/orvio/orvio.p12" "$HOME/storage/downloads/orvio-backup.p12"` и импорт файла в защищённое хранилище. Проверьте восстановление копии и уберите её из загрузок и корзины. Пароль храните отдельно. Удаление Termux удаляет его закрытый каталог. Секрет GitHub нельзя скачать для восстановления.

## 4. Передайте секреты напрямую в GitHub

```sh
cd "$HOME/orvio"
gh auth login --hostname github.com --git-protocol https --web
```

Авторизуйтесь сами через браузер. Выберите аккаунт владельца. При отсутствии системной связки ключей Termux может хранить токен локально, поэтому после настройки выйдите из CLI. Следующие команды передают файл без вывода содержимого. Для второго секрета введите тот же пароль по скрытому запросу CLI.

```sh
repo=umar3767/telegram-client
base64 -w 0 orvio.p12 | gh secret set ORVIO_KEYSTORE_B64 --repo "$repo" --env orvio-signing
gh secret set ORVIO_STORE_PASSWORD --repo "$repo" --env orvio-signing
```

Отпечаток публичного сертификата сохраняется отдельно. При запросе keytool введите тот же пароль. Сверьте, что keytool завершился успешно.

```sh
keytool -exportcert -alias orvio -keystore orvio.p12 -file orvio.der
test -s orvio.der && sha256sum orvio.der | cut -d ' ' -f 1 | gh variable set ORVIO_CERT_SHA256 --repo "$repo" --env orvio-signing
gh secret list --repo "$repo" --env orvio-signing
gh variable list --repo "$repo" --env orvio-signing
gh auth logout --hostname github.com
```

В окружении должны быть два секрета и одна переменная с 64 шестнадцатеричными символами. Сообщите только о готовности. Ничего из Termux в чат не вставляйте. При ошибке разрешений проверьте владельца и права управления окружением. Не используйте общие секреты репозитория вместо защищённого окружения.
