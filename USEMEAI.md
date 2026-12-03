# Контекст проекта для ИИ (RavenRock Keyboard)

## Стек и ограничения
- **Язык и компиляция:** Чистая Java (`--release 8`), без AndroidX, Kotlin и сторонних зависимостей.
- **Сборка в Termux:** `aapt2` + `javac --release 8` + `d8` + `zipalign` + `apksigner` (SDK `~/RavenRock/android.jar`, ключ `~/RavenRock/debug.keystore`).
- **Версии в репозитории:**
  - `v1.2_zero_insets` — основная сборка (`minSdk 28`, `targetSdk 28`), активен `onComputeInsets` (Zero-Insets).
  - `v1.2_android6_armv8a` — сборка под Android 6.0+ (`minSdk 23`, `targetSdk 28`).
  - Java-исходники в обеих папках должны оставаться идентичными.

## Архитектура UI и файлов
- `RavenRockView.java`: 4-рядная клавиатура, целиком отрисованная на `Canvas` (`228dp`). Слои раскладок: `RU`, `EN`, `SYM1`, `SYM2` (в `SYM2` добавлены `…`, `@`, `§`).
- `RavenRockIME.java`: сервис ввода, 3-строчный буфер (`bufferView`) и режим «Зеркала» (`isMirrorMode`).
  - В режиме зеркала поддерживается стирание внешнего выделения в целевом приложении (`ic.getSelectedText(0)`) и перенос строки по нижнему Enter при `empty_enter_mode == 2`.
- `SettingsActivity.java`: программный экран настроек (`SharedPreferences` `"ravenrock_prefs"`):
  - `light_theme` (`boolean`, по умолчанию `false`)
  - `empty_enter_mode` (`int`: `0` — действие формы, `1` — перенос по верхнему Enter, `2` — перенос по нижнему Enter)
  - `default_mirror_mode` (`boolean`, по умолчанию `false` — стартовый режим: буфер или зеркало)
  - `auto_mirror` (`boolean`, по умолчанию `true` — авто-зеркало для непустых полей и URL)
