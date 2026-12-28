# Project.md — Application Specification: Txtly

> Project-specific specification for Txtly. Universal working rules are in
> `AGENTS.md`; release rules in `Release.md`; layout in `Structure.md`;
> GitHub rules in `Github.md`; visual standards in `Design.md`; toolchain
> rules in `Environment.md`; Android profile in `profiles/kotlin-android.md`.

## 1. Application identity

- **Application name:** Txtly
- **Working name / codename:** Txtly
- **Short description:** Lightweight text and source-code editor for Android.
- **One-sentence purpose:** Open, edit and save text files locally or from GitHub, with Markdown preview and PDF/HTML export.
- **Problem being solved:** Android lacks a simple, focused text/markdown editor with folder access, code awareness and GitHub integration.
- **Target users:** the owner and Android users editing text, source files, notes and Markdown on a phone.
- **Owner's intended use:** personal text and code editor, published as a private-then-public BARTKU project.
- **Branding/logo supplied:** `Txtly-icon-logo.png`, `assets/brand/*`, Android launcher/splash resources in `app/src/main/res`.
- **Reference applications/products:** text editors and Markdown viewers for Android; no code or assets copied from third parties without attribution.

## 2. Stack and target platforms

- **Stack:** Kotlin + Jetpack Compose Android
- **Stack profile:** `profiles/kotlin-android.md`

| Target | Selected | Notes |
|---|---|---|
| Windows x64 | [ ] | Not applicable — Android app |
| Android | [x] | `minSdk 26`, `targetSdk 36`, `compileSdk 37` |
| Linux x64 (optional) | [ ] | Build host only |

- **Android package name / applicationId:** `com.txtly.app` (debug suffix `.debug`)
- **Minimum Android version (minSdk):** 26 (Android 8.0)
- **Target Android version (targetSdk):** 36
- **Deployment modes:** debug APK; release APK at RTM after owner approval
- **Owner verification device(s):** Android phone (owner-side)

## 3. Scope and goals

### 3.1 Main goals

1. Edit and save local text files through Android's Storage Access Framework.
2. Provide a comfortable code/Markdown editing experience on a phone.
3. Render Markdown safely offline, including LaTeX and diagram-friendly code blocks.
4. Browse GitHub repositories with a user-supplied Personal Access Token.

### 3.2 Must-have features

1. Open text files and folders via SAF and from other apps (“Open with” / “Edit”).
2. Editor with save, Save As (copy), unsaved-changes prompt, search/replace and formatting bar.
3. Markdown preview with syntax highlighting, code blocks, offline LaTeX, PDF/HTML export.
4. Local recents, favourites and drafts; PL/EN UI; light/dark/system theme.
5. GitHub public/private repository browsing using a PAT stored securely on device.

### 3.3 Should-have features

1. Folder tree and sidebar navigation.
2. Optional “All files access” for overwriting files received from other apps.
3. Line highlighting and image export helpers already present in the editor.

### 3.4 Later / out of scope

- Cloud sync other than GitHub (no proprietary backend).
- Collaborative editing, terminal, plugin system, desktop build.
- iOS build.

### 3.5 Success definition

A user can open a text or Markdown file from local storage or GitHub, edit it, preview and export Markdown, save the result without data loss, and return to recent files later.

## 4. Users and workflows

### Workflow 1 — Edit a local file

- **Name:** Open local file and save changes
- **Starting point:** Home screen or “Open” FAB.
- **User actions:** Pick a file through SAF (or share it via “Open with” / “Edit”), change text, press Save.
- **Application response:** Editor opens, tracks dirty state; Save writes through SAF; unsaved-changes prompt appears when leaving.
- **Success result:** File is saved and appears in recents.
- **Error/empty/exception cases:** Read-only external URI: editor offers Save As / “All files access”; write failure shows a message and keeps the buffer.

### Workflow 2 — Markdown preview and export

