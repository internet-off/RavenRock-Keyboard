# RavenRock Keyboard (v1.2-api23 — Android 6.0+ / ARMv8-A Edition) — Спецификация для AI-агента

## 1. Назначение и совместимость
- **Название приложения:** RavenRock (`com.ravenrock.keyboard`, `versionCode 3`, `versionName 1.2-api23`).
- **Целевая платформа:** Устройства на **Android 6.0 Marshmallow (API 23)** и выше с 64-битной архитектурой **ARMv8-A (`arm64-v8a`)**, а также полной обратной совместимостью с **ARMv7-A (`armeabi-v7a`)** за счёт отсутствия нативных `.so` библиотек (чистый Java DEX байткод).
- **SDK:** `minSdkVersion = 23`, `targetSdkVersion = 28`.

## 2. Ключевые особенности сборки для Android 6 (API 23)
1. **Байткод DEX (`--min-api 23`):** Компиляция через `d8 --min-api 23` гарантирует совместимость с ранней средой выполнения ART в Android 6.0.
2. **Схема подписи APK (`v1` + `v2`):** В `apksigner` явно активирована классическая подпись JAR (`--v1-signing-enabled true`), обязательная для установщика пакетов в Android 6.0 (где проверка APK Signature Scheme v2 ещё отсутствует).
3. **API-совместимость кода:**
   - `EditText.setShowSoftInputOnFocus(false)` и `Window.setStatusBarColor(...)` доступны начиная с API 21, поэтому нативно работают на API 23 без проверок версии SDK.
   - Векторная иконка `ic_launcher.xml` поддерживается системой Android начиная с API 21.

## 3. Функциональность (на базе v1.2 Zero-Resize Insets)
- **Патч `onComputeInsets` (`RavenRockIME.java`):** Обнуляет `contentTopInsets` и `visibleTopInsets` до полной высоты `DecorView`, предотвращая сжатие окна браузера (`adjustResize`), примагничивание полей ввода ИИ-чатов и лаги перерисовки страниц.
- **Изолированное буферное поле:** Кликабельный многострочный `EditText` с видимым курсором, вертикальным скроллом, поддержкой системного меню вставки и кнопкой деплоя (`ic.commitText`) справа.
- **Умный `Backspace`:** Автоповтор при удержании (`> 350 мс`); при пустом буфере удаляет выделенный текст во внешнем поле через `ic.getSelectedText(0)`.
- **4-рядное полотно (`RavenRockView.java`):** Раскладки `RU`, `EN`, `SYM1`, `SYM2` без подложек клавиш, шрифт `sans-serif`, фиксированная позиция `BKSP` и `GLOBE`, свайп по пробелу, масштабирование нажатого символа `1.38x`.
- **Настройки (`SettingsActivity.java`):** Без системной шапки, чёрный фон `#000000`, оранжевый переключатель темы `#FF8C00` (Тёмная `#000000` / Светлая `#F2F3F5`) и текстовые кнопки `#4285F4`.

## 4. Команда пересборки в Termux
```bash
cd ~/RavenRock
rm -rf build/* && mkdir -p build/gen build/obj build/apk
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/unaligned.apk -I android.jar --manifest AndroidManifest.xml --java build/gen build/res.zip
javac --release 8 -d build/obj -cp android.jar \$(find src build/gen -name "*.java")
d8 --min-api 23 --lib android.jar --output build/apk \$(find build/obj -name "*.class")
cp build/unaligned.apk build/unsigned.apk
cd build/apk && zip -u ../unsigned.apk classes.dex && cd ~/RavenRock
apksigner sign --v1-signing-enabled true --v2-signing-enabled true --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out RavenRock_android6_armv8a.apk build/unsigned.apk
```
*(Примечание: при редактировании XML в Termux не вставлять открытые URL в `xmlns:android`, кодировать через `base64 -d`).*
