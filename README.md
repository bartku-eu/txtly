<p align="center">
  <img src="Txtly-icon-logo.png" width="128" alt="Txtly" />
</p>

<h1 align="center">Txtly</h1>

<p align="center">
  <strong>PL:</strong> Lekki edytor tekstu i kodu dla Androida — pliki lokalne i foldery, podgląd Markdown z LaTeX, szybkie formatowanie, eksport PDF/HTML i repozytoria GitHub.<br />
  <strong>EN:</strong> A lightweight text and source-code editor for Android — local files and folders, Markdown preview with LaTeX, quick formatting, PDF/HTML export and GitHub repositories.
</p>

<p align="center">
  Status: <strong>RC</strong> (Release Candidate) · Build <strong>261221001</strong> · Android 8.0+
</p>

## Zrzuty ekranu / Screenshots

Zrzuty wygenerowane z rzeczywistego interfejsu Compose przez Robolectric + Roborazzi (411 × 891 dp, xxhdpi, język polski). Sposób generowania: [docs/screenshots/README.md](docs/screenshots/README.md).

| Start — jasny / light | Start — ciemny / dark |
| :---: | :---: |
| <img src="docs/screenshots/home-light.png" width="250" alt="Ekran startowy Txtly — jasny"> | <img src="docs/screenshots/home-dark.png" width="250" alt="Ekran startowy Txtly — ciemny"> |

| Edytor — jasny / light | Edytor — ciemny / dark |
| :---: | :---: |
| <img src="docs/screenshots/editor-light.png" width="250" alt="Edytor Txtly — jasny"> | <img src="docs/screenshots/editor-dark.png" width="250" alt="Edytor Txtly — ciemny"> |

| Ustawienia / Settings | |
| :---: | :---: |
| <img src="docs/screenshots/settings-light.png" width="250" alt="Ustawienia Txtly"> | Zrzuty nie weryfikują systemowych pasków, klawiatury, TalkBack ani ruchu sieciowego GitHub. / Screenshots do not verify system bars, keyboard, TalkBack or live GitHub traffic. |

## Funkcje / Features

### Polski

- **Pliki i foldery:** otwieranie plików i folderów przez Android Storage Access Framework, „Otwórz w” / „Edytuj” z innych aplikacji, drzewo folderów i pasek boczny, tworzenie, zmiana nazwy, przenoszenie i usuwanie.
- **Edytor:** zapis, „Zapisz jako” (kopia) i pytanie o niezapisane zmiany, opcjonalny dostęp „Wszystkie pliki” do nadpisywania plików z innych aplikacji, wyszukiwanie i zamiana, formatowanie (pogrubienie, kursywa, podkreślenie, kolor, rozmiar).
- **Markdown:** podgląd z kolorowaniem składni, bloki kodu przyjazne diagramom, offline'owe renderowanie LaTeX, eksport do PDF i HTML.
- **GitHub:** publiczne i prywatne repozytoria z Personal Access Tokenem, przeglądanie plików i folderów, ostatnie, ulubione i filtr GitHub.
- **Historia i wygoda:** ostatnie pliki i foldery, ulubione, wyszukiwanie, jasny/ciemny motyw z paletą Material 3, lokalizacja PL/EN.

### English

- **Files and folders:** open files and folders through the Android Storage Access Framework, “Open with” / “Edit” from other apps, folder tree and sidebar, create, rename, move and delete.
- **Editor:** save, Save As (copy) and unsaved-changes prompt, optional “All files access” to overwrite files opened from other apps, search and replace, formatting (bold, italic, underline, colour, size), line numbers.
- **Markdown:** syntax-highlighted preview, diagram-friendly code blocks, offline LaTeX rendering, PDF and HTML export.
- **GitHub:** public and private repositories with a Personal Access Token, file/folder browsing, recents, favourites and a GitHub filter.
- **History and comfort:** recent files and folders, favourites, search, light/dark theme with a Material 3 blue palette, PL/EN localization.

## Technologia / Tech stack

| Obszar / Area | Szczegóły / Details |
| --- | --- |
| Język / Language | Kotlin 2.4.21, Jetpack Compose (BOM 2026.08.00), Material 3 |
| Android | `minSdk 26` (Android 8.0+), `targetSdk 36`, `compileSdk 37` |
| Build | Gradle 9.7.1 wrapper, Android Gradle Plugin 9.3.1, JDK 21 |
| Testy / Tests | JUnit 4, Robolectric 4.18.1, Roborazzi 1.81.0 (screenshot harness) |
| Dane / Data | SharedPreferences, szyfrowany magazyn tokenu GitHub / encrypted GitHub token store |

## Budowanie i testy / Build and tests

Wskaż SDK Androida przez `ANDROID_HOME` lub niewersjonowany `local.properties` (`sdk.dir=/workspace/android-sdk`). / Point `ANDROID_HOME` or an untracked `local.properties` at the Android SDK.

```bash
export ANDROID_HOME=/workspace/android-sdk
./tools/build-debug.sh
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests com.txtly.app.ScreenScreenshotTest
```

**PL:** `tools/build-debug.sh` przydziela nowy Build ID i buduje APK debug do `app/build/outputs/apk/debug/app-debug.apk`. `build-state.json` jest źródłem prawdy dla Build ID i fazy. Testy screenshotowe zapisują PNG do `app/build/screenshots/`.

**EN:** `tools/build-debug.sh` allocates a new Build ID and builds the debug APK at `app/build/outputs/apk/debug/app-debug.apk`. `build-state.json` is the source of truth for the Build ID and phase. Screenshot tests write PNG files to `app/build/screenshots/`.

## Ograniczenia / Limitations

- **PL:** Wszystkie zaplanowane funkcje są ukończone, ale projekt jest w fazie RC — przed RTM wymaga końcowej stabilizacji i testów, w tym instalacji APK i weryfikacji na prawdziwym telefonie po stronie właściciela. Zrzuty JVM nie zastępują testów na urządzeniu. Dostęp „Wszystkie pliki” jest opcjonalny i wymaga zgody użytkownika.
- **EN:** All planned features are complete, but the project is in RC — final stabilisation and testing, including APK installation and real-phone verification, remain owner-side before RTM. JVM screenshots do not replace device tests. “All files access” is optional and requires user consent.

## Dokumentacja / Documentation

[Project.md](Project.md) · [Release.md](Release.md) · [Structure.md](Structure.md) · [Github.md](Github.md) · [Design.md](Design.md) · [Environment.md](Environment.md) · [docs/screenshots/README.md](docs/screenshots/README.md) · [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)

## Licencja / License

MIT — zobacz [LICENSE](LICENSE). / MIT — see [LICENSE](LICENSE). Biblioteki i czcionki zewnętrzne zachowują własne licencje / third-party libraries and fonts keep their own licenses ([THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).

© 2026 Bartosz Kuźduba · [github.com/bartku-eu](https://github.com/bartku-eu)
