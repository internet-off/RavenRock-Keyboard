# AGENTS.md — Technical Context & Rules for AI Agents / Технический контекст и правила для ИИ-агентов

---

## [EN] English Specification

### 1. Project Overview
**RavenRock Keyboard** (`com.ravenrock.keyboard`) is an ultra-lightweight, zero-dependency Android Input Method Editor (IME) written in pure Java using standard Android SDK APIs (`android.jar`). It features a borderless key layout rendered on a custom `Canvas` and an isolated top buffer input field designed to prevent host application layout reflows (specifically targeting browser-based AI chat interfaces and messengers).

### 2. Repository Structure
The repository contains three distinct build targets, each with its own `source/` directory and prebuilt `.apk`:

1. **Root (`/`) — `v1.1` (Baseline, API 28+)**
   - Standard Android IME behavior (`adjustResize` / default window insets).
   - Target/Min SDK: `28` (Android 9, tested on `armv7a` / Samsung ).
2. **`v1.2_zero_insets/` — `v1.2` (Floating Overlay Mode, API 28+)**
   - Overrides `InputMethodService.onComputeInsets()` to report `0 px` content/visible obstruction, preventing host apps/browsers from resizing or snapping input fields to the top edge of the keyboard.
   - Target/Min SDK: `28`.
3. **`v1.2_android6_armv8a/` — `v1.2-api23` (Legacy & 64-bit Universal Build, API 23+)**
   - Identical feature set to `v1.2_zero_insets`, compiled with `--min-api 23` and signed with APK Signature Scheme v1 + v2 for compatibility with Android 6.0+ (`arm64-v8a` and `armeabi-v7a`).
   - Min SDK: `23`, Target SDK: `28`.

### 3. Core Architecture (`source/src/com/ravenrock/keyboard/`)
- **`RavenRockIME.java`** (`extends InputMethodService`):
  - **Isolated Buffer:** Multi-line `EditText` (`setShowSoftInputOnFocus(false)`, `setCursorVisible(true)`) inside the IME window. Typing occurs locally in this buffer without triggering host window redraws.
  - **Deploy Action:** Right-aligned vector arrow button commits buffer contents to the host `InputConnection` via `ic.commitText(txt, 1)` and clears the buffer.
  - **Smart Backspace:** Deletes selection or character before cursor inside the local buffer when non-empty. When buffer is empty, checks `ic.getSelectedText(0)` on the host `InputConnection` and deletes host selection via `ic.commitText("", 1)` if present, otherwise falls back to `ic.deleteSurroundingText(1, 0)`.
  - **Zero-Insets Override (v1.2+):** Sets `outInsets.contentTopInsets` and `outInsets.visibleTopInsets` to `DecorView.getHeight()`, keeping `outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME`.
- **`RavenRockView.java`** (`extends View`):
  - Custom `Canvas` renderer for strict 4-row grids: `RU`, `EN`, `SYM1` (`!#1`), and `SYM2` (`1/2` -> `2/2`).
  - **Layout Invariants:** No key borders or backgrounds. `BKSP` (right side of row 3, `13.5%` width), `GLOBE` (row 4, replaces settings gear on all layers), `SPACE`, and `ENTER` maintain identical bounding boxes across all layers.
  - **Gestures & Feedback:** Pressed glyph scales to `1.38x` with a `180 ms` decay (no particle or ripple effects). Horizontal swipe on `SPACE` (`> 14%` width) or tap on `GLOBE` toggles `RU`/`EN`. Double-tap on `SHIFT` (`< 300 ms`) toggles `CapsLock`. Long-press on `BKSP` (`> 350 ms`) repeats every `65 ms`.
- **`SettingsActivity.java`** (`extends Activity`):
  - No-title-bar configuration screen (`Theme.DeviceDefault.NoActionBar`) backed by `SharedPreferences("ravenrock_prefs", 0)` (`boolean light_theme`).
  - Dark theme: `#000000` background, `#F2F2F5` foreground. Light theme: `#F2F3F5` keyboard / `#FFFFFF` buffer background, `#111113` foreground. Accents: `#FF8C00` (radio tint), `#4285F4` (flat action links).

### 4. CLI Build Pipeline (No Gradle)
Built directly on-device via Termux CLI tools (`aapt2`, `javac`, `d8`, `zip`, `apksigner`) against `android.jar` (API 28) without Gradle or AndroidX:

```bash
rm -rf build/* && mkdir -p build/gen build/obj build/apk
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/unaligned.apk -I android.jar --manifest AndroidManifest.xml --java build/gen build/res.zip
javac --release 8 -d build/obj -cp android.jar \$(find src build/gen -name "*.java")
d8 --min-api 28 --lib android.jar --output build/apk \$(find build/obj -name "*.class") # use --min-api 23 for Android 6 build
cp build/unaligned.apk build/unsigned.apk
cd build/apk && zip -u ../unsigned.apk classes.dex && cd ..
apksigner sign --v1-signing-enabled true --v2-signing-enabled true --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out RavenRock.apk build/unsigned.apk
```

### 5. Rules for AI Agents
1. **Zero External Dependencies:** Do not introduce Gradle, Kotlin, AndroidX, or third-party `.jar`/`.aar` libraries. Keep everything compatible with raw `javac --release 8` and `android.jar`.
2. **Preserve Layout Geometry:** Never alter row counts (must stay 4 rows) or shift `BKSP` / `GLOBE` coordinates between layers.
3. **Preserve Zero-Reflow Behavior:** In `v1.2+` branches, do not remove `onComputeInsets` or replace the top `EditText` buffer with direct `commitText` typing unless explicitly requested.
4. **API 23 Compatibility:** When editing `v1.2_android6_armv8a`, restrict API calls to `minSdkVersion 23` and preserve `d8 --min-api 23` and `--v1-signing-enabled true`.

