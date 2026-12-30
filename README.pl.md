<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/brand/txtly_light.png">
    <img src="assets/brand/txtly_dark.png" width="220" alt="Txtly" />
  </picture>
</p>

<h1 align="center">Txtly</h1>

<p align="center">
  Lekki edytor tekstu i kodu dla Androida — pliki lokalne i foldery, podgląd Markdown z LaTeX, szybkie formatowanie, eksport PDF/HTML i repozytoria GitHub.
</p>

<p align="center">
  Status: <strong>RC</strong> (Release Candidate) · Build <strong>261230005</strong> · Android 8.0+
</p>

<p align="center">
  <a href="README.md">English</a>
</p>

## Pobieranie i instalacja

- **Wydanie:** [Txtly RC-261230005](https://github.com/bartku-eu/txtly/releases/tag/rc-261230005)
- **APK:** [Txtly-RC-261230005.apk](https://github.com/bartku-eu/txtly/releases/download/rc-261230005/Txtly-RC-261230005.apk)
- **Wymagania:** Android 8.0+ (`minSdk 26`), `versionCode 2`, `versionName RC-261230005`
- **SHA-256 (APK):** `5029cf6bcadaa4c9c5aec379d58af74f3c9dc80187fa1dd77f12f1c325f96e0e`

1. Pobierz `Txtly-RC-261230005.apk` ze strony wydania w przeglądarce telefonu.
2. Gdy system zapyta, zezwól przeglądarce na instalowanie nieznanych aplikacji („Instaluj nieznane aplikacje”).
3. Otwórz pobrany plik APK i potwierdź instalację.
4. Przy aktualizacji starszej wersji debug najpierw ją odinstaluj (inny pakiet/podpis).

## Zrzuty ekranu

Zrzuty wygenerowane z rzeczywistego interfejsu Compose przez Robolectric + Roborazzi (411 × 891 dp, xxhdpi, język polski). Sposób generowania: [docs/screenshots/README.md](docs/screenshots/README.md).

| Start — jasny | Start — ciemny |
| :---: | :---: |
| <img src="docs/screenshots/home-light.png" width="250" alt="Ekran startowy Txtly — jasny"> | <img src="docs/screenshots/home-dark.png" width="250" alt="Ekran startowy Txtly — ciemny"> |

| Edytor — jasny | Edytor — ciemny |
| :---: | :---: |
| <img src="docs/screenshots/editor-light.png" width="250" alt="Edytor Txtly — jasny"> | <img src="docs/screenshots/editor-dark.png" width="250" alt="Edytor Txtly — ciemny"> |

| Ustawienia | |
| :---: | :---: |
| <img src="docs/screenshots/settings-light.png" width="250" alt="Ustawienia Txtly"> | Zrzuty nie weryfikują systemowych pasków, klawiatury, TalkBack ani ruchu sieciowego GitHub. |

## Funkcje

- **Pliki i foldery:** otwieranie plików i folderów przez Android Storage Access Framework, „Otwórz w” / „Edytuj” z innych aplikacji, drzewo folderów i pasek boczny, tworzenie, zmiana nazwy, przenoszenie i usuwanie.
- **Edytor:** zapis, „Zapisz jako” (kopia) i pytanie o niezapisane zmiany, opcjonalny dostęp „Wszystkie pliki” do nadpisywania plików z innych aplikacji, wyszukiwanie i zamiana, przewijany lub dwuwierszowy pasek formatowania Markdown.
- **Markdown:** podgląd z kolorowaniem składni, bloki kodu przyjazne diagramom, offline'owe renderowanie LaTeX, eksport do PDF i HTML.
- **GitHub:** publiczne i prywatne repozytoria z Personal Access Tokenem, przeglądanie plików i folderów, ostatnie, ulubione i filtr GitHub.
- **Historia i wygoda:** ostatnie pliki i foldery, ulubione, wyszukiwanie, jasny/ciemny motyw z paletą Material 3, lokalizacja PL/EN.

## Technologia

| Obszar | Szczegóły |
| --- | --- |
| Język | Kotlin 2.4.21, Jetpack Compose (BOM 2026.08.00), Material 3 |
| Android | `minSdk 26` (Android 8.0+), `targetSdk 36`, `compileSdk 37` |
| Build | Gradle 9.7.1 wrapper, Android Gradle Plugin 9.3.1, JDK 21 |
| Testy | JUnit 4, Robolectric 4.18.1, Roborazzi 1.81.0 (screenshot harness) |
| Dane | SharedPreferences, szyfrowany magazyn tokenu GitHub |

## Budowanie i testy

Wskaż SDK Androida przez `ANDROID_HOME` lub niewersjonowany `local.properties` (`sdk.dir=/workspace/android-sdk`).

```bash
export ANDROID_HOME=/workspace/android-sdk
./tools/build-debug.sh
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests com.txtly.app.ScreenScreenshotTest
```

`tools/build-debug.sh` przydziela nowy Build ID i buduje APK debug do `app/build/outputs/apk/debug/app-debug.apk`. `build-state.json` jest źródłem prawdy dla Build ID i fazy. Testy screenshotowe zapisują PNG do `app/build/screenshots/`.

## Ograniczenia

- Wszystkie zaplanowane funkcje są ukończone, ale projekt jest w fazie RC — przed RTM wymaga końcowej stabilizacji i testów, w tym instalacji APK i weryfikacji na prawdziwym telefonie po stronie właściciela. Zrzuty JVM nie zastępują testów na urządzeniu. Dostęp „Wszystkie pliki” jest opcjonalny i wymaga zgody użytkownika.
- Prywatne repozytoria GitHub wymagają tokenu fine-grained z dostępem Contents + Metadata do odczytu albo klasycznego tokenu z zakresem `repo`; token jest przechowywany tylko na urządzeniu w szyfrowaniu opartym o Android Keystore.
- Bardzo duże pliki lub złożony Markdown/LaTeX mogą działać wolniej na słabszych telefonach; dostawcy SAF mogą zachowywać się różnie w zależności od urządzenia.
- Facebook i X w aplikacji są nieaktywnymi placeholderami do czasu powstania prawdziwych profili.

## Dokumentacja

[Project.md](Project.md) · [Release.md](Release.md) · [Structure.md](Structure.md) · [Github.md](Github.md) · [Design.md](Design.md) · [Environment.md](Environment.md) · [docs/screenshots/README.md](docs/screenshots/README.md) · [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)

## Licencja

MIT — zobacz [LICENSE](LICENSE). Biblioteki i czcionki zewnętrzne zachowują własne licencje ([THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)).

© 2026 Bartosz Kuźduba · [github.bartku.eu](https://github.bartku.eu)
