# Контракт мобильного MVP

Префикс /api/v1. Логин и обновление сессии открытые. Остальные маршруты требуют bearer. Идентификаторы — строки UUID, даты — ISO 8601. Даты периода расписания включительны и относятся к часовому поясу вуза.

| Операция | Метод и путь | Успех |
|---|---|---|
| Вход | POST /auth/login | 200 Session |
| Обновление токена | POST /auth/refresh | 200 Session |
| Выход | POST /auth/logout | 204 |
| Профиль и роль | GET /me | 200 Profile |
| Семестры | GET /terms | 200 Term[] |
| Назначения | GET /me/courses?termId=… | 200 Course[] |
| Расписание | GET /me/lessons?from=…&to=… | 200 Lesson[] |
| Отметиться | PUT /lessons/{id}/attendance/me | 200 Attendance |
| Журнал пары | GET /lessons/{id}/attendance | 200 Attendance[] |
| Исправить отметку | PUT /lessons/{id}/attendance/{studentId} | 200 Attendance |
| Список студентов | GET /courses/{id}/students | 200 Ref[] |
| Оценки | GET /courses/{id}/grades | 200 Grade[] |
| Выставить оценку | POST /courses/{id}/grades | 201 Grade |
| Изменить оценку | PUT /courses/{id}/grades/{gradeId} | 200 Grade |
| Дневник | GET /me/diary?termId=… | 200 Diary |

Первые семь операций присутствуют в исходниках локального API. Восемь следующих описаны в PDF пилота. У самостоятельной отметки пустое тело запроса; у исправления JSON status. Роль приходит в Profile после успешного Login. Ошибки содержат code, message и fieldErrors.
