# Testing

## Upstream baseline

- Android Gradle Plugin 8.10.1, Gradle 8.14.3, compile and target API 35, minimum API 24, NDK 28.2.13676358, and JDK 21.
- The first `assembleStableDebug` attempt reached locale generation. Windows resolved `python` to the Microsoft Store alias. The installed Python 3.14, Windows root certificates, and SDK 35 AAPT2 allowed the build to proceed.
- The first emulator installation exposed a resource-ID mismatch during overlapping builds. A subsequent sequential build launched and handled typing.

## Build and runtime checks

- `assembleStableDebug`, `checkStableDebugDuplicateClasses`, and `assembleStableDebugAndroidTest` passed. The debug APK is under `build/outputs/apk/stable/debug`.
- On the API 37 Pixel 10 Pro emulator, the app started, the IME registered, and Android enabled and selected it. Taps on the real QWERTY layout produced text. Committing `Helo` applied the existing English autocorrection. The toolbar expanded from the typing preview.
- Android Settings search, a separate application, received `wifi` from real keyboard taps. Switching to symbols and tapping the first key produced `wifi1`.
- Rotating Android Settings into landscape preserved the query and left the IME visible.
- Four focused Android instrumentation tests passed. They cover light and dark follow-system palettes, bounds for imported key geometry, the nine Polish long-press letters, and existing keyboard layout geometry.
- The live editor changed the keyboard background using a toolkit slider. Saving wrote a named theme archive. The theme picker showed it after the app process restarted, and duplication wrote a second archive. The Android document picker exported the original archive, whose data contained the saved name and color. The app recognized and reimported the exported ZIP.
- The APK signature verified. The APK lists minimum API 24 and target API 35, contains the four native Android ABIs, and bundles the FUTO, AOSP, and toolkit license assets. The standalone manifest omits the `INTERNET` permission.

## Polish inventory

- The built-in Polish subtype maps to QWERTY and defines all nine Polish diacritics. The APK requires a separate Polish dictionary import. The API 37 emulator accepted the experimental Polish dictionary linked by FUTO, and the language manager reported `wordlist for pl (Imported)`. [FUTO language and dictionary documentation](https://docs.keyboard.futo.tech/settings/languagesmodels)
- The spacebar language chooser listed English and Polish. After switching to Polish, a real long press on `A` entered `Ą`, and typing and committing `Czesc` produced `Część`.
- The bundled swipe decoder and swipe context model are trained on English. Verify Polish swipe and mixed-language next-word prediction separately before claiming support. [FUTO Swipe model notes](https://huggingface.co/futo-org/futo-swipe)

## Open coverage and scope

- Runtime checks used an API 37 emulator. Older Android versions, key entry in split and landscape layouts, keyboard performance, voice transcription, clipboard data, and the FUTO payment transaction still need dedicated verification.
- The integration uses the toolkit palette, action card, and slider. The existing Compose search and many FUTO preference screens still provide the corresponding functionality.
- Whole-keyboard opacity, configurable keypress animations, and a global settings reset remain open. The existing theme editor covers key opacity and the photo editor covers background image opacity.
