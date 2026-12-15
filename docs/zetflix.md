# Zetflix на Android

Источник доступен в общей сборке для телефона и TV при подключённых модулях availability и Zetflix.
Ключ карточки имеет вид `kp:370:0`. Ноль обозначает фильм, для сериала указывается сезон.
У каждой озвучки свой список серий. Подписанные URL не входят в ключ, поэтому обновление потока
не меняет идентификатор видео и локальный прогресс.

Клиент берёт `https://zet-flix.online/serials/` из поля `url` в availability.
При запуске WebView открывает каталог с Referer `https://www.google.com/` и перехватывает
переход на HTTPS-поддомен Zetflix. По Kinopoisk ID и сезону из ключа приложение строит
адрес плеера на этом зеркале и пробует получить плейлист по HTTP.
Если сайт требует JavaScript, временный WebView открывает страницу и получает манифест HLS
или список MP4. Для новой страницы сбрасывается только PHPSESSID хоста Zetflix.
WebView закрывается при получении результата, отмене или тайм-ауте. Видео воспроизводит Media3.

## Проверка

Модульные тесты запускаются через `./gradlew :source:zetflix:data:testDebugUnitTest`.
Для сетевых тестов нужен эмулятор или устройство с актуальным Android System WebView.

```sh
./gradlew :source:zetflix:data:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.zetflixKp=370 \
  -Pandroid.testInstrumentationRunnerArguments.zetflixSeasonKp=749374 \
  -Pandroid.testInstrumentationRunnerArguments.zetflixMal=199 \
  -Pandroid.testInstrumentationRunnerArguments.zetflixFixture=true
```

С флагом zetflixFixture тест использует тестовые ответы статического зеркала из androidTest/assets.
Они получены из индекса фильма через ZetflixAvailabilitySource. Сам видеопоток запрашивается у Zetflix.
Без флага тест читает каждое настроенное зеркало, поэтому его следует запускать после публикации.
Проверка сериала подтверждает список качеств первой серии Wakanim. Проверка фильма подтверждает
наличие аудио- и видеоформатов, движение позиции и воспроизведение после перемотки.
