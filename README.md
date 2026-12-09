# NTM Reader International 1.0

## English

NTM Reader International is an Android ebook reader and text-to-speech player. It can be installed alongside NTM Reader 1.2 under the separate package `com.ntmreader.international`.

- The interface starts in English. Use **Settings → Language** to choose among 44 languages. Serbian has separate Cyrillic and Latin options.
- Book language is detected on import and can be changed from the book menu. It controls sentence segmentation, voice selection, pronunciation dictionaries and the OCR language independently of the interface.
- Glas BG is bundled. Downloadable Piper, Kokoro and Coqui models are managed in **Settings → Downloaded voices**. Android system voices and the bundled eSpeak NG fallback are available where supported. Optional Azure Speech, Google Cloud TTS and ElevenLabs require your own credentials.
- The middle tab displays the selected OPDS catalog. Use the catalog switcher or manage catalogs in Settings. Catalogs and book downloads depend on their providers. See [catalog availability](CATALOGS_STATUS.md).
- For current verification results, see [HANDOFF.txt](HANDOFF.txt). For release instructions and the unsigned bundle path, see [RELEASE.md](RELEASE.md). The AGPL source offer still uses a placeholder repository URL pending the owner's address.

## Български

Интерфейсът стартира на английски. Сменете го от **Settings → Language**. Езикът на книгата се разпознава при импорт и може да се промени от нейното меню. Той определя гласа, речника, разделянето на изреченията и езика за OCR. Средният раздел носи името на избрания OPDS каталог.


Приложението използва отделен пакет `com.ntmreader.international` и може да се инсталира до NTM Reader 1.2. Вграденият „Глас БГ“ работи локално с женски и мъжки глас.

## Инсталиране

Приложението изисква Android 8.0 или по-нова версия. Пакетът е за ARM64 телефони и ARM64/x86-64 емулатори.

От компютър с Android Platform-Tools и включено **USB отстраняване на грешки** на телефона:

```bash
adb devices
adb install -r NTM-Reader-International-1.0.apk
```

Можете и да копирате APK на телефона, да го отворите от файловия мениджър и да разрешите **Инсталиране на неизвестни приложения** за конкретния файлов мениджър, ако Android поиска разрешение.

## Слушане и библиотека

1. В **Библиотека → Добави книги** изберете до 10 файла. Оригиналите остават в телефона, а приложението работи със свои копия.
2. Докоснете книгата, за да отворите плейъра, и натиснете големия бутон за възпроизвеждане. Бутонът **Глас** в долната лента сменя гласа само за тази книга. Отметката **Използвай за всички нови книги** го прави глас по подразбиране.
3. Използвайте плъзгача, прескачането с 10 секунди, предишна/следваща глава или **Глави**. **Текст** показва книгата с осветено изречение. Докоснете изречение, за да слушате оттам, а **Аа** сменя размера на текста. **Скорост** е от 0,75× до 2,0×. **Таймер** спира възпроизвеждането след 5–60 минути. Позицията се пази за всяка книга.
4. **Офлайн звук** от менюто ⋮ в плейъра подготвя аудиото предварително. Размерът на кеша е в **Настройки → Офлайн звук**. Докато слушате, мини плейърът над долната навигация показва книгата и бутон за пауза.

За ръчно ударение с „Глас БГ“ използвайте `+` пред ударената гласна, например `муз+ика`. Маркерите `[жена]` и `[мъж]` сменят гласа в текста. Речникът в **Настройки** приема по една двойка `дума=замяна` на ред.

## Сподели с NTM Reader и Отвори с NTM Reader

Книга, която вече е свалена на телефона, се добавя с едно докосване:

- **Facebook**. Отворете файла от групата в приложението Facebook или в браузъра и го свалете. След това използвайте **Сподели → NTM Reader**. Можете и да отворите сваления файл от известието или от **Файлове** с **Отвори с → NTM Reader**.
- **Chrome**. След сваляне докоснете **Отвори** в известието и изберете NTM Reader. Ако Chrome предложи само **Сподели**, изберете NTM Reader от списъка.
- **Файлове / файлов мениджър**. Задръжте върху файла, след това **Сподели** или **Отвори с → NTM Reader**. Наведнъж могат да се изпратят до 10 файла.

Приложението копира файла в своята библиотека и показва **Добавено: <заглавие>** с бутони **Слушай сега** и **Към библиотеката**. Оригиналът остава непроменен. Форматът се определя по съдържанието на файла, а не по типа, обявен от другото приложение. Затова файлове без разширение или с тип `application/octet-stream` също се разпознават. Уеб страница, записана като `.epub`, се отказва. Максималният размер на файл е 500 MB по подразбиране и се променя от **Настройки**.

