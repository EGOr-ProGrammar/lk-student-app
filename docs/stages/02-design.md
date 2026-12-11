# Проектирование Android

База dev — 0157852. Ветка feat/02-design. Пути Kotlin ниже находятся внутри пакета com.egorroman.studentaccount.

| Файлы | Работа и проверка |
|---|---|
| docs/stages/02-design.md, docs/api-contract.md | План, границы контракта, существующие и будущие маршруты |
| commonMain/data/remote/dto/PilotDtos.kt | Сериализуемые модели всех запросов и ответов, включая модели веб-контракта. Проверить null, имена полей и кодирование |
| commonMain/domain/model, result, repository | Доменные модели, ошибки и интерфейсы источников. Реализации сетевых репозиториев входят в этап 3 |
| commonMain/domain/policy и usecase | Логин, календарь, посещаемость, оценивание, дневник. Проверить авторизацию, даты, дубликаты |
| commonMain/data/remote и androidMain/data | Конфигурация Ktor и Android-хранилища. Проверить контракт на MockEngine |
| commonMain/data/local и androidMain/di | Room DAO и кеш расписания, DataStore, привязки Koin. Проверить транзакции и изоляцию |
| commonMain/design и composeResources | Палитра, локальный Inter, компоненты и Preview. Проверить формы, темы и крупный шрифт |
| commonMain/navigation, App.kt, docs/navigation.md | Nav3, сериализуемые ключи, маршруты ролей, временные экраны, Android Back и адаптивная раскладка |
| androidHostTest и androidDeviceTest | Регрессия контрактов, бизнес-правил, DAO, графа и UI |

Коммитить по завершённым частям. После проверки rebase ветки на актуальный dev и fast-forward dev. Сборка APK, host и device tests должны пройти перед интеграцией.

## Реализация и проверка

- Пилотные DTO сгруппированы в PilotDtos.kt. Доменные модели, интерфейсы, Policy и операции расположены в AcademicModels.kt, Repositories.kt, Policies.kt и AcademicActions.kt.
- ApiClient.kt и ApiRequests.kt задают HTTPS, формат JSON, таймауты, bearer, ошибки и одну ротацию токена для защищённых чтений. Запросы записи автоматически не повторяются.
- StudentDatabase.kt, ScheduleCache.kt и SchedulePreferences.kt задают схему Room, защиту снимков по владельцу и поколению, лимит недель и сохранение режима. AndroidGraph.kt связывает Ktor, Room, DataStore, Keystore и время вуза.
- AppTheme.kt, Controls.kt, AppIconAction.kt и DesignGallery.kt задают палитру, Inter, иконки и варианты компонентов. Route.kt и App.kt содержат сериализуемые переходы и адаптивный каркас.
- Запуск APK и входной макет проверены на Android 16 по ADB и снимку экрана. Навигация преподавателя, управление видимостью пароля, Room, поздний HTTP-ответ после выхода, Koin и Keystore покрыты инструментальными тестами. Полная визуальная матрица ширин и масштаба текста проверяется на рабочих экранах следующего этапа.
- Команда проверки: gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :shared:connectedAndroidTest.
- Экран входа и защищённые Preview используют макеты этапа проектирования. Подключение рабочих HTTP-репозиториев и ViewModel, последовательность Login → GET /me и запуск платформенного графа с URL стенда входят в имплементацию.