- **Name:** Preview and export Markdown
- **Starting point:** Open a `.md` file in the editor.
- **User actions:** Toggle preview, scroll, export to PDF or HTML.
- **Application response:** Preview renders headings, code blocks, diagrams and LaTeX offline; export uses Android's document picker.
- **Success result:** PDF/HTML file is created in the chosen location.
- **Error/empty/exception cases:** Invalid or huge document: renderer handles gracefully; export cancellation leaves no partial file.

### Workflow 3 — Browse GitHub

- **Name:** Open a repository file
- **Starting point:** GitHub icon on Home.
- **User actions:** Enter PAT (optional for public repos), select repository/branch/path, open a text file.
- **Application response:** Token is stored via the encrypted token store; files open in the editor; recents/favourites remember GitHub items.
- **Success result:** File content is editable/exportable locally.
- **Error/empty/exception cases:** Invalid token, network failure or rate limit shows an error; no token is written to logs.

## 5. Functional specification and application logic

### Module: File access (`ui/screens/browser`, `data/repository/FileRepository`)

- **Purpose:** SAF tree browsing, create/rename/move/delete, document read/write.
- **Inputs:** content/tree URIs, user actions.
- **Outputs:** files/folders changed; recent/favourite entries.
- **Rules:** all optional storage permissions are best-effort; do not bypass SAF or write system locations without consent.
- **State/persistence:** recents, favourites and drafts in SharedPreferences.
- **Acceptance criteria:** open/edit/save round-trip works for a local text file; deleting/moving prompts where destructive.

### Module: Editor (`ui/screens/editor`)

- **Purpose:** text/code editing with formatting, search/replace and Markdown preview.
- **Inputs:** file URI or new empty document.
- **Outputs:** saved text, PDF/HTML exports, draft.
- **Rules:** preserve encoding as supported; never silently discard unsaved changes.
- **Acceptance criteria:** typing, formatting, search/replace and save work; preview matches editor content.

### Module: GitHub (`data/github`, `ui/screens/github`)

- **Purpose:** browse public/private repositories via REST API using a PAT.
- **Rules:** token stored through `SecureTokenStore`; never logged; rate-limit/errors surfaced to user.
- **Acceptance criteria:** public repo can be browsed without PAT; private repo works after valid PAT; logout/clearing token removes access.

### Module: Settings and theme

- **Purpose:** font size, theme mode, language, editor toolbar mode, diagrams and LaTeX toggles.
- **Persistence:** SharedPreferences; theme applied through `ThemeManager`/`AppearanceManager`.
- **Acceptance criteria:** changes persist across restart; PL/EN switch changes the UI.

### 5.1 Global application behaviour

- Startup restores theme/language and opens Home; external “Open with” intents open the editor.
- Back navigation follows the in-app back stack; opening another app/returning keeps state where Android allows.
- No background network work; GitHub calls occur only on user action.
- Offline behaviour: local editing and Markdown preview work fully offline.

## 6. UI and visual specification

### 6.1 Overall direction

- Light/dark Material 3 palette with a blue primary accent; compact, phone-first editing layout.
- System bars are edge-to-edge; the top bar uses an app icon/back arrow, title and contextual actions.
- Home uses filter chips (`Wszystkie`, `Ulubione`, `GitHub`, `Markdown`) and a bottom-right “Open” FAB.

### 6.3 Android layout

- **Navigation model:** in-app back stack (Home → Browser/Settings/GitHub/Editor), no bottom navigation.
- **Supported screen sizes:** phones; layout adapts to portrait and landscape; `w411dp` used by the screenshot harness.
- **Back gesture:** returns to the previous back-stack entry; unsaved changes prompt appears before leaving the editor.
- **Font scale:** editor uses stored font size; UI follows system font scale.

### 6.4 Views and screens

#### View: Home

- **Purpose:** entry point for recents, favourites, Markdown filter, GitHub and Settings.
- **Empty state:** “Brak ostatnich plików” with the Open FAB available.
- **Actions:** search, GitHub, Settings, Open file/folder, create new file.

#### View: Editor

- **Purpose:** edit text/code, quick formatting, search/replace, Markdown preview and export.
- **Top bar:** back, file name, save and menu (search, preview, export, Save As).
- **States:** dirty indicator, read-only warning when write access is missing.

