# Klip

Android app that saves links, screenshots, text, and voice notes from your phone to a private Git repository through the GitHub API. Written in Kotlin and Jetpack Compose.

**[Download the APK](https://github.com/luannesi/klip-app/releases/latest/download/klip.apk)** · [All releases](https://github.com/luannesi/klip-app/releases)

The user interface is in Brazilian Portuguese. Labels are quoted below as they appear in the app, with a translation.

## Features

- **Compartilhar → Klip** (Share → Klip), from any app: links, images (including screenshots), and text. In Chrome, sharing a selected passage sends the text together with the link.
- **Salvar no Klip** (Save to Klip), in the text selection menu: saves only the selected passage.
- **Nota de voz** (Voice note) widget: one tap, and speech becomes saved text.
- **Link titles** and **screenshot text** are read automatically, so search finds words inside images. Recognition runs on the phone.
- **Tags** to organize by project or subject.
- A list by day, with search, filters, and notes. Swiping left deletes, with Undo; the trash keeps items for 30 days.
- Two-way sync: editing or deleting on GitHub also changes the phone.
- Privacy: no Accessibility service, only receives what you share, and can require the lock screen to open.

## Usage modes

New installs start in **Minimal**. Switch modes in **Ajustes** (Settings); switching erases nothing.

| | Zen | Minimal | Pro |
|---|---|---|---|
| Home screen | The latest capture | Search and captures by day | Plus filters by period, tag, and source |
| Buttons | Voice note | Paste and Voice note | Paste and Voice note |
| Top bar | Settings | Settings | Select several, and Settings |
| Tap a capture | Opens it | Opens it | Shows the options |
| Long-press a capture | Shows the options | Shows the options | Selects several |

Sharing, "Salvar no Klip", and the widget work in every mode.

## Install

Download the APK above, open it on Android, and allow installing from this source.

## Set up sync

1. [Create a private repository](https://github.com/new?name=klip-data&visibility=private) on GitHub, for example `your-user/klip-data`.
2. [Create a fine-grained token](https://github.com/settings/personal-access-tokens/new?name=klip-data&contents=write) with access to that repository only and the *Contents: Read and write* permission.
3. In Klip, open **Ajustes**, fill in both, and tap **Salvar e testar** (Save and test).

The token stays only on the phone. The app refuses public repositories.

## Structure

```
nucleo/    pure Kotlin, testable without Android: links, Markdown, sync rules, and GitHub API
app/       database (Db), preferences (Ajustes), sync (Envio), entry points (Compartilhar, NotaVoz, VozWidget), and screens (ui)
familia/   theme, components, icons, and modes, identical in every app of the family
```

## Development

JDK 21 and the Android SDK. Kotlin and Jetpack Compose, on the same base as the family's other apps.

```bash
./gradlew ktlintCheck testDebugUnitTest   # style and tests; screenshots in app/build/screenshots
./gradlew :app:assemblePrevia              # optimized build, the one published in releases
```

## Documentation

- [Family decisions](docs/adr/family/README.md) and [decisions for this app](docs/adr/app/README.md)
- [CONTRIBUTING.md](CONTRIBUTING.md): workflow, commits, new screens, and shared base
- [project-status.md](project-status.md): status and open items
- [CHANGELOG.md](CHANGELOG.md): what changed in each version
- [docs/apk-signing.md](docs/apk-signing.md): signing key and publishing

## Authorship

Luan Nesi, with Claude (Anthropic) as co-author.
