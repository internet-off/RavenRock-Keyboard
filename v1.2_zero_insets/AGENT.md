# RavenRock Keyboard (v1.2 — Zero-Resize Insets Edition) — Спецификация для AI-агента

## 1. Отличие от базовой версии (v1.1)
Данная сборка (`v1.2_zero_insets`) решает проблему лагов и принудительной перерисовки генеративных веб-интерфейсов (ИИ-чатов и мессенджеров в браузере) при открытии клавиатуры.

### Механизм работы (`onComputeInsets` в `RavenRockIME.java`)
В `RavenRockIME` переопределён метод `onComputeInsets(Insets outInsets)`:
- `outInsets.contentTopInsets` и `outInsets.visibleTopInsets` принудительно устанавливаются равными полной высоте `DecorView` окна (`getWindow().getWindow().getDecorView().getHeight()`).
- `outInsets.touchableInsets` остаётся в режиме `Insets.TOUCHABLE_INSETS_FRAME`.
- **Эффект:** Система Android сообщает браузеру/приложению, что доступная область контента не уменьшилась (`0 px` перекрытия). Окно браузера не сжимается (`adjustResize` не срабатывает), поле ввода сайта не примагничивается к верхнему краю клавиатуры и не вызывает тяжёлый reflow страницы. Клавиатура с буферным `EditText`-полем отображается плавающим слоем поверх нижней части экрана.

## 2. Целевая платформа и стек сборки
- **Устройство:** Samsung Galaxy J4+ (`armv7a`, Android 9 Pie, API 28).
- **SDK:** `minSdkVersion = 28`, `targetSdkVersion = 28`.
- **Инструменты сборки (Termux):** `aapt2`, `javac --release 8`, `d8`, `zip`, `apksigner`.

## 3. Структура каталога (`source/`)
- `AndroidManifest.xml` — конфигурация `RavenRockIME` (`BIND_INPUT_METHOD`) и `SettingsActivity` (`Theme.DeviceDefault.NoActionBar`).
- `res/xml/method.xml` — привязка настроек IME.
- `res/drawable/ic_launcher.xml` — векторная иконка (фон `#0D0D0F`, геометрическая скала, оранжевый акцент `#FF8C00`).
- `res/values/strings.xml` — имя приложения.
- `src/com/ravenrock/keyboard/RavenRockView.java` — 4-рядное полотно клавиатуры (`RU`, `EN`, `SYM1`, `SYM2`) без рамок клавиш, шрифт `sans-serif`, фиксированная позиция `BKSP` и `GLOBE` на всех слоях, анимация масштаба символа `1.38x`.
- `src/com/ravenrock/keyboard/RavenRockIME.java` — сервис IME с верхним `EditText`-буфером (`setShowSoftInputOnFocus(false)`), кнопкой деплоя (`ic.commitText`), умным `Backspace` (удаление выделения через `ic.getSelectedText(0)`) и патчем `onComputeInsets`.
- `src/com/ravenrock/keyboard/SettingsActivity.java` — экран выбора темы (тёмная `#000000` / светлая `#F2F3F5`) с оранжевым индикатором `#FF8C00` и плоскими ссылками `#4285F4`.
- `debug.keystore` — ключ подписи (пароль `android`, alias `androiddebugkey`).

## 4. Команда пересборки в Termux
```bash
cd ~/RavenRock
rm -rf build/* && mkdir -p build/gen build/obj build/apk
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/unaligned.apk -I android.jar --manifest AndroidManifest.xml --java build/gen build/res.zip
javac --release 8 -d build/obj -cp android.jar \$(find src build/gen -name "*.java")
d8 --min-api 28 --lib android.jar --output build/apk \$(find build/obj -name "*.class")
cp build/unaligned.apk build/unsigned.apk
cd build/apk && zip -u ../unsigned.apk classes.dex && cd ~/RavenRock
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out RavenRock.apk build/unsigned.apk
```
*(Важно: при редактировании XML в Termux не вставлять открытые URL в `xmlns:android`, использовать `base64 -d`).*
