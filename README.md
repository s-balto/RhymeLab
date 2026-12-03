# RhymeLab 0.1 — первый прототип

Нативный Android-проект Kotlin, Android 8.0+, compile SDK 35, JDK 17, Gradle 8.9. Интерфейс построен на Android Views (не Compose), чтобы сократить зависимости первого прототипа. 

## Сборка
Откройте эту папку в Android Studio, установите SDK 35 и JDK 17, выполните Gradle Sync, затем Build > Build APK(s). Если требуется командная строка, установите Gradle 8.9 и выполните `gradle :app:assembleDebug`. APK ожидается в app/build/outputs/apk/debug/app-debug.apk. Gradle wrapper не включён. Сборка Android не проверена: в среде разработки отсутствуют Android SDK и Gradle, доступ к сети отсутствует.

## Что реализовано в исходниках
- Офлайн словари, 135166 английских записей CMUdict (включая альтернативные произношения), 246 русских и 186 украинских демонстрационных записей. Последние составлены вручную и требуют лингвистической проверки. Английская лицензия находится в assets/CMUdict-LICENSE.txt.
- Приближённое фонетическое преобразование RU/UK, CMU ARPAbet для EN, четыре категории, сортировка по эвристическому проценту. Для неизвестных многосложных RU/UK слов требуется знак ударения U+0301. Полный фонетический анализ, межъязыковые и составные рифмы не реализованы. Нет морфологического или частотного ранжирования, фильтра сленга/мата.
- Тёмный интерфейс с переключением RU/UK/EN (отдельные музыкальные термины ещё на английском).
- Один автоматически сохраняемый черновик и отправка текста через системное меню. Это не полноценное резервное копирование.
- Метроном на AudioTrack с синтезом PCM, диапазон 40–240 BPM, акцент, подразделения, Tap Tempo. Работает при переключении экранов внутри приложения. Фоновая работа и точность на устройстве не проверены.

## Проверка ядра
`kotlinc app/src/main/java/com/rhymelab/RhymeEngine.kt tests/EngineTest.kt -include-runtime -d engine-test.jar && java -jar engine-test.jar`
7 проверок успешно пройдены в JVM. Это не тест Android-приложения.

## Следующие этапы
1. Полные лицензированные RU/UK словари, верификация ударений, индексирование, качество ранжирования и расширенные категории/фильтры.
2. Проекты и секции песен, избранное, ритмический анализ, схема рифмовки, локальная резервная копия.
3. Минусовки, запись диктофона и голоса поверх бита, экспорт аудио, стабильный метроном в фоне.
4. Проверка на Android, выпуск APK, подготовка к Google Play. AI отложен согласно утверждённой концепции.

## Version 0.2
Adds weighted phoneme distance, overlapping rich/multisyllabic/near categories, approximate cross-language matching, a small curated phrase list and phrase queries, minimum score and syllable filters. Russian and Ukrainian dictionaries remain small starter datasets; full stress dictionaries, slang filtering, automatic phrase generation and on-device testing are still pending. The cross-language phoneme mapping is approximate. Both JVM test suites pass independently (7 + 9 checks).

### Build from a phone via GitHub Codespaces
Create a GitHub repository, open a Codespace on its main branch, upload the ZIP to the Codespace file explorer, then run in its terminal (replace the ZIP path if necessary):

    unzip -q RhymeLab_v0.2_source.zip -d /tmp/rhymelab-src
    cp -a /tmp/rhymelab-src/RhymeLab/. .
    git add app tests .github README.md build.gradle.kts settings.gradle.kts
    git commit -m 'RhymeLab 0.2'
    git push

Open Actions > Build Android APK > latest run > Artifacts > RhymeLab-0.2-APK. Extract app-debug.apk from the artifact ZIP. The workflow uses Gradle 8.9 and Android SDK 35. It has not been executed in the development environment; successful build is not yet confirmed. Debug APK is for testing, not Play Store distribution. GitHub account and available Codespaces/Actions quota required. Debug signing keys may differ between runs; uninstalling an old build can erase local projects.
