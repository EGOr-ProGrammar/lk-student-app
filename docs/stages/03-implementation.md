# Имплементация Android

База dev — 547ae88, рабочая ветка feat/03-implementation. Каталог Kotlin — shared/src/commonMain/kotlin/com/egorroman/studentaccount, если в таблице не указан иной. Сначала реализовать 15 запросов по docs/api-contract.md, затем подключить их по вертикальным срезам.

| Файлы | Срез и проверка |
|---|---|
| data/repository/KtorRepositories.kt, androidHostTest/RepositoryContractTest.kt | Auth, Profile, Academic, Attendance, Grades. Проверить относительные пути, HTTP-методы, query, bearer, тела, статусы и DTO через MockEngine |
| feature/auth/LoginViewModel.kt, LoginScreen.kt, feature/profile/ProfileScreen.kt | Вход, восстановление, повтор загрузки профиля, выход и выбор роли через /me. Проверить полевые ошибки, истечение, повтор отправки и запрет admin |
| feature/schedule/ScheduleViewModel.kt, ScheduleScreen.kt, LessonScreen.kt | День/неделя, календарь, кеш, актуальная карточка и отметка. Проверить переключения диапазона, кеш после ошибки и отмену старых запросов |
| feature/attendance/AttendanceJournalScreen.kt и feature/ResourceViewModel.kt | Журнал из серверного списка, изменение одной отметки, сохранение строки по ID и ошибки |
| feature/grades/GradeScreens.kt и GradeEditorViewModel.kt | Дисциплины, журнал, создание/изменение; привязка к ID, сохранение формы при 422, сверка при неопределённом результате POST |
| feature/diary/DiaryScreens.kt | Семестр, дисциплины и оценки; пустые списки и ошибки доступны через общий компонент загрузки |
| App.kt, androidApp/build.gradle.kts, MainActivity.kt, README.md | Запуск без макетов в runtime, Koin Dashboard и переключение аккаунтов. Настройка HTTPS через Gradle. Локальные фикстуры в тестах и Preview |
| androidHostTest и androidDeviceTest | Тесты состояния, HTTP и Android UI. Сборка APK, JVM-тесты и инструментальные проверки до fast-forward в dev |

Точный URL стенда передаётся при сборке, вход без настройки недоступен. Контрактные проверки подтверждают запросы к незавершённым маршрутам; сквозной прогон со стендом относится к этапу 4.

## Реализация

- KtorRepositories.kt подключает все мобильные методы. RepositoryContractTest.kt проверяет 15 обменов HTTP, включая JSON и отсутствие тела для самостоятельной отметки.
- StudentApplication.kt связывает ролевые экраны и ViewModel с реальным графом Android. MainActivity.kt читает URL из manifest placeholder. Команда с параметром studentApiBaseUrl приведена в README.
- LoginViewModel.kt и LoginScreen.kt обслуживают вход, ответ /me, повтор получения профиля и выход. ScheduleViewModel.kt получает расписание и обновляет кеш. LessonViewModel.kt и AttendanceJournalScreen.kt обслуживают обе роли посещаемости.
- GradeEditorViewModel.kt сохраняет поля формы при ошибке, блокирует дубли и предлагает сверить журнал после неопределённого POST. GradeScreens.kt, DiaryScreens.kt и ProfileScreen.kt получают данные репозиториев и передают ID через Nav3.
- MvpPreviews.kt содержит отдельные примеры экранов. Android MvpFlowTest.kt подставляет HTTP-ответы в тот же UI и проверяет цепочки студента и преподавателя.

Стенд с HTTPS, реальными аккаунтами и всеми маршрутами не задан. Реальный сквозной прогон, полный набор экранных размеров и визуальная проверка матрицы Preview остаются для приёмки.