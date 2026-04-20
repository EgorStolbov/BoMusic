# BoMusic - Аналог Яндекс Музыки

Музыкальная стриминговая платформа с возможностью создания плейлистов.

## 🎵 Возможности

- **Аутентификация**: Регистрация и вход в аккаунт (с использованием существующей БД)
- **Плейлисты**: Создание, редактирование, удаление плейлистов
- **Треки**: Прослушивание музыки, добавление треков в плейлисты
- **Админ-панель**: Загрузка музыки (для пользователей с ID = 1)

## 🚀 Запуск приложения

### Бэкенд (Spring Boot)

```bash
# Собрать проект
./gradlew build -x test

# Запустить сервер
./gradlew bootRun
```

Сервер будет доступен на `http://localhost:8080`

**Важно**: Убедитесь, что база данных PostgreSQL доступна по адресу `192.168.31.18:5432`

### Фронтенд (Vue.js)

```bash
# Перейти в директорию фронтенда
cd frontend

# Установить зависимости (если ещё не установлены)
npm install

# Запустить dev-сервер
npm run dev
```

Фронтенд будет доступен на `http://localhost:5173`

## 📁 Структура проекта

```
bomusic/
├── src/main/java/com/manul/bomusic/
│   ├── config/               # Конфигурация Security и JWT
│   ├── controller/           # REST контроллеры
│   ├── dto/                  # DTO для запросов/ответов
│   ├── entity/               # JPA сущности
│   ├── exception/            # Глобальный обработчик ошибок
│   ├── repository/           # Репозитории
│   ├── security/             # JWT фильтр и провайдер
│   └── service/              # Сервисы
├── frontend/                 # Vue.js приложение
│   ├── src/
│   │   ├── api.js           # API клиент
│   │   ├── router.js        # Роутинг
│   │   ├── components/      # Vue компоненты
│   │   └── views/           # Vue страницы
│   └── ...
└── ...
```

## 🔐 Безопасность

- JWT токены для аутентификации
- Spring Security для защиты endpoints
- Пароли шифруются с помощью BCrypt
- Администратор определяется по ID = 1

## 🗄️ База данных

Проект использует существующую БД мессенджера `bomes` для аутентификации и создаёт новые таблицы для музыки:

- `users` - пользователи (существующая)
- `playlists` - плейлисты
- `tracks` - музыкальные треки
- `playlist_tracks` - связь плейлистов и треков

## 📡 API Endpoints

### Аутентификация
- `POST /api/auth/register` - Регистрация
- `POST /api/auth/login` - Вход

### Плейлисты
- `GET /api/playlists` - Получить все плейлисты пользователя
- `GET /api/playlists/{id}` - Получить плейлист по ID
- `POST /api/playlists` - Создать плейлист
- `PUT /api/playlists/{id}` - Обновить плейлист
- `DELETE /api/playlists/{id}` - Удалить плейлист
- `POST /api/playlists/{playlistId}/tracks/{trackId}` - Добавить трек
- `DELETE /api/playlists/{playlistId}/tracks/{trackId}` - Удалить трек

### Треки
- `GET /api/tracks/public` - Все доступные треки
- `GET /api/tracks/search?query=...` - Поиск треков
- `GET /api/tracks/{id}` - Получить трек по ID
- `GET /api/tracks/{id}/stream` - Стриминг трека
- `POST /api/tracks/upload` - Загрузить трек (только админ)
- `DELETE /api/tracks/{id}` - Удалить трек (только админ)

## 🛠️ Технологии

**Бэкенд:**
- Spring Boot 4.0.5
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL
- Lombok

**Фронтенд:**
- Vue 3
- Vue Router
- Axios
- Vite
