# Подготовительный этап Android

База — dev на 1a586f3, рабочая ветка codex/01-preparation. Сначала воспроизвести базовую сборку и определить доступные задачи Android host/device tests. 

| Файл | Изменение и проверка |
|---|---|
| docs/stages/01-preparation.md | Зафиксировать этот план первым коммитом docs(plan), затем записать версии, SHA и результаты проверок |
| gradle/libs.versions.toml | Закрепить совместимые Ktor, serialization, coroutines, datetime, Koin annotations, Room 3/KSP/SQLite, DataStore, Navigation 3/adaptive и тестовые зависимости. Сохранить существующий CMP Material 3 |
| build.gradle.kts и shared/build.gradle.kts | Подключить плагины, зависимости по source set и экспорт схем Room. Проверять Android после каждой группы |
| androidApp/src/main/AndroidManifest.xml | Добавить INTERNET и ACCESS_NETWORK_STATE. Проверить merged manifest |
| shared/src/commonTest и shared/src/androidDeviceTest | Проверить JSON через MockEngine, разрешение тестовых объектов Koin, запись и чтение Room 3 и DataStore, state-based Material 3 и NavDisplay |
| README.md и .github/workflows/mobile.yml | Записать требования SDK/JDK и команды. Добавить Android-сборку и тесты |

Коммиты группировать по зависимости и назначению. Перед fast-forward в dev собрать APK, выполнить host и device tests и проверить запуск. Команды iOS относятся к отдельному этапу.

## Результаты Android

JDK 21, Gradle 9.9.3, SDK 37.1. Приложение установлено и запущено на эмуляторе Android 16 (API 36).
Команда приёмки: gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :shared:connectedAndroidTest.
Два host-теста проверяют HTTP JSON и сгенерированный граф Koin. Три инструментальных теста проверяют Room DAO, DataStore и ввод в поле Material 3 внутри NavDisplay.

Для Kotlin 2.5.0 закреплён Koin Compiler Plugin 1.3.0-Beta1. Стабильные версии 1.2.1 и 1.2.4 падали при обработке аннотаций.