#### View: Settings

- **Sections:** editor font size, appearance and language, editor toolbar mode, Markdown diagram/LaTeX toggles, file access, About/creator.
- **Acceptance:** all toggles persist and apply immediately where practical.

#### View: GitHub

- **Purpose:** list/enter repositories, branch/folder/file navigation, open or favourite files.

### 6.5 Dialogs, menus and overlays

- Unsaved-changes dialog (Save / Discard / Cancel), new-file/new-folder name dialogs, delete confirmations, GitHub PAT dialog, export destination via system picker.
- Destructive actions require confirmation; dialogs dismiss with Back where safe.

### 6.7 Project-specific design exceptions

- Screenshot verification uses a JVM Robolectric + Roborazzi harness instead of an emulator; it renders real Compose content but does not verify system chrome, IME or device performance.

## 7. Data, storage and integrations

- **Data stored locally:** recents, favourites, settings, drafts, GitHub token.
- **Storage technology:** SharedPreferences (JSON via Gson), Android Keystore-backed `SecureTokenStore`.
- **Configuration/settings location:** app-private SharedPreferences (`settings`).
- **Import formats:** text/code files via SAF; GitHub raw text files.
- **Export formats:** plain text, Markdown, PDF, HTML; JSON backup is not implemented.
- **Network/API integrations:** GitHub REST API with optional Personal Access Token; Android system downloads only.
- **Authentication:** GitHub PAT; optional for public repositories, required for private ones.
- **Secrets:** token stored in Android Keystore-protected storage; never committed or logged.
- **Offline:** all editing, preview, LaTeX and diagram features work offline.
- **Backup/restore:** Android backup may include preferences; user data files live outside the app sandbox and are not copied by the app.

## 8. Settings and localization

- **Settings:** font size (default 16 sp, 10–24 sp), theme (system/light/dark), language (PL/EN), toolbar mode (scroll/compact), diagram code blocks, LaTeX math, folder sort, optional “All files access”.
- **Defaults:** system theme, language from device (default `en` resources; Polish via `values-pl`), LaTeX and diagram fixes enabled.
- **Localization:** full Polish and English resources; all new strings must be added to both.
- **Theme:** Material 3 light/dark palettes; blue primary accent.

## 9. About and creator information

- **Build display:** Settings → About shows phase and Build ID; first RTM version `1.0.0`.
- **Creator:** BARTKU Dev Studio / Bartosz Kuźduba.
- **Links:** GitHub `https://github.com/bartku-eu`; other social/support links are inactive placeholders until real URLs are supplied.
- **Third-party acknowledgements:** `THIRD_PARTY_LICENSES.md`.

## 10. Technology and architecture

- **Language/framework:** Kotlin 2.4.21, Jetpack Compose (BOM 2026.08.00), Material 3.
- **Build:** Gradle 9.7.1 wrapper, Android Gradle Plugin 9.3.1, JDK 21, `compileSdk 37`, `targetSdk 36`, `minSdk 26`.
- **Architecture:** single `:app` module; `data/` repositories and GitHub API; `ui/` screens, components, navigation, theme; `util/` helpers.
- **Key components:** `AppNavHost`, `HomeScreen`, `FileBrowserScreen`, `EditorScreen`, `MarkdownPreview`, `GitHubScreen`, `SettingsScreen`, `FileRepository`, `SettingsRepository`, `RecentFilesRepository`, `FavoritesRepository`, `DraftStore`, `GitHubApi`, `SecureTokenStore`.
- **Data access:** SAF (`DocumentsContract`), SharedPreferences, Gson, `HttpURLConnection`/GitHub REST.
- **Background processing:** no long-running services; network calls are coroutine-based and user-triggered.
- **Testing:** JUnit 4, Robolectric, Roborazzi Compose screenshot harness (`ScreenScreenshotTest`).
- **Security/privacy constraints:** no telemetry/ads; PAT never logged; no arbitrary background file upload.
- **Known technical risks:** large files and complex Markdown/LaTeX can be slow on low-end devices; SAF providers vary in behaviour; GitHub API rate limits.

