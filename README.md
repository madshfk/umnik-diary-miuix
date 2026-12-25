# Умник Дневник

Нативное Android-приложение (Kotlin + Jetpack Compose) для электронного дневника
Запорожской области — [one.umnik-zo.ru](https://one.umnik-zo.ru).

Приложение не открывает сайт внутри WebView (кроме экрана входа): после входа оно
напрямую обращается к серверам дневника и рисует данные нативным интерфейсом.

## Возможности

- **Вход** через `passport.umnik-zo.ru` (логин/пароль или Госуслуги) в WebView.
  Приложение ждёт появления сессионной cookie `X1_SSO`, забирает её и дальше
  работает с API портала.
- **Дневник**: неделя по дням (пн–вс), оценки, тема урока, домашнее задание,
  задание на урок, преподаватель, время урока, пропуски. Навигация по неделям
  и дням, переход к текущей неделе.
- **Оценки**: выбор учебного периода (четверти/триместры), оценки по предметам,
  средний балл, пропуски/болезни.
- **Несколько учеников**: если к аккаунту привязано несколько детей, можно
  переключаться между ними в профиле.
- **Офлайн-кэш**: последние загруженные недели и оценки сохраняются на
  устройстве и показываются, если пропал интернет.
- **Профиль**: ФИО, класс, школа, обновление данных, выход.
- Тёмная тема и Material You (динамические цвета на Android 12+).

## Как это работает

Платформа `one.*` (ООО «Интегрикс», PHP/Yii) отдаёт данные по REST:

| Запрос | Назначение |
| --- | --- |
| `GET /edv/index/participant/` | HTML с `#participant[data-guid]` (один ученик) или `ul#participants a[data-guid]` (несколько) |
| `GET /edv/index/diary/{guid}?date=DD.MM.YYYY` | JSON дневника за неделю + `edu_periods` (учебные периоды) |
| `GET /edv/index/report/marks/{guid}?begin=DD.MM.YYYY&end=DD.MM.YYYY&format=html` | HTML-таблица `#sheet0` с оценками за период |
| `GET /edv/index/diary/{guid}/marks-report?withDates=1` | резервный JSON-источник оценок |

Все запросы к `one.umnik-zo.ru` идут с заголовком `Cookie: X1_SSO=…` (и `PHPSESSID`,
если есть), полученным после входа в WebView.

Авторизация: `https://passport.umnik-zo.ru/?returnTo=https%3A%2F%2Fone.umnik-zo.ru`.

## Сборка

APK собирается в GitHub Actions (`.github/workflows/build.yml`) на JDK 17 и
Gradle 8.11.1. Workflow сам создаёт и коммитит keystore `keystore/release.jks`
при первом запуске (пароль `diarypass123`, alias `diary`), собирает
`app-release.apk` и кладёт его в артефакты, а для тегов `v*` — прикладывает
к GitHub Release.

Локальная сборка (нужны JDK 17 и Android SDK):

```bash
gradle :app:assembleRelease
```

APK: `app/build/outputs/apk/release/app-release.apk`.

## Установка

1. Скачать `umnik-diary.apk` из раздела Releases или из артефактов Actions.
2. Разрешить установку из неизвестных источников и установить.
3. Войти через `passport.umnik-zo.ru` (логин/пароль или Госуслуги).
   После возврата на сайт дневника приложение откроет дневник само.

## Структура

```
app/src/main/java/com/madshfk/diary/
  MainActivity.kt          — точка входа, переключение экранов
  DiaryViewModel.kt        — состояние и загрузка данных
  data/
    Models.kt              — модели (Lesson, DiaryWeek, EduPeriod, SubjectMarks…)
    Parsers.kt             — парсеры HTML/JSON (участники, дневник, оценки)
    DiaryRepository.kt     — HTTP-клиент (OkHttp) и кэш
    SessionStore.kt        — хранение сессии и профиля
  ui/
    LoginScreen.kt         — WebView-вход и перехват X1_SSO
    MainScreen.kt          — нижняя навигация
    DiaryScreen.kt         — экран дневника
    MarksScreen.kt         — экран оценок
    ProfileScreen.kt       — профиль
    Components.kt, Theme.kt
```

## Замечания

- Приложение неофициальное и не связано с оператором портала.
- Сессия хранится в приватных настройках приложения на устройстве;
  резервное копирование отключено (`allowBackup=false`).
- Если регион изменит API или включит дополнительные проверки на сервере,
  возможны сбои — тогда нужно обновить парсеры/запросы.