---

## [RU] Спецификация на русском языке

### 1. Обзор проекта
**RavenRock Keyboard** (`com.ravenrock.keyboard`) — сверхлёгкая экранная клавиатура для Android (IME) без внешних зависимостей, написанная на чистой Java с использованием стандартного Android SDK (`android.jar`). Отличается минималистичным полотном на `Canvas` (без рамок и подложек вокруг клавиш) и изолированным верхним буферным полем ввода, предотвращающим перерисовку (reflow) родительских приложений и браузерных ИИ-чатов.

### 2. Структура репозитория
В репозитории находятся три целевые сборки, каждая со своей папкой исходников `source/` и готовым `.apk`:

1. **Корень (`/`) — `v1.1` (Базовая, API 28+)**
   - Стандартное поведение окна Android IME (`adjustResize` / системные отступы по умолчанию).
   - Target/Min SDK: `28` (Android 9, протестировано на `armv7a` / Samsung ).
2. **`v1.2_zero_insets/` — `v1.2` (Режим плавающего слоя, API 28+)**
   - Переопределяет `InputMethodService.onComputeInsets()`, сообщая системе `0 px` перекрытия контента. Браузеры и мессенджеры не сжимают окно и не примагничивают поля ввода к верхнему краю клавиатуры.
   - Target/Min SDK: `28`.
3. **`v1.2_android6_armv8a/` — `v1.2-api23` (Универсальная сборка для Android 6.0+ и 64-bit, API 23+)**
   - Функционально идентична `v1.2_zero_insets`, скомпилирована с `--min-api 23` и подписана по схемам v1 + v2 для совместимости с Android 6.0+ (`arm64-v8a` и `armeabi-v7a`).
   - Min SDK: `23`, Target SDK: `28`.

### 3. Архитектура кода (`source/src/com/ravenrock/keyboard/`)
- **`RavenRockIME.java`** (`extends InputMethodService`):
  - **Изолированный буфер:** Многострочный `EditText` (`setShowSoftInputOnFocus(false)`, `setCursorVisible(true)`) внутри окна клавиатуры. Набор текста происходит локально без перерисовки окна браузера.
  - **Кнопка деплоя:** Векторная стрелка справа отправляет накопленный текст в целевое поле через `ic.commitText(txt, 1)` и очищает буфер.
  - **Умный Backspace:** При непустом буфере удаляет выделение или символ слева от курсора внутри буфера. При пустом буфере проверяет `ic.getSelectedText(0)` во внешнем приложении и удаляет выделенный фрагмент через `ic.commitText("", 1)`, иначе вызывает `ic.deleteSurroundingText(1, 0)`.
  - **Патч Zero-Insets (v1.2+):** Устанавливает `outInsets.contentTopInsets` и `outInsets.visibleTopInsets` равными `DecorView.getHeight()`, сохраняя `outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_FRAME`.
- **`RavenRockView.java`** (`extends View`):
  - Отрисовка строгих 4-рядных раскладок на `Canvas`: `RU`, `EN`, `SYM1` (`!#1`) и `SYM2` (`1/2` -> `2/2`).
  - **Инварианты раскладки:** Без границ и подложек клавиш. Координаты `BKSP` (справа в 3-м ряду, ширина `13.5%`), `GLOBE` (в 4-м ряду вместо шестерёнки на всех слоях), `SPACE` и `ENTER` неизменны на всех экранах.
  - **Жесты и отклик:** Нажатый символ масштабируется до `1.38x` с плавным возвратом за `180 мс` (без частиц и волн). Горизонтальный свайп по `SPACE` (`> 14%` ширины) или тап по `GLOBE` переключает `RU`/`EN`. Двойной тап по `SHIFT` (`< 300 мс`) включает `CapsLock`. Удержание `BKSP` (`> 350 мс`) запускает повтор каждые `65 мс`.
- **`SettingsActivity.java`** (`extends Activity`):
  - Экран настроек без системного заголовка (`Theme.DeviceDefault.NoActionBar`), хранящий состояние в `SharedPreferences("ravenrock_prefs", 0)` (`boolean light_theme`).
  - Тёмная тема: фон `#000000`, текст `#F2F2F5`. Светлая тема: фон клавиатуры `#F2F3F5` / фон буфера `#FFFFFF`, текст `#111113`. Акценты: `#FF8C00` (индикатор выбора), `#4285F4` (текстовые кнопки без рамок).

### 4. Сборка из командной строки (без Gradle)
Проект собирается без Gradle и AndroidX напрямую на устройстве через CLI-утилиты Termux (`aapt2`, `javac`, `d8`, `zip`, `apksigner`) с использованием `android.jar` (API 28) — см. команды в разделе `[EN] 4. CLI Build Pipeline`.

### 5. Правила для ИИ-агентов при работе с кодом
1. **Ноль внешних зависимостей:** Не добавлять Gradle, Kotlin, AndroidX или сторонние `.jar`/`.aar` библиотеки. Сохранять совместимость с `javac --release 8` и чистым `android.jar`.
2. **Сохранение геометрии:** Не менять количество рядов (строго 4 ряда) и не сдвигать позиции `BKSP` и `GLOBE` между слоями.
3. **Сохранение режима Zero-Reflow:** В ветках `v1.2+` не удалять `onComputeInsets` и не заменять верхний `EditText`-буфер прямым вводом без явного запроса.
4. **Совместимость с API 23:** При изменении `v1.2_android6_armv8a` использовать только методы `minSdkVersion 23` и сохранять флаги `d8 --min-api 23` и `--v1-signing-enabled true`.
