# RavenRock Keyboard — Техническая спецификация для AI-агента

## 1. Общая информация и целевая платформа
- **Название приложения:** RavenRock (`com.ravenrock.keyboard`)
- **Назначение:** Минималистичная экранная клавиатура (Android IME) без рамок и подложек клавиш, с изолированным буферным полем ввода (предотвращает перерисовку и сдвиг веб-страниц/чатов в браузере).
- **Целевое устройство:** Samsung Galaxy J4+ (`armv7a`, Android 9 Pie).
- **SDK:** `minSdkVersion = 28`, `targetSdkVersion = 28`.
- **Среда сборки:** Локальная сборка на устройстве в Termux (`aapt2`, `javac --release 8`, `d8`, `zip`, `apksigner`) без Gradle и Android Studio.

## 2. Структура проекта (`source/`)
- `AndroidManifest.xml` — регистрация сервиса `RavenRockIME` (`BIND_INPUT_METHOD`) и экрана настроек `SettingsActivity` (`Theme.DeviceDefault.NoActionBar`).
- `res/xml/method.xml` — метаданные IME, привязка к `SettingsActivity`.
- `res/drawable/ic_launcher.xml` — векторная иконка приложения (тёмный фон `#0D0D0F`, геометрический силуэт скалы и оранжевый акцент `#FF8C00`).
- `res/values/strings.xml` — строковые ресурсы (`app_name`).
- `src/com/ravenrock/keyboard/RavenRockView.java` — кастомный `View` с отрисовкой 4-рядных раскладок на `Canvas`, векторными иконками и обработкой касаний.
- `src/com/ravenrock/keyboard/RavenRockIME.java` — `InputMethodService`, объединяющий верхний бар (`EditText`-буфер + кнопка деплоя) и `RavenRockView`.
- `src/com/ravenrock/keyboard/SettingsActivity.java` — экран выбора темы и системной активации IME.
- `debug.keystore` — ключ подписи APK (пароль `android`, alias `androiddebugkey`) для сохранения совместимости обновлений.

## 3. Дизайн, темы и типографика
- **Темы (`SharedPreferences("ravenrock_prefs", 0)` -> ключ `light_theme`):**
  - **Тёмная (`false`, по умолчанию):** фон клавиатуры и буфера `#000000`, символы `#F2F2F5`, разделитель `#1C1C1E`.
  - **Светлая (`true`):** фон клавиатуры `#F2F3F5`, фон буфера `#FFFFFF`, символы `#111113`, разделитель `#E5E5EA`.
- **Стиль клавиш:** Без подложек и границ. Шрифт `sans-serif` (кегль `0.34f` от высоты ряда). Векторные иконки (`SHIFT`, `BKSP`, `GLOBE`, `ENTER`) рисуются контуром со скруглёнными краями.
- **Отклик на нажатие:** Мгновенное масштабирование нажатого символа до `1.38x` с плавным возвратом за `180 мс` (без радиальных волн и частиц).
- **Настройки (`SettingsActivity`):** Без системной шапки, чёрный фон, оранжевый индикатор `RadioButton` (`#FF8C00`), плоские текстовые кнопки без оболочек цвета Google Blue (`#4285F4`).

## 4. Строгие 4-рядные раскладки (`RavenRockView.java`)
- **Фиксация клавиш:** Позиции `BKSP` (справа в 3-м ряду, ширина `13.5%`), `GLOBE` (в 4-м ряду вместо шестерёнки на всех слоях), пробела и `ENTER` идентичны на всех экранах.
- **Слои (`layer`):**
  - `0` (RU / EN): переключение языка по тапу на `GLOBE` или горизонтальному свайпу по пробелу (`> 14%` ширины). Двойной тап по `SHIFT` (`< 300 мс`) включает `CapsLock`.
  - `1` (`!#1` -> `1/2`): цифры и базовые спецсимволы.
  - `2` (`2/2`): математические и редкие символы.
- **Backspace:** Удержание (`> 350 мс`) запускает автоповтор каждые `65 мс`.

## 5. Логика буферного поля и деплоя (`RavenRockIME.java`)
- Верхнее поле реализовано через `EditText` с `setShowSoftInputOnFocus(false)` и `setCursorVisible(true)`:
  - Не вызывает системную клавиатуру и не триггерит ресайз окна браузера.
  - Поддерживает вертикальный скролл (до 3 видимых строк), установку курсора касанием и системное контекстное меню Android («Вставить», «Выделить всё»).
- **Кнопка со стрелкой справа (`deployBtn`):** Вызывает `ic.commitText(txt, 1)` в активное внешнее поле ввода и очищает буфер.
- **Умный Backspace:**
  - Если буфер не пуст — удаляет выделение или символ слева от курсора внутри буфера.
  - Если буфер пуст — проверяет `ic.getSelectedText(0)` во внешнем приложении: при наличии выделения очищает его (`ic.commitText("", 1)`), иначе вызывает `ic.deleteSurroundingText(1, 0)`.

## 6. Инструкция по пересборке в Termux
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
*(Примечание: при вставке XML в Termux избегать открытых URL в `xmlns:android`, кодируя их через `base64 -d`).*
