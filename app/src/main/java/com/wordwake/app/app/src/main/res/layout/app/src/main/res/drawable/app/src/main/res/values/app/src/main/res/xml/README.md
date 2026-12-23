# WordWake 2.0 — Android vocabulary widget

WordWake is a native Android Kotlin project. It starts with a curated offline vocabulary deck and can expand it online over time.

## Features

- Home-screen widget showing one English word and its Turkish meaning.
- A new unseen word is selected when the phone screen wakes.
- Every shown word is saved locally with date and time; seen words are not repeated.
- Manual next-word button and an optional screen-wake listener.
- Offline starter deck remains available without internet.
- When internet is available, WordWake discovers candidate words through Datamuse, checks English definitions with Free Dictionary API, and requests Turkish glosses from MyMemory.
- Online words are saved locally, so downloaded words remain available offline.

## Important vocabulary-quality note

The public services used here do not provide a reliable CEFR label for every returned word. Online additions are therefore advanced-vocabulary candidates, not individually certified B2 or C1 entries. The original curated deck is intended for upper-intermediate/advanced study. Online translations may be imperfect and should be checked in context.

## Open and build

1. Install Android Studio.
2. Extract the ZIP and open the `WordWake` folder.
3. Allow Android Studio to install Android SDK Platform 35 and Gradle components if prompted.
4. Connect an Android phone with USB debugging enabled, or create an emulator, then press **Run**.

Project settings: Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17, minimum Android 8.0 (API 26), target Android 15 (API 35).

## Add the widget

1. Install and open WordWake once.
2. Allow notifications for the screen-wake listener.
3. Long-press an empty area of the home screen, open **Widgets**, find **WordWake**, and drag the widget onto the home screen.
4. Keep **Otomatik güncelleme** enabled.

Android requires an ongoing foreground-service notification for the screen-wake listener. Some Android manufacturers may stop background services; if updates stop, allow unrestricted battery use for WordWake in system settings.

## Online sources and limitations

- Datamuse: related-word discovery (`api.datamuse.com`).
- Free Dictionary API: English definitions (`dictionaryapi.dev`).
- MyMemory: English-to-Turkish translation (`mymemory.translated.net`).

These are public services, not guaranteed unlimited services. They can rate-limit, change availability, or return imperfect results. WordWake fetches additions in the background and keeps previously downloaded words locally. It does not need a user API key.

## Build status

This ZIP contains Android Studio source code, not a prebuilt APK. This environment does not have the Android SDK/Gradle build toolchain installed, so the APK has not been compiled or device-tested here.


## WordWake 3.0 – B2/C1 ve telaffuz

- Ana ekranda Tümü, B2 ve C1 filtreleri bulunur. Seçilen seviye, sonraki kelime seçimlerinde ve ekran açılışlarında kullanılır.
- Kelime seviyeleri `WordLevels.kt` dosyasındaki `WordLevels` nesnesinde ayrı B2/C1 kelime kümeleriyle sınıflandırılır.
- İnternetten gelen kelimeler bu listelerde yoksa `Diğer` olarak işaretlenir; B2 veya C1 diye yanlış etiketlenmez.
- `Telaffuzu dinle` düğmesi Android'in İngilizce metin-ses motorunu (TextToSpeech) kullanır. Cihazda İngilizce ses verisi yüklü olmalıdır.
- Seviye seçimi ve geçmiş cihazda saklanır. Her kelime bir kez gösterilir; B2 ve C1 filtreleri ortak tekrar etmeme geçmişini kullanır.

Not: CEFR sınıflandırması çevrimiçi kelime servislerinin sağladığı resmî bir seviye verisi değildir. Uygulama yalnızca yerel listede açıkça sınıflandırılan kelimelere B2/C1 etiketi verir.
