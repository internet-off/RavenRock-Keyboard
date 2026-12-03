# Контекст проекта для ИИ (RavenRock Keyboard)

## Стек и структура
- **Язык и компиляция:** Чистая Java (`--release 8`), без AndroidX, Kotlin и сторонних зависимостей.
- **Исходники:** Единая папка `source/` (`minSdk 23` / Android 6.0+, `targetSdk 28`), универсальный Java-байткод для любых CPU.
- **Сборка в Termux:** `aapt2` + `javac --release 8` + `d8 --min-api 23` + `zipalign` + `apksigner` (SDK `~/RavenRock/android.jar`, ключ `~/RavenRock/debug.keystore`).

## Архитектура UI и файлов
- `RavenRockView.java`: 4-рядная клавиатура, отрисованная на `Canvas` (`228dp`). Слои раскладок: `RU`, `EN`, `SYM1`, `SYM2` (в `SYM2` добавлены `…`, `@`, `§`).
- `RavenRockIME.java`: сервис ввода с Zero-Insets (`onComputeInsets`), 3-строчным буфером (`bufferView`) и режимом «Зеркала» (`isMirrorMode`), поддерживающим удаление внешнего выделения и перенос строки по нижнему Enter (`empty_enter_mode == 2`).
- `SettingsActivity.java`: программный экран настроек (`SharedPreferences` `"ravenrock_prefs"`): `light_theme`, `empty_enter_mode`, `default_mirror_mode`, `auto_mirror`.
