# Git-хуки и стиль кода

Что проверяется локально до коммита и пуша, как оформлять сообщения коммитов и откуда берутся
правила форматирования. Структурные правила модулей и файлов (пакеты `.domain.model`, `.view`,
`.handler` и т. д.) лежат в `AGENTS.md` и здесь не дублируются.
CI — [release-and-ci.md](release-and-ci.md).

## Установка

```bash
./scripts/install-git-hooks.sh
```

Скрипт проверяет наличие `.githooks/{commit-msg,pre-commit,pre-push,ktlint.sh}`, делает их
исполняемыми и ставит `git config core.hooksPath .githooks`. Хуки лежат в репозитории и работают без
сторонних менеджеров. Повторная установка безопасна.

## Хуки

| Хук          | Что делает                                                                 | Обход                          |
|--------------|----------------------------------------------------------------------------|--------------------------------|
| `commit-msg` | Проверяет заголовок сообщения: формат `[ТЕГ] описание`                     | `git commit --no-verify`       |
| `pre-commit` | `ktlint --format` по staged `*.kt`/`*.kts`, добавляет исправления в индекс | `SKIP_KTLINT=1`, `--no-verify` |
| `pre-push`   | `./gradlew ktlintCheck detekt :app:lintDebug`, печатает число ошибок и предупреждений lint | `SKIP_KTLINT=1`, `SKIP_DETEKT=1`, `--no-verify` |

### commit-msg

Заголовок обязан соответствовать `^\[(BUGFIX|CORE|MOBILE|TV|DOCS|CI|RELEASE|FEATURE|UI|TEST)\] .+`.

Допустимые теги: `BUGFIX`, `CORE`, `MOBILE`, `TV`, `DOCS`, `CI`, `RELEASE`, `FEATURE`, `UI`, `TEST`.
Примеры из сообщения хука: `[CORE] refactor catalog loading`, `[TV] fix focus on details screen`,
`[BUGFIX] handle empty schedule`. Версионный коммит в истории: `[RELEASE] 1.25`.

Без тега разрешены служебные коммиты: `Merge …`, `Revert …`, `fixup! …`, `squash! …`, `amend! …`.
Пустые строки и строки-комментарии в начале сообщения пропускаются, заголовком считается первая
значимая строка.

### pre-commit: ktlint

- Версия ktlint закреплена в `.githooks/ktlint.sh` (`KTLINT_VERSION`) вместе с SHA-256. Jar
  скачивается один раз в `~/.cache/ktlint` и сверяется по контрольной сумме; при несовпадении хук
  падает, а не запускает неизвестный файл.
- Нет `curl`, `java`, утилиты SHA-256 или сети: проверка стиля пропускается (`exit 0`), а не
  блокирует коммит.
- Файлы, где есть только staged-изменения, форматируются (`-F`) и заново добавляются в индекс.
- Файлы, у которых есть ещё и unstaged-изменения, только проверяются и не правятся: автоформат
  втянул бы чужие правки в коммит. Для них нужно поправить руками или застейджить файл целиком.
- Неисправимые нарушения блокируют коммит.

### pre-push: ktlint, detekt и Android Lint

`./gradlew ktlintCheck detekt :app:lintDebug --stacktrace` (можно пропустить отдельные шаги через
`SKIP_KTLINT=1` или `SKIP_DETEKT=1`). После запуска хук читает
`app/build/reports/lint-results-debug.xml` и печатает число `severity="Error"` и
`severity="Warning"`. Ненулевой код возврата Gradle блокирует push.
CI запускает те же `ktlintCheck`, `detekt` и `:app:lintDebug` (`android-build.yml`).

## Gradle-задачи стиля и статического анализа

### ktlint (Gradle)

- Плагин `org.jlleitschuh.gradle.ktlint` подключается через convention-плагин `yummytv.ktlint`
  (`build-logic`) ко всем модулям и в корневом `build.gradle.kts`.
- Версия движка закреплена в `gradle/libs.versions.toml` (`ktlint-engine`) и синхронизирована с
  `KTLINT_VERSION` в `.githooks/ktlint.sh`.
- Правила читаются из корневого `.editorconfig`; каталоги `**/build/**` и `**/generated/**`
  исключены.
- Команды:
  - `./gradlew ktlintCheck` — проверить стиль всех модулей;
  - `./gradlew ktlintFormat` — автоформатировать все модули.

### Detekt

- Плагин `dev.detekt` (Detekt 2.0) настроен централизованно в корневом `build.gradle.kts` с
  поддержкой Gradle Isolated Projects и Configuration Cache.
- Конфигурация правил поверх дефолтного набора (`buildUponDefaultConfig = true`, строгий режим):
  `config/detekt/detekt.yml` (строгие пороги сложности, `ForbiddenImport` для `GlobalScope`,
  `runBlocking`, `android.util.Log`, `java.util.Date`/`SimpleDateFormat`, `org.mockito.*` и
  Material 2, правила `coroutines`/`potential-bugs`/`performance`/`standard-library`/`style`,
  адаптация под Jetpack Compose и KMP без конфликтов с ktlint).
- Существующие нарушения зафиксированы в едином `config/detekt/baseline.xml`; новый и изменённый
  код проверяется строго.
- Команды:
  - `./gradlew detekt` — запустить анализ (HTML- и SARIF-отчёты пишутся в `build/reports/detekt/`);
  - `./gradlew detektBaseline` — перегенерировать `config/detekt/baseline.xml`.

## Правила форматирования

`.editorconfig` в корне:

| Параметр                                                                                          | Значение                                            |
|---------------------------------------------------------------------------------------------------|-----------------------------------------------------|
| кодировка, перевод строки, отступ                                                                 | `utf-8`, `lf`, 4 пробела                            |
| финальная пустая строка, trailing spaces                                                          | вставлять / обрезать (для `*.md` trailing разрешён) |
| `ktlint_code_style`                                                                               | `intellij_idea`                                     |
| `max_line_length`                                                                                 | `120`                                               |
| `ktlint_standard_class-signature`, `ktlint_class_signature_rule_force_multiline_when_parameter_count_greater_or_equal_than` | `enabled`, `2` (классы/data class с 2+ параметрами — каждый параметр с новой строки) |
| `ktlint_function_naming_ignore_when_annotated_with`                                               | `Composable`                                        |
| `ktlint_function_signature_rule_force_multiline_when_parameter_count_greater_or_equal_than`       | `2` (функции с 2+ параметрами — каждый параметр с новой строки) |
| `ktlint_standard_blank-line-between-when-conditions`, `ktlint_standard_property-naming`           | `disabled`                                          |
| `ij_kotlin_allow_trailing_comma`, `ij_kotlin_allow_trailing_comma_on_call_site`                   | `true`                                              |

## Compose stability

`configureComposeCompiler` (`build-logic/.../ConventionPlugins.kt`) добавляет
`config/compose-stability.conf` в `stabilityConfigurationFiles` каждого Compose-модуля, если файл
существует. Комментарий в файле: «Стабильные модели из чистых JVM-domain модулей, где нельзя ставить
@Immutable (без Compose)»; дальше построчно полные имена классов (например,
`su.afk.yummy.tv.domain.account.model.UserStats`).

Отчёты стабильности включаются `-PenableComposeCompilerReports=true`, вывод в
`build/compose_compiler`.