Ако споделите само линк, NTM Reader не тегли нищо автоматично. Отворете линка в браузъра, свалете файла и го споделете отново. Изключение са линковете към книга в chitanka.info: за тях приложението предлага **Свали от Читанка**.

NTM Reader не влиза във Facebook и не тегли файлове директно от Facebook. Facebook премахна достъпа на приложенията до файловете в групите през 2024 г. Автоматичното сваляне би изисквало вашия вход и би нарушило условията на Facebook.

## Следена папка за нови книги

От **Настройки → Следени папки → Избери папка** изберете папка. Приложението получава достъп само за четене до нея. Не се изискват общи разрешения за хранилището. Могат да се следят до 3 папки. По желание се проверява и едно ниво подпапки.

**Важно за Android 11 и по-нови:** системата не позволява да се избере самата папка **Download/Изтегляния**. В прозореца за избор отворете **Download**, натиснете **Create new folder / Нова папка**, създайте например **Книги** и изберете нея. Запазвайте книгите там или използвайте **Сподели**. На Android 8–10 може да изберете и самата папка Download.

Папката се проверява при отваряне на приложението и на библиотеката, както и на всеки 6 часа при достатъчно заредена батерия. Нищо не се добавя автоматично. Новите файлове се показват в **Нови файлове в Изтегляния (N)**. Отметнете ги и натиснете **Добави избраните** или **Пропусни**. Пропуснатите файлове не се предлагат отново, освен ако се променят. Недосвалени файлове (`.crdownload`, `.part`, `.tmp`, празни или все още растящи) се пропускат. Известието за нови книги може да се изключи. Ако достъпът бъде отнет или папката изчезне, библиотеката показва съобщение с бутон **Избери папката отново**.

## Читанка и OPDS

В средния раздел изберете каталог и отворете категория или потърсете заглавие, когато каталогът предоставя търсене. **Слушай** добавя книгата в библиотеката. По подразбиране се предпочита EPUB, после FB2 и TXT. Изборът и допълнителните HTTPS OPDS адреси са в **Настройки → Каталози**.

Изтеглянията са по заявка на потребителя. При временно ограничение приложението изчаква преди повторен опит. Ако сайтът поиска потвърждение, отворете проверката, изпълнете я ръчно и натиснете **Продължи след проверката**. Запазените страници и вече изтеглените книги остават достъпни без връзка.

Книгите се предоставят от избрания каталог. Отговорността за спазване на авторските права е на потребителя. [Състояние на каталозите](CATALOGS_STATUS.md)

## Формати и OCR

- TXT с UTF-8 и разпознаване на наследени кодировки, HTML/HTM, DOCX, EPUB, FB2 и FB2.ZIP. TXT.ZIP се поддържа и за книги от OPDS. SFB не е включен.
- PDF с текстов слой се обработва директно. Сканираните PDF и изображенията в CBZ/CBR изискват OCR. DJVU използва скрития текст или OCR за страниците без текст. От **Настройки → Сканирани книги (OCR)** можете да изтеглите данни за езика на книгата и да видите размера преди изтегляне. Разпознаването след това работи локално, със запазване на готовите страници.
- MOBI/AZW3 без DRM се обработват с MuPDF и libmobi. Защитените книги изискват достъпна DRM-free версия. За KFX използвайте разрешена EPUB/PDF версия или законно преобразуване в Calibre на компютър.

## Двигатели и ключове

