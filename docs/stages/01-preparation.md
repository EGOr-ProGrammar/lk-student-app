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
