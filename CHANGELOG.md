# Changelog

Based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [semantic versioning](https://semver.org/).

## [3.4.3] - 2026-12-25

### Changed
- First version published in the public repository. The APK installs over the previous one and keeps your data.
- Documentation in American English.

## [3.4.2] - 2026-12-25

### Changed
- The app name no longer includes "teste" (test).

## [3.4.1] - 2026-12-24

### Changed
- Suggested name for the data repository: `klip-data`.

## [3.4.0] - 2026-12-24

### Added
- **Send to:** sharing shows the installed family apps first. Text read from a screenshot can go to a list or a note, and a link carries its title.

## [3.3.0] - 2026-12-24

### Added
- **Search inside screenshots:** text in images is recognized on the phone. The row shows the matching excerpt, and "Texto do print" (Screenshot text) lets you copy it.
- **Tags:** on one capture through its options, or on several at once in Pro. In Pro, they also filter the list.
- The link title is kept when the sharing app sends one.

### Changed
- Link titles appear even without a configured repository, are retried after a connection failure, and work on YouTube.
- Search ignores accents and case, and accepts several words.

### Fixed
- Instagram and LinkedIn links no longer get "Instagram" or "LinkedIn" as the title.

## [3.2.0] - 2026-12-23

### Added
- **Colar** (Paste) button: saves the link or text you copied.
- Pro: select several captures from the top bar, in addition to long-pressing one.

### Changed
- The home screen has the same layout in every app of the family: search at the top, list in the middle, and two buttons at the bottom ([ADR 0004](docs/adr/family/0004-three-usage-modes.md)).
- Zen: the button is the voice note, as in the other modes; tapping the latest capture opens it.

## [3.1.0] - 2026-12-23

### Changed
- New mode names: **Zen**, **Minimal**, and **Pro**. Each now has its own layout, identical across the family ([ADR 0004](docs/adr/family/0004-three-usage-modes.md)).
- The voice widget replaces the microphone with a sound wave.
- Zen: the latest capture in focus and a button to open it.
- "Nota de voz" (Voice note) moves to the bottom of the screen and also appears in Minimal.
- New captures are stored in the repository under the naming guide: `2026-12-23_KLIP_youtube-091011-ab12cd34.md`. Existing ones keep their names.
- The automatic index reads both formats and is now called `indice-coletas.md`. If you already installed it, replace the files ([how to](docs/automatic-index/README.md)).
- Repository files renamed under the naming guide and checked in CI ([ADR 0012](docs/adr/family/0012-specs-and-file-names.md)).

## [3.0.0] - 2026-12-23

The app was rewritten in Kotlin and Jetpack Compose. Captures, settings, and the link to the repository are unchanged.

### Added
- **Ultra minimalist** mode: only the list of what you saved.
- Theme choice: system, light, or dark.
- Trash on its own screen, with restore, delete permanently, and empty.
- Clear the search with one tap, and an icon for each type of capture.

### Changed
- New icon: the Lucide bookmark in a single color, following the family's new standard.
- Same base as the family's other apps: theme, components, outlined Lucide icons, and the **Ajustes** (Settings) screen ([ADRs](docs/adr/family/README.md)).
- Complete mode is now called **Advanced**. Existing users remain in it.
- **Ajustes** is a full screen, and "Salvar e testar" (Save and test) stores the repository and checks the connection in one step.
- The voice widget uses the microphone, the same voice icon as the other apps.
- When sync is not configured or fails, a notice says what to do.

## [2.6.0] - 2026-12-23

### Removed
- The Accessibility service and everything that depended on it: capture by shaking, the Quick Settings button, automatic screenshots, and the list of apps excluded from screenshots. Banking apps may treat this access as a threat.

### Changed
- Capturing now always goes through **Compartilhar → Klip** (Share → Klip). For screenshots, use the Android capture and share the image.
- "Salvar no Klip" on selected text saves only the passage; to include the link, share the page.
- The status line shows only sync. Without a configured repository, tapping it opens Settings.
- Sync runs on save, when the app opens, and when the network returns, no longer when the screen turns on.

## [2.5.0] - 2026-12-22

### Added
- **Minimalist** and **Complete** modes, in Settings. New installs start in Minimalist; existing users stay in Complete.
- Tests that open the app in both modes and save screenshots.

### Changed
- New icon: the letter "K" in a light stroke with the family's gray line in the middle, with a monochrome version for themed icons.
- The app is now called **Klip** (formerly Vexo). The internal identifier does not change.
- The project now uses Gradle, with the same structure as the family's other apps. The identifier `br.luan.coletas` does not change.
- Colors, text sizes, corners, and filters follow the family tokens.
- The screenshot permission is declared directly in XML, without the binary patch from the old build.

### Fixed
- The Accessibility description still mentioned Google Drive; it now mentions GitHub.

## [2.4.1] - 2026-12-20

### Fixed
- The voice note widget looked rectangular because the background filled the whole widget area. The graphite square is now drawn as an image that keeps its proportions and stays centered, even when the widget area is not square or is resized.

## [2.4] - 2026-12-20

### Changed
- The app is now called **Vexo** (icon, title, share menu, Accessibility). The internal identifier `br.luan.coletas` stays the same, so it updates over the installed version without losing data.
- New icon: an outlined "V" monogram with a smaller gray "V" (adaptive, with a monochrome version).
- The Quick Settings tile icon was redrawn as the same "V".
- Voice note widget: audio waves instead of the microphone.

## [2.3.1] - 2026-12-20

### Fixed
- Pull to sync did not work: the distance was measured in list coordinates, which moved with the finger. It now uses screen coordinates (this also applies to swiping sideways). The release threshold was reduced.

## [2.3] - 2026-12-20

### Added
- Two-way sync with the repository, by pulling down the list (or tapping "Sincronizar" (Sync), now always visible):
  - uploads new captures and note edits;
  - deletes from GitHub what was deleted in the app (after the Undo window; the Git history keeps the content);
  - downloads captures that exist only in the repository (another device, a reinstall), up to 60 at a time;
  - applies edits made directly on GitHub (note, title, link, text);
  - moves to the trash what was deleted on GitHub.
- In a conflict (edited both in the app and on GitHub), the app's edit wins.
- The app stores the SHA of each synced file (database v5) to know which side changed.
- The status shows "Sincronizado às HH:mm" (Synced at HH:mm).

### Changed
- "Enviar agora" (Send now) became "Sincronizar" (Sync).
- Changing the repository or branch in Settings clears the sync history.
- Restoring from the trash uploads the capture again.

## [2.2] - 2026-12-20

### Added
- Square screenshot thumbnails on the list cards.
- Multiple selection: long press selects; "Todos" (All), "Excluir" (Delete), and "Cancelar" (Cancel) in the selection bar. Items go to the trash, with Undo.
- Swiping a card left deletes it (with Undo); disabled during selection.

### Changed
- New outlined app icon in black and graphite (adaptive, with a monochrome version for themed icons).
- The Quick Settings tile icon was redrawn as an outline.
- Square graphite voice note widget with an outlined microphone.

## [2.1] - 2026-12-20

### Added
- Page title on link captures (`og:title` or `<title>`), fetched on upload; it refuses local network addresses and follows up to 4 redirects. It can be turned off in Settings.
- When saving selected text, the app also stores the link of the browser tab open behind it, if readable.
- Duplicate notice: the same link is not saved twice on the same day.
- Trash: deleting moves items to the trash with Undo; they are erased permanently after 30 days or manually.
- Automatic index: a GitHub Actions workflow that generates `INDICE.md` (by day and by platform) in the captures repository.

### Changed
- Database version 4 (`titulo` and `excluido` columns).
- Search also covers the title.

## [2.0] - 2026-12-20

### Added
- Pending captures are retried automatically when the network is available (JobScheduler, with increasing delay), plus an **Enviar agora** (Send now) button.
- List of apps excluded from screenshots: banks, wallets, and password managers are blocked by default; the list is editable in Settings.
- Optional app lock using the Android lock screen (PIN, pattern, or biometrics); the screen is hidden from recents.
- Text search and filters by platform and period (today, 7 days, and 30 days).
- A note on each capture; editing a note already uploaded updates the file in the repository.
- **Testar conexão** (Test connection) button in Settings.

### Changed
- Redesigned interface: minimalist, with light and dark themes that follow the system.
- Permanent errors (token, permission, public repository) are not retried automatically; only network errors are.

## [1.5] - 2026-12-19

### Changed
- Voice note widget with a minimum size of 1x1 and an icon that scales with it.

## [1.4] - 2026-12-19

### Added
- Voice note widget and **Voz** (Voice) button: transcription in Brazilian Portuguese (`RecognizerIntent`) saved as text.

## [1.3] - 2026-12-19

### Added
- Save selected text and shared text without a link.
- "Ver texto" (View text) action in the list; database migration to version 2 (`texto` column).

## [1.2] - 2026-12-19

### Added
- Receive links and images through Android's Share, removing trackers (`igsh`, `utm_*`, `fbclid`).

## [1.1] - 2026-12-19

### Changed
- Captures are uploaded to GitHub (contents API) instead of Google Drive; public repositories are refused.

### Fixed
- Repository name validation accepted `../x`.

## [1.0] - 2026-12-16

### Added
- Capture by shaking and through the Quick Settings button: browser URL or screenshot (Accessibility).
- List by date and platform; upload to Google Drive (Apps Script).