## 11. Platforms and deployment

- **Build host:** Linux container with Android SDK 37 (`/workspace/android-sdk`).
- **Owner verification host:** Android phone.
- **Android package:** debug APK; release APK after approval. AAB not currently produced.
- **Signing:** debug keystore for development; release signing key is owner-controlled and never committed.
- **Distribution:** private GitHub repository during development; public visibility and GitHub Releases only after explicit approval.
- **Native prerequisites:** Android 8.0+ device; no Google Play Services dependency.

## 12. Build and version metadata

- **Build ID source:** `build-state.json` via `tools/allocate_build_id.py`.
- **Format:** `YYMMDDNNN`.
- **Current phase / Build ID:** `RC` / `261221001`.
- **Android `versionName`:** `<Phase>-<BuildID>` before RTM (`RC-261221001`).
- **Android `versionCode`:** `build-state.json` defines `versionCode`; current Gradle currently hardcodes `1` — see known issues.
- **Display:** About/Settings and build metadata via `BuildConfig.BUILD_ID` / `BuildConfig.PHASE`.

## 13. Supplied assets and references

| File/asset | What it contains | Intended use | Target location | Notes |
|---|---|---|---|---|
| `Txtly-icon-logo.png` | App icon | README logo / branding | repo root | Supplied; do not replace without reason |
| `assets/brand/*` | Icon, wordmarks, splash art | Branding source | `assets/brand/` | Supplied |
| `app/src/main/res/mipmap-*`, `drawable-*` | Launcher icons, splash | Android resources | app resources | Derived from supplied brand |
| `docs/screenshots/*.png` | Real Compose renders | README gallery | `docs/screenshots/` | Regenerate with `ScreenScreenshotTest` |

## 14. Development stages

| Stage | Phase | Goal | Status |
|---|---|---|---|
| 1 | Pre-Alpha | Android shell, SAF browsing, basic editor | Done |
| 2 | Alpha | Editing, formatting, Markdown preview, export | Done |
| 3 | Beta | GitHub integration, recents/favourites, themes, PL/EN | Done |
| 4 | RC | Stabilisation, screenshot harness, real-device verification | In progress (`RC-261221001`) |
| 5 | RTM | Final approved release `1.0.0` | Not started |

## 15. Acceptance criteria

- **Functional:** open/edit/save local file; Markdown preview with LaTeX/diagram blocks; PDF/HTML export; GitHub browsing; recents/favourites.
- **Visual:** light/dark Material 3 UI consistent with screenshots; Polish and English strings complete.
- **Reliability/security:** no data loss on unsaved-changes prompt; token never in logs or repo; offline editing works.
- **Platform/release:** APK installs and runs on owner's Android phone; lifecycle/back button work; release only with owner approval.

## 16. Known issues, assumptions and open decisions

| Item | Type | Impact | Proposed default / resolution | Owner decision |
|---|---|---|---|---|
| Real-device verification not yet completed | Known issue | RC → RTM gate | Owner installs and tests APK on phone | Pending |
| `versionCode` hardcoded to `1` in Gradle | Known issue | Version ordering for releases | Read from `build-state.json` before first public release | Pending |
| Release signing key not configured in repo | Assumption | Required for store/public APK | Owner supplies key outside repo at release time | Pending |
| Social/support URLs | Assumption | About links | Keep inactive placeholders until real URLs exist | Pending |

## 17. Project-specific rules and approvals

- **Approved deviations:** JVM Robolectric/Roborazzi screenshot harness is used in place of an emulator; it is a test aid, not platform verification.
- **Explicitly prohibited:** committing the GitHub token, release keystore or user files; removing the “unsaved changes” guard; logging secrets.
- **Owner-approved technical choices:** Kotlin + Jetpack Compose; SAF-only file access with optional “All files access”; GitHub PAT authentication.
- **Approval required before:** changing repository visibility, publishing a GitHub Release, adding telemetry/analytics, changing app ID or signing keys.
