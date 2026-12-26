# Changelog

Все заметные изменения в YummyTV фиксируются в этом файле.
При повышении `yummytv.versionName` в `gradle.properties` добавьте сверху секцию `## <версия>` — GitHub Actions автоматически возьмёт её содержимое для черновика релиза.

## 2.1.1

### Общее и Android
- Сезонная иконка: целевой `activity-alias` теперь включается до отключения старого (#133)
- Predictive back: учитываются стиль анимации и `swipeEdge` (#132)
- Обновления: добавлены отдельные флаги Varioqub для бета-версий, улучшен выбор более нового релиза и исправлен фоновый префетч бета-APK

### iOS
- Перенесены 19 альтернативных видеоисточников, `Zetflix` (`WKWebView`), `YummyPlayer` (HLS v7 fMP4 прокси), торренты (`TorrServer`), `S3`-зеркало, `Tenrai` и превью эпизодов
- Плеер: OpenSubtitles, внешние субтитры SRT/VTT, AirPlay, Picture-in-Picture, Alloha WebSocket / зеркала, Collaps inline HLS и начальная настройка плеера при первом запуске
- Офлайн-загрузка видео, экспорт и локальное воспроизведение
- Импорт и экспорт списка аниме, локальный перенос авторизации, QR-сканер и резервное копирование в iCloud Keychain
- Полноценный экран обновлений с Markdown-чейнчлогом, realtime WebSocket, диплинки, трейлеры в `WKWebView`, уведомления о новых сериях (`BGAppRefreshTask`), диагностические логи и инспектор хранилища
- Подключены AppMetrica и Varioqub

## 2.1

- Добавлен плеер YummyPlayer
- Добавлен ios таргет BETA (Инструкция по установке на iPhone: https://github.com/Helandy/YummyTV/blob/main/docs/ios-install.md)
- Поправил подстановку чисел в динамических строках https://github.com/Helandy/YummyTV/issues/127
- Продолжение миграции проекта на KMP

## 1.33

- Добавлен новый источник Collaps
- Добавлен новый источник Movy
- Добавлен новый источник Zetflix
- Исправлены другие источники
- Улучшена новогодняя тема @JustForEducate
- Добавлены кастомные эмодзи с yummy @JustForEducate
- Обновлена иконка и банеры @JustForEducate
