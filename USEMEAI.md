# Контекст проекта для ИИ (RavenRock Keyboard v1.5)
- **Стек:** Чистая Java (`--release 8`), без AndroidX, Kotlin и сторонних библиотек (~25 КБ APK).
- **Совместимость:** `minSdk 23` (Android 6.0+), `targetSdk 28`, единая папка исходников `source/`.
- **Сборка в Termux:** `aapt2` (ресурсы) -> `javac` -> `d8 --min-api 23` (DEX) -> `zipalign` -> `apksigner`.
- **UI (`RavenRockView.java`):** Кастомный `View` с отрисовкой на `Canvas` (высота `228dp`, 4 ряда: `RU`, `EN`, `SYM1`, `SYM2`, двойной клик по `Shift` для `CapsLock`, автоповтор `Backspace`, свайп по пробелу для смены языка).
- **Логика IME (`RavenRockIME.java`):** `InputMethodService` с опциональным режимом Zero-Insets (`disable_zero_insets` отключает переопределение `onComputeInsets`). По умолчанию стартует в режиме «Зеркала» (`defaultMirrorMode = true`). Верхний Enter (`handleTopEnter`): из «Зеркала» захватывает текст и позицию курсора в буфер (`stagedBaseText`), из непустого буфера точечно патчит или вставляет текст, из пустого буфера вызывает `sendDefaultEditorAction(true)` с откатом на `KEYCODE_ENTER`. Нижний Enter (`onEnter`) всегда вставляет `\n`. Поддерживает минималистичный режим (`hide_top_bar`).
- **Настройки (`SettingsActivity.java`):** Программный UI на `SharedPreferences` (`"ravenrock_prefs"`, `MODE_MULTI_PROCESS`): `light_theme`, `auto_mirror`, `hide_top_bar`, `disable_zero_insets`.
