# AGENTS.md — Technical Context & Rules (RavenRock Keyboard)

Правила для ИИ-агентов при работе с кодом проекта.

## Архитектура и сборка
* **Ноль внешних зависимостей:** только чистая Java (`--release 8`) и стандартный `android.jar` (без Gradle, Kotlin, AndroidX).
* **Геометрия клавиш (`RavenRockView.java`):** строго 4 ряда клавиш на `Canvas` без рамок, фиксированные позиции `BKSP` (справа в 3-м ряду) и `GLOBE` (3-я слева в 4-м ряду) на всех слоях (`RU`, `EN`, `SYM1`, `SYM2`).

## Структура веток и сборок
1. **Корень (`/` и `source/`):**
   * `RavenRock.apk` (`--min-api 23`) и `RavenRock_direct_api28.apk` (`--min-api 28`).
   * Прямой режим ввода без верхней полосы буфера (`RavenRockView` печатает напрямую через `InputConnection`).
   * Настройка `direct_enter_newline` в `ravenrock_prefs` (выбор между `\n` и `sendDefaultEditorAction(true)`).
2. **`v1.2_zero_insets/` (`RavenRock_zero_insets.apk`, `--min-api 28`):**
   * Верхний буфер ввода (`EditText`), режим Zero-Insets (`onComputeInsets()` отключает сжатие окна приложения).
   * `savedBufferText`: сохранение текста в памяти IME при сворачивании клавиатуры.
   * `empty_enter_mode` (`0` = стандартно, `1` = перенос строки по верхнему Enter, `2` = перенос строки по нижнему Enter).
   * Режим зеркала скрытых полей (`⇄` / `auto_mirror`): синхронизация с полем под клавиатурой через `ExtractedText` / `getTextBeforeCursor` для копирования и редактирования ссылок.
3. **`v1.2_android6_armv8a/` (`RavenRock_android6_armv8a.apk`, `--min-api 23`):**
   * Полный аналог `v1.2_zero_insets` с обратной совместимостью под Android 6.0+ (API 23) и архитектурами `arm64-v8a` / `armeabi-v7a`.