- **Системен глас (Google)**. В **Настройки → Платени гласове и ключове → Инсталирай данни за системен глас** изберете двигателя на Google, после **Български**. При налични локален и мрежов глас приложението предпочита локалния.
- **Piper – Димитър / Coqui CV**. Изберете глас и потвърдете изтеглянето на модела от диалога за глас.
- **Azure**. Създайте Speech ресурс в Azure Portal. В **Keys and Endpoint** копирайте ключ и код на региона. Въведете ги в **Настройки → Платени гласове и ключове → Azure → Провери връзката**. [Azure Speech](https://learn.microsoft.com/azure/ai-services/speech-service/get-started-text-to-speech)
- **Google Chirp 3 HD**. В Google Cloud създайте проект, активирайте Cloud Text-to-Speech API, настройте фактурирането и създайте API ключ с ограничение до услугата. Въведете ключа в **Настройки → Платени гласове и ключове → Google Chirp 3 HD**. [Google Cloud Text-to-Speech](https://cloud.google.com/text-to-speech/docs/before-you-begin)
- **ElevenLabs**. Създайте API ключ от **Developers → API Keys** с права за гласове, синтез и четене на абонамента. Изберете модел в **Настройки → Платени гласове и ключове → ElevenLabs**. [ElevenLabs](https://elevenlabs.io/docs/api-reference/authentication)
- **Собствен API** (**Настройки → Платени гласове и ключове**). Въведете HTTPS адрес, име и стойност на заглавката за удостоверяване, JSON шаблон с `{text}` и `{voice}` и тип на аудиоотговора. При JSON с Base64 задайте полето за аудиото.

Ключовете се шифроват чрез Tink с Android Keystore. При облачен синтез текстът за откъса се изпраща на избрания доставчик.

## Изграждане и тестове

Нужни са JDK 17 и Android SDK 37.2. Проектът използва Gradle Wrapper.

```bash
./build-local.sh lint testDebugUnitTest assembleDebug assembleDebugAndroidTest
```

JVM тестовете на OPDS работят срещу локален MockWebServer. `IntakeTest` покрива споделянето, разпознаването на формата, ограничението от 10 файла, имената на файловете и логиката на следената папка. На устройство `GlasBgDeviceTest` проверява „Глас БГ“ спрямо референтните данни, а `ShareImportTest` проверява копирането и миграцията на базата. Тестовете на „Глас БГ“ използват вложените ONNX модели и референтните данни в проекта. За Android тестовете използвайте ADB и инструменталния APK. Тестовете с изтегляне на офлайн гласове се включват чрез `-e voices <езици>`, например `-e voices en,bg,es`. За неподписан AAB изпълнете `./build-local.sh bundleRelease`.

### Емулатор на macOS

От корена на проекта стартирайте тестовия AVD с прозорец. Ако същият AVD вече работи, изчакайте текущия тест да приключи и затворете предишната инстанция.

```bash
ANDROID_AVD_HOME="$PWD/.scratch/codex/avd" \
  "$HOME/Library/Android/sdk/emulator/emulator" -avd NTMInternational -no-snapshot
```

Във втори Terminal, от същата папка, инсталирайте APK и отворете приложението.

```bash
adb="$HOME/Library/Android/sdk/platform-tools/adb"
"$adb" devices -l
"$adb" -s emulator-5554 install -r NTM-Reader-International-1.0.apk
"$adb" -s emulator-5554 shell am start -n com.ntmreader.international/.MainActivity
```

За Android тестовете инсталирайте и инструменталния APK. Командата отпечатва текущите тестове и крайния резултат в Terminal. Ако `adb devices -l` показва друг номер, използвайте него вместо `emulator-5554`.

```bash
"$adb" -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$adb" -s emulator-5554 shell am instrument -w -r -e voices en,bg,es,ga \
  com.ntmreader.international.test/androidx.test.runner.AndroidJUnitRunner
```

За текущите тестове на гласовете `adb -s emulator-5554 logcat -s NTMVoiceTest:I` показва езика и идентификатора на всеки синтезиран глас. Тази проверка работи във фонов режим.

## Лицензи и източници

- Шрифтът Literata (Google Fonts, 3.103) е под SIL Open Font License 1.1. Лицензът е в `app/src/main/assets/licenses/Literata-OFL.txt`.

- „Глас БГ“ (BRAIN++, monydochev/bgmtts, 0.3.2) и трите ONNX модела са под MIT. Точният лиценз е в `app/src/main/assets/bgmtts/LICENSE` и в **Настройки → За NTM Reader и поверителност**. Не използвайте синтезираните гласове за представяне за реални хора.
- MuPDF Fitz 1.28.5 е под GNU AGPL 3.0. Изходният код на интеграцията е в този проект. [MuPDF](https://mupdf.com/)
- PDFBox-Android и Tesseract4Android са под Apache 2.0. Моделите tessdata_fast за OCR са под Apache 2.0. [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) · [tessdata_fast](https://github.com/tesseract-ocr/tessdata_fast)
- libmobi 0.12 е под LGPL v3 или по-нова. Модулът е компилиран без поддръжка за криптирани книги. Изходният архив, лицензът и скриптът са в `native/mobi/`. [libmobi](https://github.com/bfabiszewski/libmobi)
- DjVuLibre 3.5.30.1 е под GPL. Оригиналният пакет, лицензът и скриптът за Android са в `native/djvu/`. [DjVuLibre](https://djvu.sourceforge.net/)
- Sherpa-ONNX е под Apache 2.0, eSpeak NG е под GPL v3 или по-нова, а конкретните гласови модели имат собствени условия. [Sherpa-ONNX](https://github.com/k2-fsa/sherpa-onnx) · [Piper „Димитър“](https://huggingface.co/rhasspy/piper-voices/tree/main/bg/bg_BG/dimitar/medium)
- Edge, MMS-TTS и ABAIR са изключени съгласно лицензионните критерии за платеното приложение. Лицензите и източниците са в [LICENSES.md](LICENSES.md) и [docs/VOICES_LICENSES.md](docs/VOICES_LICENSES.md).
