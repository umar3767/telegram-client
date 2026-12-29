# Unofficial Telegram Z
     
<img src=".agents/branding/telegram-z-icon.png" alt="Telegram Z icon" width="112"/>

Независимый Android-клиент на базе Telegram X и TDLib с оригинальным медно-терракотовым стилем. Не является официальным приложением Telegram.

## Скачать приложение

**[Скачать APK 1822 — 60 МБ](https://github.com/umar3767/telegram-client/releases/download/telegram-z-1822/Unofficial-Telegram-Z-1822.apk)**

[Страница релиза](https://github.com/umar3767/telegram-client/releases/tag/telegram-z-1822) · [Скриншоты](https://github.com/umar3767/telegram-client/releases/download/telegram-z-1822/Telegram-Z-screens.zip) · [Изменения](CHANGELOG.md)

- Android 7.0 и новее, ARM64 / ARMv7.
- Для обновления с подписанных версий 1818–1821 установите APK **поверх** существующего приложения, не удаляя его. Ранние тестовые APK с другой подписью несовместимы. Не удаляйте установленный клиент без резервного сохранения важных локальных данных.
- При первом запуске требуется собственный API ID и API Hash с [my.telegram.org/apps](https://my.telegram.org/apps). Не отправляйте ключи и коды авторизации третьим лицам.
- Локальное приватное пространство не меняет облачное хранение Telegram и не скрывает чаты в других клиентах.

Версия 1822 — проверенный предварительный выпуск. Сборка, 11 регрессионных тестов, инструментальные проверки Android 15, подпись и обновление с 1821 прошли. Плавность 120 Гц, живые уведомления и биометрия на конкретном телефоне требуют проверки владельцем. Firebase не настроен.

**SHA-256 APK:** `bad2613ff08ee8ebdb4f3a7108e098bf7d49c5215292e88402761422ac78a2b8`

## Исходный код и разработка

- `main` — актуальный проверенный код; `design-refinement` — рабочая ветка (подпись разрешена только из неё).
- Точный исходный код APK: [tag telegram-z-1822](https://github.com/umar3767/telegram-client/tree/telegram-z-1822).
- [Настройка среды и сборка](ENVIRONMENT.md) · [Карта проекта](PROJECT_MAP.md) · [Состояние проверок](PROGRESS.md) · [Выпуск обновлений](SIGNING_PHONE.md)
- [Предыдущие версии и архив](docs/HISTORY.md) · [Upstream README](UPSTREAM.md)

```sh
git clone --recurse-submodules https://github.com/umar3767/telegram-client.git
cd telegram-client
bash scripts/setup.sh
./gradlew --max-workers=3 -PorvioCandidate=true :app:assembleLatestUniversalDebug
```

Use the published owner-signed APK for installation; local/CI candidates are not release-signed.

## License

Based on [Telegram X v0.29.1.1817](https://github.com/TGX-Android/Telegram-X/tree/2258d6dbb5c2a163dd017a1607dce3b783292502) and TDLib. GPLv3: [LICENSE](LICENSE). [Third-party notices](docs/THIRDPARTY.md) and upstream source/submodule pins are retained. This is an independent client and is not affiliated with Telegram.

See [Telegram API terms](https://core.telegram.org/api/terms).
