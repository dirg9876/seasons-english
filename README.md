# Kate's Knowledge Box

Персональное приложение Кати для повторения и закрепления пройденного материала на Android 8.0 и новее. Первый урок — Seasons: четыре времени года с переводом, примерами и короткой проверкой слов.

## Установка и обновления

1. На телефоне скачай [seasons-english.apk](https://github.com/dirg9876/seasons-english/releases/latest/download/seasons-english.apk) и открой файл. Если Android спросит, разреши установку для браузера или файлового менеджера.
2. Для следующей версии открой Kate's Knowledge Box и нажми **Updates**. Приложение скачает свежий APK из [GitHub Releases](https://github.com/dirg9876/seasons-english/releases/latest). Подтверди установку в Android. При первом обновлении Android попросит разрешить установку из Kate's Knowledge Box.

## Как изменить приложение с телефона

- **Предложить идею.** [Создай GitHub Issue](https://github.com/dirg9876/seasons-english/issues/new). Опиши желаемый результат. Для сложного изменения можно передать ссылку на задачу помощнику с доступом к репозиторию и попросить подготовить pull request.
- **Изменить пример или перевод.** Войди в GitHub, открой [lesson.json](https://github.com/dirg9876/seasons-english/blob/main/app/src/main/assets/lesson.json) в браузере телефона и нажми значок карандаша. Меняй текст внутри кавычек, оставляя четыре карточки и порядок времён года. Сохрани через **Commit changes** в `main`. Если изменения оформлены pull request, объедини его с `main`.
- **Получить новую версию.** Сохранение изменений в `main` запускает [Publish Android APK](https://github.com/dirg9876/seasons-english/actions/workflows/release.yml). После зелёной отметки открой приложение и нажми **Updates**. Для ручного выпуска на той же странице нажми **Run workflow** и выбери `main`. Если кнопки скрыты в мобильном браузере, включи версию сайта для ПК.

## Сборка

Для локальной сборки нужны JDK 17, Python 3, Android SDK Platform 35 и Build-Tools 35.0.0. Скрипт `build_apk.py` принимает путь к APK-ключу через `--keystore`, а пароль через переменную среды `SEASONS_KEY_PASSWORD`. GitHub Actions хранит ключ и пароль в секретах репозитория `SEASONS_KEYSTORE_B64` и `SEASONS_KEY_PASSWORD`. Для установки новой версии поверх предыдущей сохраняй исходный ключ подписи.
